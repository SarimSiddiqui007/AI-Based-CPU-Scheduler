import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * GanttChartPanel.java
 * Custom JPanel that draws a Gantt chart as coloured blocks with time labels.
 */
public class GanttChartPanel extends JPanel {

    // Palette for process blocks (cycled by PID)
    private static final Color[] PROCESS_COLORS = {
        new Color(99, 179, 237),   // sky blue
        new Color(104, 211, 145),  // mint green
        new Color(246, 173, 85),   // amber
        new Color(252, 129, 129),  // salmon
        new Color(183, 148, 246),  // lavender
        new Color(246, 224, 94),   // yellow
        new Color(129, 230, 217),  // teal
        new Color(255, 152, 188),  // pink
    };
    private static final Color IDLE_COLOR  = new Color(60, 60, 80);
    private static final Color BG_COLOR    = new Color(20, 22, 35);
    private static final Color TEXT_DARK   = new Color(15, 15, 25);
    private static final Color TIME_COLOR  = new Color(180, 180, 200);
    private static final Color TICK_COLOR  = new Color(100, 100, 130);

    private List<GanttEntry> entries = new ArrayList<>();
    private int totalTime = 0;

    // Layout constants
    private static final int PADDING     = 20;
    private static final int BAR_HEIGHT  = 48;
    private static final int LABEL_H     = 22;
    private static final int MIN_BLOCK_W = 40;

    public GanttChartPanel() {
        setBackground(BG_COLOR);
        setPreferredSize(new Dimension(800, BAR_HEIGHT + LABEL_H + PADDING * 2 + 10));
    }

    public void setGanttData(List<GanttEntry> entries) {
        this.entries = entries;
        this.totalTime = entries.isEmpty() ? 0
                : entries.get(entries.size() - 1).getEndTime();

        // Recalculate preferred width so the scroll pane can show everything
        int needed = totalTime * MIN_BLOCK_W + PADDING * 2;
        int width  = Math.max(800, needed);
        setPreferredSize(new Dimension(width, BAR_HEIGHT + LABEL_H + PADDING * 2 + 10));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (entries == null || entries.isEmpty()) {
            drawEmpty(g);
            return;
        }

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int drawWidth  = getWidth() - PADDING * 2;
        int barY       = PADDING;

        double scale = (double) drawWidth / totalTime;
        int x = PADDING;

        for (GanttEntry entry : entries) {
            int blockW = (int) Math.max(MIN_BLOCK_W, entry.getDuration() * scale);

            // Block fill
            Color base = entry.isIdle() ? IDLE_COLOR
                    : PROCESS_COLORS[(entry.getPid() - 1) % PROCESS_COLORS.length];
            g2.setColor(base);
            g2.fillRoundRect(x, barY, blockW - 2, BAR_HEIGHT, 8, 8);

            // Glossy highlight
            GradientPaint gloss = new GradientPaint(
                    x, barY, new Color(255, 255, 255, 50),
                    x, barY + BAR_HEIGHT / 2, new Color(255, 255, 255, 0));
            g2.setPaint(gloss);
            g2.fillRoundRect(x, barY, blockW - 2, BAR_HEIGHT / 2, 8, 8);

            // Block border
            g2.setColor(base.darker());
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(x, barY, blockW - 2, BAR_HEIGHT, 8, 8);

            // Label inside block
            String label = entry.isIdle() ? "IDLE" : "P" + entry.getPid();
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.setColor(entry.isIdle() ? TIME_COLOR : TEXT_DARK);
            FontMetrics fm = g2.getFontMetrics();
            int lx = x + (blockW - 2 - fm.stringWidth(label)) / 2;
            int ly = barY + (BAR_HEIGHT + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(label, lx, ly);

            // Start-time tick and label
            drawTimeTick(g2, x, barY, entry.getStartTime());

            x += blockW;
        }

        // End-time tick for last entry
        if (!entries.isEmpty()) {
            drawTimeTick(g2, x, barY, entries.get(entries.size() - 1).getEndTime());
        }
    }

    private void drawTimeTick(Graphics2D g2, int x, int barY, int time) {
        g2.setColor(TICK_COLOR);
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER, 10f, new float[]{3f, 2f}, 0f));
        g2.drawLine(x, barY + BAR_HEIGHT, x, barY + BAR_HEIGHT + 6);

        g2.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g2.setColor(TIME_COLOR);
        String ts = String.valueOf(time);
        g2.drawString(ts, x - g2.getFontMetrics().stringWidth(ts) / 2,
                barY + BAR_HEIGHT + LABEL_H);
    }

    private void drawEmpty(Graphics g) {
        g.setColor(new Color(100, 100, 130));
        g.setFont(new Font("SansSerif", Font.ITALIC, 13));
        g.drawString("Run scheduling to see the Gantt chart.", PADDING, getHeight() / 2);
    }
}
