import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;

/**
 * Tek bir tavuğun paneli: durum yazısı + arka plan rengi + 3 ilerleme çubuğu.
 *   Yeme Süresi (C)   -> yeşil
 *   Tokluk Süresi (T) -> mavi
 *   Açlık Deadline (S)-> kırmızı
 */
public class ChickenPanel extends JPanel {

    private static final Color COLOR_FULL = new Color(0xDDF1F7);
    private static final Color COLOR_EATING = new Color(0xA8EE90);
    private static final Color COLOR_HUNGRY = new Color(0xFFE08A);
    private static final Color COLOR_DEAD = new Color(0xB0B0B0);

    private final JLabel stateLabel = new JLabel("", JLabel.CENTER);
    private final JProgressBar eatBar = makeBar(new Color(0x3CC81E));
    private final JProgressBar fullBar = makeBar(new Color(0x3C8CF0));
    private final JProgressBar hungerBar = makeBar(new Color(0xE04848));

    public ChickenPanel(int id) {
        setBorder(BorderFactory.createTitledBorder("Tavuk " + id));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        stateLabel.setFont(stateLabel.getFont().deriveFont(Font.BOLD, 14f));
        stateLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        add(stateLabel);
        add(caption("Yeme Süresi (C):"));
        add(eatBar);
        add(caption("Tokluk Süresi (T):"));
        add(fullBar);
        add(caption("Açlık Deadline (S):"));
        add(hungerBar);
        add(Box.createVerticalGlue());
        setOpaque(true);
    }

    /** Swing (EDT) thread'inde çağrılmalı. */
    public void update(ChickenView v) {
        stateLabel.setText("Durum: " + v.state.label());

        setBar(eatBar, v.eaten, v.c);
        setBar(fullBar, v.tokluk, v.t);
        setBar(hungerBar, v.aclik, v.s);

        switch (v.state) {
            case EATING: setBackground(COLOR_EATING); break;
            case HUNGRY: setBackground(COLOR_HUNGRY); break;
            case DEAD:   setBackground(COLOR_DEAD);   break;
            default:     setBackground(COLOR_FULL);   break;
        }
    }

    private static void setBar(JProgressBar bar, int value, int max) {
        bar.setMaximum(max);
        bar.setValue(value);
        bar.setString(value + " / " + max + " sn");
    }

    private static JLabel caption(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private static JProgressBar makeBar(Color color) {
        JProgressBar bar = new JProgressBar(0, 1);
        bar.setStringPainted(true);
        bar.setForeground(color);
        return bar;
    }
}
