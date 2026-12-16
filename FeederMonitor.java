import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Yemlik = paylaşılan kaynak = MONİTÖR = çizelgeleyici (scheduler).
 *
 * Görevleri:
 *  1) Saat: her saniye bütün tavuklara "yeni saniye başladı" der (tickCond.signalAll).
 *  2) Bütün tavuklar adımını bitirince EDF kararlarını verir (schedule):
 *       - en acil aç tavuğu yemliğe alır,
 *       - yemlik doluysa daha rahat olan tavuğu kovar (preemption),
 *       - boş yer kalırsa (erken yemleme) en acil tok tavuğu alır.
 *  3) Her saniye sonunda doygunluk yüzdelerini HistoryRecorder'a yazar.
 *
 * Senkronizasyon araçları:
 *  - ReentrantLock : tavuk durumlarına aynı anda tek thread dokunsun (kritik alan).
 *  - tickCond      : tavuklar burada "yeni saniye" için uyur.
 *  - allDoneCond   : saat burada "herkes adımını bitirsin" diye uyur.
 *
 * Neden böyle? Kararlar saniyenin sonunda, tüm tavukların adımı bittikten sonra
 * ve tek bir thread (saat) tarafından verildiği için sonuç HER ÇALIŞTIRMADA AYNI olur.
 */
public class FeederMonitor {

    /** GUI'nin dinleyeceği olaylar. */
    public interface Listener {
        void onTick(int second, List<ChickenView> views);
        void onFinished(double[][] history);
    }

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition tickCond = lock.newCondition();
    private final Condition allDoneCond = lock.newCondition();

    private final List<Chicken> chickens = new ArrayList<>();
    private final HistoryRecorder recorder;
    private final int earlyFeedThreshold;
    private final boolean verbose;
    private final ChickenState[] lastLogged = new ChickenState[SimConfig.CHICKEN_COUNT];

    private int tick = 0;        // şu anki simülasyon saniyesi
    private int doneCount = 0;   // bu saniyede adımını bitiren tavuk sayısı
    private boolean finished = false;
    private Listener listener;

    public FeederMonitor(HistoryRecorder recorder, int earlyFeedThreshold, boolean verbose) {
        this.recorder = recorder;
        this.earlyFeedThreshold = earlyFeedThreshold;
        this.verbose = verbose;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Chicken kurucusu kendini buraya kaydeder. */
    void register(Chicken c) {
        chickens.add(c);
    }

    /** Kayıtlı bütün tavuk thread'lerini başlatır. */
    public void startChickens() {
        for (Chicken c : chickens) {
            c.start();
        }
    }

    // =====================================================================
    //  TAVUK TARAFI
    // =====================================================================

    /**
     * Tavuk thread'i burada yeni saniyeyi bekler, gelince kendi adımını atar.
     * @return false ise simülasyon bitti, thread sonlansın.
     */
    boolean awaitTickAndStep(Chicken c) {
        lock.lock();
        try {
            while (c.seenTick == tick && !finished) {
                tickCond.awaitUninterruptibly();
            }
            if (finished) {
                return false;
            }
            c.seenTick = tick;
            c.advanceOneSecond(tick);   // ölü tavuk da sayar, ama bir şey yapmaz
            doneCount++;
            if (doneCount == chickens.size()) {
                allDoneCond.signal();   // saate "hepimiz bitirdik" de
            }
            return true;
        } finally {
            lock.unlock();
        }
    }

    // =====================================================================
    //  SAAT TARAFI
    // =====================================================================

    /**
     * Simülasyonu çalıştırır (ayrı bir thread'den çağrılır).
     * @param seconds    kaç simülasyon saniyesi
     * @param tickMillis iki saniye arası gerçek bekleme (ms). Testte 0 verilebilir.
     */
    public void runSimulation(int seconds, long tickMillis) {
        List<ChickenView> views;

        // ---- t = 0: başlangıç durumu ----
        lock.lock();
        try {
            schedule(0);
            recorder.record(0, chickens);
            views = snapshotAll();
        } finally {
            lock.unlock();
        }
        fireTick(0, views);

        // ---- t = 1 ... seconds ----
        for (int k = 1; k <= seconds; k++) {
            if (tickMillis > 0) {
                try {
                    Thread.sleep(tickMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            lock.lock();
            try {
                doneCount = 0;
                tick = k;
                tickCond.signalAll();                    // tavuklar: yeni saniye!
                while (doneCount < chickens.size()) {    // herkes adımını bitirsin
                    allDoneCond.awaitUninterruptibly();
                }
                schedule(k);                             // EDF kararları
                recorder.record(k, chickens);            // grafik verisi
                views = snapshotAll();
            } finally {
                lock.unlock();
            }
            fireTick(k, views);
        }

        // ---- bitiş: bütün tavuk thread'lerini sonlandır ----
        lock.lock();
        try {
            finished = true;
            tickCond.signalAll();
        } finally {
            lock.unlock();
        }
        for (Chicken c : chickens) {
            try {
                c.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (listener != null) {
            listener.onFinished(recorder.getData());
        }
    }

    // =====================================================================
    //  EDF ÇİZELGELEME (kilit altında çağrılır)
    // =====================================================================

    private void schedule(int now) {
        // 1) AÇ tavuklar: en acil olan önce. Yemlik doluysa kovma (preemption) kontrolü.
        for (int guard = 0; guard < 100; guard++) {
            Chicken waiting = mostUrgent(ChickenState.HUNGRY, now);
            if (waiting == null) {
                break;
            }
            if (eatingCount() < SimConfig.CAPACITY) {
                waiting.startEating(now);                // boş sandalye var
                continue;
            }
            Chicken victim = mostRelaxedEating(now);     // masadaki en rahat tavuk
            if (waiting.currentDeadline(now) < victim.currentDeadline(now)) {
                victim.leaveTable(now);                  // KOVULMA
                log(now, "Tavuk " + victim.getChickenId() + " KOVULDU (yerine Tavuk "
                        + waiting.getChickenId() + ")");
                waiting.startEating(now);
            } else {
                break;   // bekleyenlerin hiçbiri masadakilerden daha acil değil
            }
        }

        // 2) Boş yer kaldıysa: erken yemleme (tok ama toklugu azalmış en acil tavuk)
        if (earlyFeedThreshold > 0) {
            while (eatingCount() < SimConfig.CAPACITY) {
                Chicken candidate = mostUrgentEarly(now);
                if (candidate == null) {
                    break;
                }
                candidate.startEating(now);
            }
        }

        logStateChanges(now);
    }

    private int eatingCount() {
        int n = 0;
        for (Chicken c : chickens) {
            if (c.state == ChickenState.EATING) {
                n++;
            }
        }
        return n;
    }

    /** Verilen durumdaki tavuklar arasında deadline'ı en yakın olan (eşitlikte küçük numara). */
    private Chicken mostUrgent(ChickenState wanted, int now) {
        Chicken best = null;
        for (Chicken c : chickens) {
            if (c.state != wanted) {
                continue;
            }
            if (best == null || c.currentDeadline(now) < best.currentDeadline(now)) {
                best = c;
            }
        }
        return best;
    }

    /** Masadakiler arasında deadline'ı en uzak olan (eşitlikte büyük numara kovulur). */
    private Chicken mostRelaxedEating(int now) {
        Chicken worst = null;
        for (Chicken c : chickens) {
            if (c.state != ChickenState.EATING) {
                continue;
            }
            if (worst == null || c.currentDeadline(now) >= worst.currentDeadline(now)) {
                worst = c;
            }
        }
        return worst;
    }

    /** Erken yemleme adayı: TOK, kalan tokluk 1..eşik arasında, deadline'ı en yakın. */
    private Chicken mostUrgentEarly(int now) {
        Chicken best = null;
        for (Chicken c : chickens) {
            if (c.state != ChickenState.FULL || c.tokluk > earlyFeedThreshold) {
                continue;
            }
            if (best == null || c.currentDeadline(now) < best.currentDeadline(now)) {
                best = c;
            }
        }
        return best;
    }

    // =====================================================================
    //  Yardımcılar
    // =====================================================================

    private List<ChickenView> snapshotAll() {
        List<ChickenView> list = new ArrayList<>();
        for (Chicken c : chickens) {
            list.add(c.snapshot());
        }
        list.sort(Comparator.comparingInt(v -> v.id));
        return list;
    }

    private void fireTick(int second, List<ChickenView> views) {
        if (listener != null) {
            listener.onTick(second, views);
        }
    }

    private void log(int now, String message) {
        if (verbose) {
            System.out.printf("[%2d sn] %s%n", now, message);
        }
    }

    /** Durumu değişen tavukları konsola yazar (ödevdeki "konsol çıktısı" için de iyi). */
    private void logStateChanges(int now) {
        for (Chicken c : chickens) {
            int i = c.getChickenId();
            if (lastLogged[i] != c.state) {
                lastLogged[i] = c.state;
                log(now, "Tavuk " + i + " -> " + c.state.label());
            }
        }
    }
}
