import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Arka planda her saniye her tavuğun doygunluk yüzdesini kaydeder.
 * data[tavuk][saniye]  ->  -100 (açlıktan ölüm) ... +100 (tam tok)
 */
public class HistoryRecorder {

    private final double[][] data;

    public HistoryRecorder(int chickenCount, int seconds) {
        // 0. saniye dahil seconds + 1 örnek
        this.data = new double[chickenCount][seconds + 1];
    }

    /** FeederMonitor'un kilidi altında çağrılır. */
    void record(int second, List<Chicken> chickens) {
        for (Chicken c : chickens) {
            data[c.getChickenId()][second] = c.percent();
        }
    }

    public double[][] getData() {
        return data;
    }

    /** Kaydı CSV olarak yazar (rapor / karşılaştırma için). */
    public static void saveCsv(double[][] data, Path file) throws IOException {
        try (PrintWriter out = new PrintWriter(
                Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            StringBuilder header = new StringBuilder("saniye");
            for (int i = 0; i < data.length; i++) {
                header.append(",Tavuk").append(i);
            }
            out.println(header);
            for (int sec = 0; sec < data[0].length; sec++) {
                StringBuilder row = new StringBuilder().append(sec);
                for (double[] chicken : data) {
                    row.append(',').append(String.format(java.util.Locale.US, "%.1f", chicken[sec]));
                }
                out.println(row);
            }
        }
    }
}
