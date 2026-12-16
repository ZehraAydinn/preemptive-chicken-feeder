import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Gerçek zamanlı izleme penceresi: 10 tavuk paneli (2 sütun x 5 satır).
 * FeederMonitor'dan gelen olayları dinler; 90 sn bitince grafik penceresini açar.
 */
public class MonitorFrame extends JFrame implements FeederMonitor.Listener {

    private final ChickenPanel[] panels = new ChickenPanel[SimConfig.CHICKEN_COUNT];
    private final JLabel timeLabel = new JLabel("Süre: 0 / " + SimConfig.SIM_SECONDS + " sn", JLabel.CENTER);

    public MonitorFrame() {
        super("Kesintili (Preemptive) EDF Yemlik Monitörü");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(timeLabel, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(5, 2, 6, 6));   // satır sırası: 0,1 / 2,3 / ...
        for (int i = 0; i < panels.length; i++) {
            panels[i] = new ChickenPanel(i);
            grid.add(panels[i]);
        }
        add(grid, BorderLayout.CENTER);

        setSize(900, 820);
        setLocationRelativeTo(null);
    }

    @Override
    public void onTick(int second, List<ChickenView> views) {
        SwingUtilities.invokeLater(() -> {       // çizim sadece Swing thread'inde yapılır
            timeLabel.setText("Süre: " + second + " / " + SimConfig.SIM_SECONDS + " sn");
            for (ChickenView v : views) {
                panels[v.id].update(v);
            }
        });
    }

    @Override
    public void onFinished(double[][] history) {
        // Grafiği PNG olarak da kaydet (rapor için ekran görüntüsü yerine kullanılabilir)
        try {
            BufferedImage img = GraphPanel.render(history, 1300, 700);
            ImageIO.write(img, "png", new File("grafik.png"));
            HistoryRecorder.saveCsv(history, Paths.get("gecmis.csv"));
        } catch (IOException e) {
            System.err.println("Dosya yazılamadı: " + e.getMessage());
        }
        SwingUtilities.invokeLater(() -> {
            JFrame graphFrame = new JFrame("Zaman / Doygunluk Grafiği (90 sn)");
            graphFrame.add(new GraphPanel(history));
            graphFrame.setSize(1300, 700);
            graphFrame.setLocationRelativeTo(null);
            graphFrame.setVisible(true);
        });
    }
}
