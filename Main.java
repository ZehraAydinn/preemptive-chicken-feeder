import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Programın giriş noktası.
 *
 * Kullanım:
 *   java Main                      -> GUI ile, 1 sn = 1 gerçek saniye (90 sn sürer)
 *   java Main --senaryo=2          -> Tavuk0 S=10, Tavuk2 S=11, Tavuk8 S=12 ile
 *   java Main --esik=0             -> erken yemleme kapalı (ödev metnindeki katı kural)
 *   java Main --headless           -> ekransız, hızlı; grafik.png + gecmis.csv üretir
 *   java Main --log                -> durum değişimlerini konsola yazar
 *   java Main --tick=200           -> saniyeyi 200 ms yap (hızlı deneme)
 */
public class Main {

    public static void main(String[] args) throws Exception {
        boolean headless = false;
        boolean verbose = false;
        int scenario = 1;
        int threshold = SimConfig.DEFAULT_EARLY_FEED_THRESHOLD;
        long tickMillis = 1000;

        for (String a : args) {
            if (a.equals("--headless")) {
                headless = true;
            } else if (a.equals("--log")) {
                verbose = true;
            } else if (a.startsWith("--senaryo=")) {
                scenario = Integer.parseInt(a.substring(10));
            } else if (a.startsWith("--esik=")) {
                threshold = Integer.parseInt(a.substring(7));
            } else if (a.startsWith("--tick=")) {
                tickMillis = Long.parseLong(a.substring(7));
            }
        }
        if (headless) {
            System.setProperty("java.awt.headless", "true");
            if (tickMillis == 1000) {
                tickMillis = 0;      // ekransızda beklemeye gerek yok
            }
        }

        // ---- nesneleri kur ----
        HistoryRecorder recorder = new HistoryRecorder(SimConfig.CHICKEN_COUNT, SimConfig.SIM_SECONDS);
        FeederMonitor monitor = new FeederMonitor(recorder, threshold, verbose || headless);

        int[][] data = SimConfig.dataset(scenario);
        for (int i = 0; i < data.length; i++) {
            new Chicken(i, data[i][0], data[i][1], data[i][2], monitor);   // kendini monitöre kaydeder
        }

        MonitorFrame frame = null;
        if (!headless) {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            frame = new MonitorFrame();
            monitor.setListener(frame);
            final MonitorFrame f = frame;
            SwingUtilities.invokeAndWait(() -> f.setVisible(true));
        } else {
            monitor.setListener(new HeadlessListener());
        }

        // ---- 10 tavuk thread'ini başlat, saati ayrı thread'de çalıştır ----
        // (Chicken nesneleri monitör içinde; thread'leri başlatmak için tekrar oluşturmadan
        //  monitörden alıyoruz.)
        monitor.startChickens();
        final long tm = tickMillis;
        Thread clock = new Thread(() -> monitor.runSimulation(SimConfig.SIM_SECONDS, tm), "Saat");
        clock.start();
        clock.join();
    }

    /** Ekransız mod: sonucu dosyaya yazar ve özet basar. */
    private static class HeadlessListener implements FeederMonitor.Listener {
        @Override public void onTick(int second, java.util.List<ChickenView> views) { }

        @Override
        public void onFinished(double[][] history) {
            try {
                BufferedImage img = GraphPanel.render(history, 1300, 700);
                ImageIO.write(img, "png", new File("grafik.png"));
                HistoryRecorder.saveCsv(history, Paths.get("gecmis.csv"));
            } catch (IOException e) {
                System.err.println("Dosya yazılamadı: " + e.getMessage());
            }
            System.out.println("---- ÖZET ----");
            for (int i = 0; i < history.length; i++) {
                double min = 0;
                for (double v : history[i]) {
                    min = Math.min(min, v);
                }
                String fate = history[i][history[i].length - 1] <= -100 ? "ÖLDÜ" : "yaşadı";
                System.out.printf("Tavuk %d: en düşük %.0f%% -> %s%n", i, min, fate);
            }
        }
    }
}
