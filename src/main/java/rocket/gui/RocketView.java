package rocket.gui;

import rocket.model.RocketState;
import rocket.model.RocketStage;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

public class RocketView extends JPanel {
    private static final Color SKY_TOP = new Color(10, 18, 36);
    private static final Color SKY_BOTTOM = new Color(28, 52, 92);
    private static final Color GROUND = new Color(46, 64, 52);
    private static final Color TEXT = new Color(230, 238, 248);

    private RocketState state;
    private List<RocketStage> stages = new ArrayList<>();

    public RocketView() {
        setPreferredSize(new Dimension(340, 480));
        setBackground(SKY_TOP);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4), "Визуализация ракеты")));
        styleTitledBorder(this, TEXT, getFont().deriveFont(Font.BOLD, 13f));
    }

    public void setStages(List<RocketStage> stages) {
        this.stages = new ArrayList<>(stages);
        repaint();
    }

    public void updateState(RocketState state) {
        this.state = state;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, SKY_TOP, 0, h, SKY_BOTTOM));
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(255, 255, 255, 140));
        for (int i = 0; i < 70; i++) {
            int sx = (i * 73 + 19) % Math.max(1, w);
            int sy = (i * 41 + 11) % Math.max(1, h - 120);
            int r = (i % 3 == 0) ? 3 : 2;
            g2.fillOval(sx, sy, r, r);
        }

        g2.setColor(GROUND);
        g2.fillRect(0, h - 60, w, 60);
        g2.setColor(new Color(90, 120, 80));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(0, h - 60, w, h - 60);

        int centerX = w / 2 - 20;
        int baseY = h - 80;
        int stageHeight = 74;
        int stageWidth = 90;

        for (int i = 0; i < 3; i++) {
            int stageNumber = i + 1;
            int y = baseY - (i + 1) * stageHeight;
            boolean active = state != null && state.getActiveStageIndex() == stageNumber;
            boolean separated;
            if (state == null) {
                separated = false;
            } else if (state.getActiveStageIndex() == -1) {
                separated = true;
            } else {
                separated = stageNumber < state.getActiveStageIndex();
            }

            Color body = separated ? new Color(90, 95, 110) : new Color(70, 130, 210);
            if (active && !separated) {
                body = new Color(255, 140, 60);
            }

            g2.setPaint(new GradientPaint(centerX - 45, y, body.brighter(), centerX + 45, y, body.darker()));
            g2.fillRoundRect(centerX - stageWidth / 2, y, stageWidth, stageHeight - 8, 14, 14);
            g2.setColor(new Color(230, 240, 255, 130));
            g2.drawRoundRect(centerX - stageWidth / 2, y, stageWidth, stageHeight - 8, 14, 14);

            g2.setColor(Color.WHITE);
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, 12f));
            String label = "Ступень " + stageNumber;
            g2.drawString(label, centerX - g2.getFontMetrics().stringWidth(label) / 2, y + 24);
            g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 11f));
            String status = separated ? "отделена" : (active ? "АКТИВНА" : "ожидание");
            if (state == null) {
                status = "готова";
            }
            g2.setColor(separated ? new Color(200, 200, 210) : new Color(240, 245, 255));
            g2.drawString(status, centerX - g2.getFontMetrics().stringWidth(status) / 2, y + 44);

            if (active && !separated && state != null) {
                g2.setColor(new Color(255, 255, 255, 70));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(centerX - stageWidth / 2 - 3, y - 3, stageWidth + 6, stageHeight - 2, 16, 16);
            }

            // side connector / engine bell hint
            g2.setColor(new Color(150, 160, 180));
            g2.fillRect(centerX - stageWidth / 2 + 8, y + stageHeight - 10, 18, 6);
            g2.fillRect(centerX + stageWidth / 2 - 26, y + stageHeight - 10, 18, 6);
        }

        // nose
        g2.setPaint(new GradientPaint(centerX, baseY - 3 * stageHeight - 55, new Color(240, 90, 90), centerX, baseY - 3 * stageHeight, new Color(170, 50, 50)));
        int topY = baseY - 3 * stageHeight;
        int[] xs = {centerX, centerX - 40, centerX + 40};
        int[] ys = {topY - 58, topY, topY};
        g2.fillPolygon(xs, ys, 3);
        g2.setColor(new Color(255, 220, 220, 140));
        g2.drawPolygon(xs, ys, 3);

        // fins
        g2.setColor(new Color(120, 140, 170));
        g2.fillPolygon(new int[]{centerX - 45, centerX - 74, centerX - 45}, new int[]{baseY - 58, baseY - 12, baseY - 12}, 3);
        g2.fillPolygon(new int[]{centerX + 45, centerX + 74, centerX + 45}, new int[]{baseY - 58, baseY - 12, baseY - 12}, 3);

        if (state != null && state.getActiveStageIndex() > 0 && !state.isFinished()) {
            g2.setPaint(new GradientPaint(centerX, baseY, new Color(255, 245, 140), centerX, baseY + 70, new Color(255, 80, 20, 20)));
            int[] fx = {centerX - 20, centerX, centerX + 20};
            int[] fy = {baseY, baseY + 62, baseY};
            g2.fillPolygon(fx, fy, 3);
            g2.setColor(new Color(255, 220, 120));
            int[] fx2 = {centerX - 10, centerX, centerX + 10};
            int[] fy2 = {baseY, baseY + 36, baseY};
            g2.fillPolygon(fx2, fy2, 3);
        }

        // info block
        g2.setColor(TEXT);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 13f));
        String alt = state == null ? "Высота: 0 м" : String.format("Высота: %.1f м", state.getAltitude());
        String vel = state == null ? "Скорость: 0 м/с" : String.format("Скорость: %.1f м/с", state.getVelocity());
        String st = state == null ? "Ступеней осталось: 3" : "Ступеней осталось: " + state.getStagesLeft();
        g2.drawString(alt, 14, 28);
        g2.drawString(vel, 14, 46);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 12f));
        g2.setColor(new Color(180, 205, 235));
        g2.drawString(st, 14, 64);

        // right-side legend
        int lx = w - 150;
        int ly = 36;
        g2.setColor(new Color(20, 30, 48, 180));
        g2.fillRoundRect(lx - 10, ly - 18, 150, 86, 10, 10);
        g2.setColor(new Color(120, 145, 180));
        g2.drawRoundRect(lx - 10, ly - 18, 150, 86, 10, 10);
        legend(g2, lx, ly, new Color(255, 140, 60), "активная");
        legend(g2, lx, ly + 22, new Color(70, 130, 210), "ожидает");
        legend(g2, lx, ly + 44, new Color(90, 95, 110), "отделена");

        g2.dispose();
    }

    private void legend(Graphics2D g2, int x, int y, Color color, String text) {
        g2.setColor(color);
        g2.fillRoundRect(x, y - 10, 14, 14, 4, 4);
        g2.setColor(TEXT);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 12f));
        g2.drawString(text, x + 22, y + 2);
    }

    private static void styleTitledBorder(javax.swing.JComponent c, Color color, Font font) {
        javax.swing.border.Border b = c.getBorder();
        if (b instanceof javax.swing.border.TitledBorder tb) {
            tb.setTitleColor(color);
            tb.setTitleFont(font);
            return;
        }
        if (b instanceof javax.swing.border.CompoundBorder cb) {
            javax.swing.border.Border inside = cb.getInsideBorder();
            javax.swing.border.Border outside = cb.getOutsideBorder();
            javax.swing.border.TitledBorder tb = null;
            if (inside instanceof javax.swing.border.TitledBorder) tb = (javax.swing.border.TitledBorder) inside;
            if (outside instanceof javax.swing.border.TitledBorder) tb = (javax.swing.border.TitledBorder) outside;
            if (inside instanceof javax.swing.border.CompoundBorder cb2) {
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
