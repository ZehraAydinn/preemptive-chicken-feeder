/**
 * Bir tavuk = bir iş parçacığı (Thread).
 *
 * Tavuk kendi sayaçlarını (T, S, yeme süresi) kendi thread'inde ilerletir:
 * her saniye başında FeederMonitor "yeni saniye" zilini çalar, tavuk uyanıp
 * kendi adımını atar ve "bitirdim" der. Yemlik kararlarını (kim girer, kim çıkar)
 * ise tavuk değil FeederMonitor verir.
 *
 * ÖNEMLİ: "package-private" metotlar (public yazılmayanlar) sadece FeederMonitor'un
 * kilidi tutulurken çağrılır. Bu yüzden bu sınıfta ayrıca kilit kullanmıyoruz.
 */
public class Chicken extends Thread {

    // ---- Sabit parametreler (ödevdeki C, T, S) ----
    private final int id;
    private final int c;   // Tam doyma süresi: yemlikte kalması gereken süre
    private final int t;   // Tam tokluk süresi
    private final int s;   // Açlık dayanma süresi (deadline)
    private final FeederMonitor monitor;

    // ---- Değişen durum (monitörün kilidi altında okunur/yazılır) ----
    ChickenState state = ChickenState.FULL;
    int tokluk;          // kalan tokluk (sn). Başlangıçta tam tok: T
    int aclik;           // kalan açlık süresi (sn). Aç değilken S
    int eaten = 0;       // bu öğünde yemlikte geçen süre (sn)
    int toklukAtStart = 0;   // yemeye başlarken sahip olduğu tokluk (erken yemlemede > 0)
    double startPercent = 0; // yemeye başlarken grafikteki yüzdesi
    int deadlineAbs = 0;     // mutlak deadline (simülasyon saniyesi cinsinden)
    int seenTick = 0;        // en son hangi saniyenin adımını attım?

    public Chicken(int id, int c, int t, int s, FeederMonitor monitor) {
        super("Tavuk-" + id);
        this.id = id;
        this.c = c;
        this.t = t;
        this.s = s;
        this.monitor = monitor;
        this.tokluk = t;
        this.aclik = s;
        monitor.register(this);
    }

    /** Thread'in ana döngüsü: her saniye için sırayla bekle -> adım at. */
    @Override
    public void run() {
        while (monitor.awaitTickAndStep(this)) {
            // Asıl iş monitorün içinde (kilit altında) yapılıyor.
        }
    }

    // =====================================================================
    //  Aşağıdakiler monitörün kilidi altında çağrılır
    // =====================================================================

    /** 1 saniye geçti: duruma göre kendi sayaçlarımı ilerlet. */
    void advanceOneSecond(int now) {
        switch (state) {
            case FULL:
                tokluk--;
                if (tokluk <= 0) {          // T bitti -> acıktı
                    tokluk = 0;
                    state = ChickenState.HUNGRY;
                    aclik = s;
                    deadlineAbs = now + s;  // en geç bu saniyeye kadar yemeli
                }
                break;
            case HUNGRY:
                aclik--;
                if (aclik <= 0) {           // S bitti -> öldü (deadline kaçırıldı)
                    aclik = 0;
                    state = ChickenState.DEAD;
                }
                break;
            case EATING:
                eaten++;
                if (eaten >= c) {
                    finishMeal();           // tam doydu
                }
                break;
            default:                        // DEAD: yapacak bir şey yok
                break;
        }
    }

    /** Yemliğe giriş (monitör karar verdi). */
    void startEating(int now) {
        startPercent = percent();
        if (state == ChickenState.FULL) {   // erken yemleme: acıkmadan girdi
            toklukAtStart = tokluk;
            deadlineAbs = now + tokluk + s; // "hiç yemese ne zaman ölürdü"
        } else {                            // aç girdi: deadline acıktığı andan beri sabit
            toklukAtStart = 0;
        }
        eaten = 0;
        state = ChickenState.EATING;
    }

    /** Tam doydu: tokluk dolu, açlık sayacı sıfırlandı. */
    private void finishMeal() {
        tokluk = t;
        aclik = s;
        eaten = 0;
        state = ChickenState.FULL;
    }

    /**
     * KOVULMA (preemption): yemlikten zorla çıkarıldı.
     * Yediği boşa gitmez: yemlikte kaldığı sürenin C'ye oranı kadar tokluk kazanır
     * (T_yeni = T * yenen / C).
     */
    void leaveTable(int now) {
        int gained = (int) Math.round((double) t * eaten / c);
        int newTok = Math.min(t, toklukAtStart + gained);
        eaten = 0;
        if (newTok > 0) {
            tokluk = newTok;     // kısmi tokluk evresine geçti
            aclik = s;
            state = ChickenState.FULL;
        } else {                 // neredeyse hiç yiyemedi: hâlâ aç
            tokluk = 0;
            aclik = Math.max(0, deadlineAbs - now);
            state = (aclik == 0) ? ChickenState.DEAD : ChickenState.HUNGRY;
        }
    }

    /** EDF için "ölmesine ne zaman kaldı" ölçüsü (mutlak zaman; küçük = acil). */
    int currentDeadline(int now) {
        return (state == ChickenState.FULL) ? now + tokluk + s : deadlineAbs;
    }

    /** Grafikteki değer: +100 = tam tok, 0 = tam acıktığı an, -100 = açlıktan ölüm. */
    double percent() {
        switch (state) {
            case FULL:
                return 100.0 * tokluk / t;
            case HUNGRY:
                return -100.0 * (s - aclik) / s;
            case EATING:
                double gain = Math.min(t, toklukAtStart + (double) t * eaten / c);
                return Math.max(startPercent, 100.0 * gain / t);
            default:
                return -100.0;
        }
    }

    /** GUI için değiştirilemez fotoğraf. */
    ChickenView snapshot() {
        return new ChickenView(id, state, c, t, s, eaten, tokluk, aclik, percent());
    }

    // ---- Dışarıdan okunabilen sabitler ----
    public int getChickenId() { return id; }
    public int getC() { return c; }
    public int getT() { return t; }
    public int getS() { return s; }
}
