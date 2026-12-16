import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

/**
 * Zaman / Doygunluk grafiği.
 * Yatay eksen: zaman (0-90 sn). Dikey eksen: doygunluk yüzdesi (-100 ... +100).
 * 10 tavuk için 10 farklı renkte çizgi çizer.
 */
public class GraphPanel extends JPanel {

    /** Tavuk 0..9 renkleri (hocanın grafiğindeki gösterimle aynı sıra). */
    static final Color[] COLORS = {
        new Color(0xD64545), // 0 kırmızı
        new Color(0x4057D6), // 1 mavi
        new Color(0x4C9F38), // 2 yeşil
        new Color(0xB04FE0), // 3 mor
        new Color(0xE0B81F), // 4 sarı
        new Color(0x3FD0D0), // 5 turkuaz
        new Color(0xE6A0A8), // 6 pembe
        new Color(0x555555), // 7 koyu gri
        new Color(0x8B5A3C), // 8 kahverengi
        new Color(0x6B5B73)  // 9 koyu mor-gri
    };

    private final double[][] data;
    private final int seconds;

    public GraphPanel(double[][] data) {
        this.data = data;
        this.seconds = data[0].length - 1;
        setBackground(Color.WHITE);
    }

    /** Paneli ekrana değil, bir resme çizer (PNG kaydetmek için). */
    public static BufferedImage render(double[][] data, int width, int height) {
        GraphPanel panel = new GraphPanel(data);
        panel.setSize(width, height);
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        panel.paint(g);
        g.dispose();
        return img;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int left = 70, right = 110, top = 30, bottom = 55;
        int pw = w - left - right;   // çizim alanı genişliği
        int ph = h - top - bottom;   // çizim alanı yüksekliği

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        FontMetrics fm = g.getFontMetrics();

        // ---- yatay çizgiler + dikey eksen yazıları ----
        for (int pct = -100; pct <= 100; pct += 50) {
            int y = yOf(pct, top, ph);
            g.setColor(pct == 0 ? new Color(0x888888) : new Color(0xE6E6E6));
            if (pct == 0) {   // %0 çizgisi kesikli: "tam acıktığı an"
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        10f, new float[]{5f, 5f}, 0f));
            } else {
                g.setStroke(new BasicStroke(1f));
            }
            g.drawLine(left, y, left + pw, y);
            g.setColor(Color.DARK_GRAY);
            String label = (pct > 0 ? "+" : "") + pct + "%";
            g.drawString(label, left - 8 - fm.stringWidth(label), y + 4);
        }

        // ---- yatay eksen yazıları (her 10 sn) ----
        for (int sec = 0; sec <= seconds; sec += 10) {
            int x = xOf(sec, left, pw);
            g.setColor(new Color(0xEFEFEF));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(x, top, x, top + ph);
            g.setColor(Color.DARK_GRAY);
            String label = String.valueOf(sec);
            g.drawString(label, x - fm.stringWidth(label) / 2, top + ph + 18);
        }
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(left, top + ph, left + pw, top + ph);     // x ekseni
        g.drawLine(left, top, left, top + ph);               // y ekseni
        g.drawString("Zaman (sn)", left + pw / 2 - 30, h - 12);
        g.drawString("Doygunluk (%)", 8, top - 10);

        // ---- 10 çizgi ----
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < data.length; i++) {
            g.setColor(COLORS[i % COLORS.length]);
            for (int sec = 1; sec <= seconds; sec++) {
                g.drawLine(xOf(sec - 1, left, pw), yOf(data[i][sec - 1], top, ph),
                           xOf(sec, left, pw), yOf(data[i][sec], top, ph));
            }
        }

        // ---- gösterge (legend) ----
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        for (int i = 0; i < data.length; i++) {
            g.setColor(COLORS[i % COLORS.length]);
            g.drawString("Tavuk " + i, left + pw + 15, top + 12 + i * 18);
        }
        g.dispose();
    }

    private int xOf(int second, int left, int pw) {
        return left + (int) Math.round((double) second / seconds * pw);
    }

    private int yOf(double percent, int top, int ph) {
        return top + (int) Math.round((100.0 - percent) / 200.0 * ph);
    }
}
