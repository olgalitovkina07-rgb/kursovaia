package rocket.gui;

import rocket.data.TrendCollector;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

public class GraphPanel extends JPanel {
    private static final Color BG = new Color(24, 32, 48);
    private static final Color GRID = new Color(55, 72, 100);
    private static final Color TEXT = new Color(225, 232, 244);
    private static final Color MUTED = new Color(150, 165, 185);

    private final TrendCollector collector;

    public GraphPanel(TrendCollector collector) {
        this.collector = collector;
        setPreferredSize(new Dimension(600, 320));
        setBackground(BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4), "Графики полета")));
        styleTitledBorder(this, TEXT, getFont().deriveFont(Font.BOLD, 13f));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, new Color(28, 38, 58), 0, h, new Color(18, 26, 42)));
        g2.fillRect(0, 0, w, h);

        int top = 30;
        int pad = 40;
        int gap = 18;
        int chartW = (w - pad * 2 - gap * 2) / 3;
        int chartH = h - top - 35;

        drawChart(g2, collector.getAltitude(), pad, top, chartW, chartH, "Высота, м", new Color(90, 190, 255));
        drawChart(g2, collector.getVelocity(), pad + chartW + gap, top, chartW, chartH, "Скорость, м/с", new Color(120, 220, 120));
        drawChart(g2, collector.getMass(), pad + (chartW + gap) * 2, top, chartW, chartH, "Масса, кг", new Color(255, 170, 90));

        g2.dispose();
    }

    private void drawChart(Graphics2D g2, List<TrendCollector.Point> points, int x, int y, int width, int height, String title, Color color) {
        g2.setColor(new Color(35, 46, 68));
        g2.fillRoundRect(x, y, width, height, 8, 8);
        g2.setColor(GRID);
        g2.drawRoundRect(x, y, width, height, 8, 8);

        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 12f));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(TEXT);
        g2.drawString(title, x + (width - fm.stringWidth(title)) / 2, y - 8);

        g2.setColor(new Color(55, 72, 100));
        for (int i = 1; i < 4; i++) {
            int gy = y + (height * i) / 4;
            g2.drawLine(x + 1, gy, x + width - 1, gy);
        }

        if (points.size() < 2) {
            g2.setColor(MUTED);
            g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 11f));
            g2.drawString("нет данных", x + 10, y + height / 2);
            return;
        }

        double minT = points.getFirst().t;
        double maxT = points.getLast().t;
        double minV = Double.POSITIVE_INFINITY;
        double maxV = Double.NEGATIVE_INFINITY;
        for (TrendCollector.Point p : points) {
            minV = Math.min(minV, p.value);
            maxV = Math.max(maxV, p.value);
        }
        if (Math.abs(maxV - minV) < 1e-9) maxV = minV + 1;
        if (Math.abs(maxT - minT) < 1e-9) maxT = minT + 1;

        g2.setColor(color);
        g2.setStroke(new BasicStroke(2.2f));
        int prevX = -1;
        int prevY = -1;
        for (TrendCollector.Point p : points) {
            int px = x + (int) ((p.t - minT) / (maxT - minT) * (width - 10)) + 5;
            int py = y + height - (int) ((p.value - minV) / (maxV - minV) * (height - 10)) - 5;
            if (prevX >= 0) {
                g2.drawLine(prevX, prevY, px, py);
            }
            prevX = px;
            prevY = py;
        }

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(MUTED);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 10f));
        g2.drawString(String.format("%.0f", maxV), x + 4, y + 12);
        g2.drawString(String.format("%.0f", minV), x + 4, y + height - 4);
        g2.drawString(String.format("t=%.0fс", maxT), x + width - 42, y + height - 4);
    }

    private static void styleTitledBorder(javax.swing.JComponent c, Color color, Font font) {
        javax.swing.border.Border b = c.getBorder();
        if (b instanceof javax.swing.border.TitledBorder tb) {
            tb.setTitleColor(color);
            tb.setTitleFont(font);
            return;
        }
        if (b instanceof CompoundBorder cb) {
            javax.swing.border.Border inside = cb.getInsideBorder();
            javax.swing.border.Border outside = cb.getOutsideBorder();
            javax.swing.border.TitledBorder tb = null;
            if (inside instanceof javax.swing.border.TitledBorder) tb = (javax.swing.border.TitledBorder) inside;
            if (outside instanceof javax.swing.border.TitledBorder) tb = (javax.swing.border.TitledBorder) outside;
            if (inside instanceof javax.swing.border.CompoundBorder) {
                javax.swing.border.CompoundBorder cb2 = (javax.swing.border.CompoundBorder) inside;
                if (cb2.getInsideBorder() instanceof javax.swing.border.TitledBorder) tb = (javax.swing.border.TitledBorder) cb2.getInsideBorder();
                if (cb2.getOutsideBorder() instanceof javax.swing.border.TitledBorder) tb = (javax.swing.border.TitledBorder) cb2.getOutsideBorder();
            }
            if (tb != null) {
                tb.setTitleColor(color);
                tb.setTitleFont(font);
            }
        }
    }
}
