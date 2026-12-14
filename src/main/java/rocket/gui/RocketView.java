package rocket.gui;

import rocket.model.RocketState;
import rocket.model.RocketStage;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.TitledBorder;
import javax.swing.border.CompoundBorder;
import javax.swing.JComponent;
import javax.swing.border.Border;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RocketView extends JPanel {
    private static final Color SKY_TOP = new Color(7, 14, 30);
    private static final Color SKY_BOTTOM = new Color(24, 52, 98);
    private static final Color GROUND_DARK = new Color(34, 48, 40);
    private static final Color GROUND_LIGHT = new Color(58, 82, 62);
    private static final Color TEXT = new Color(230, 238, 248);

    private RocketState state;
    private List<RocketStage> stages = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random(1);
    private final Timer animTimer;
    private int tick = 0;
    private double displayedAltitude = 0.0;
    private double cameraAltitude = 0.0;

    private static final class Particle {
        double x;
        double y;
        double vx;
        double vy;
        double life;
        double maxLife;
        float size;
        Color color;

        Particle(double x, double y, double vx, double vy, double life, float size, Color color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.maxLife = life;
            this.size = size;
            this.color = color;
        }
    }

    public RocketView() {
        setPreferredSize(new Dimension(860, 700));
        setMinimumSize(new Dimension(380, 420));
        setBackground(SKY_TOP);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4), "Визуализация полёта")));
        styleTitledBorder(this, TEXT, getFont().deriveFont(Font.BOLD, 13f));
        animTimer = new Timer(40, e -> onAnimTick());
        animTimer.start();
    }

    public void setStages(List<RocketStage> stages) {
        this.stages = new ArrayList<>(stages);
        repaint();
    }

    public void updateState(RocketState state) {
        this.state = state;
        if (state != null) {
            double target = Math.max(0, state.getAltitude());
            if (Math.abs(target - displayedAltitude) > 5000) {
                displayedAltitude = target;
            }
        } else {
            displayedAltitude = 0;
            cameraAltitude = 0;
            particles.clear();
        }
        repaint();
    }

    private void onAnimTick() {
        tick++;
        double targetAlt = state == null ? 0.0 : Math.max(0, state.getAltitude());
        displayedAltitude += (targetAlt - displayedAltitude) * 0.18;
        cameraAltitude += (displayedAltitude - cameraAltitude) * 0.08;

        boolean flying = state != null && state.getActiveStageIndex() > 0 && !state.isFinished();
        if (flying) {
            spawnExhaustParticles();
        }
        // ground smoke right after launch/landing settle a bit
        if (state != null && state.getTime() > 0 && state.getTime() < 1.5) {
            spawnLaunchSmoke();
        }

        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.x += p.vx;
            p.y += p.vy;
            p.vy += 0.03;
            p.vx *= 0.99;
            p.life -= 1.0;
            if (p.life <= 0) {
                particles.remove(i);
            }
        }
        if (particles.size() > 220) {
            particles.subList(0, particles.size() - 220).clear();
        }
        repaint();
    }

    private void spawnExhaustParticles() {
        int count = 3;
        for (int i = 0; i < count; i++) {
            double spread = (random.nextDouble() - 0.5) * 10;
            float size = 6f + random.nextFloat() * 10f;
            Color c = random.nextBoolean() ? new Color(255, 170, 60) : new Color(255, 110, 40);
            particles.add(new Particle(0, 0, spread * 0.12, 2.2 + random.nextDouble() * 2.2, 18 + random.nextInt(12), size, c));
        }
        if (random.nextDouble() < 0.5) {
            particles.add(new Particle((random.nextDouble() - 0.5) * 14, 8, (random.nextDouble() - 0.5) * 0.6,
                    1.2 + random.nextDouble(), 28 + random.nextInt(16), 10f + random.nextFloat() * 10f, new Color(180, 185, 195)));
        }
    }

    private void spawnLaunchSmoke() {
        for (int i = 0; i < 2; i++) {
            particles.add(new Particle((random.nextDouble() - 0.5) * 50, 10 + random.nextDouble() * 10,
                    (random.nextDouble() - 0.5) * 1.6, -0.2 + random.nextDouble() * 0.6,
                    30 + random.nextInt(20), 14f + random.nextFloat() * 16f, new Color(170, 175, 180)));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int w = getWidth();
        int h = getHeight();
        paintSky(g2, w, h);
        paintStars(g2, w, h);
        paintGround(g2, w, h);

        int centerX = w / 2;
        int groundY = h - 72;
        int rocketHeight = 270;
        double rise = Math.min(displayedAltitude / 6000.0, 1.0);
        int lift = (int) (rise * Math.max(80, h * 0.28));
        int rocketBaseY = groundY - 10 - lift;

        // launch pad
        paintPad(g2, centerX, groundY);

        // exhaust & smoke behind rocket
        boolean flying = state != null && state.getActiveStageIndex() > 0 && !state.isFinished();
        paintParticles(g2, centerX, rocketBaseY, flying);

        // rocket
        paintRocket(g2, centerX, rocketBaseY, rocketHeight, flying);

        // altitude scale / hud
        paintHud(g2, w, h);

        g2.dispose();
    }

    private void paintSky(Graphics2D g2, int w, int h) {
        float shift = (float) Math.min(1.0, cameraAltitude / 120000.0);
        Color top = blend(SKY_TOP, new Color(2, 5, 16), shift);
        Color bottom = blend(SKY_BOTTOM, new Color(8, 18, 45), shift);
        g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g2.fillRect(0, 0, w, h);
        // subtle glow near horizon
        g2.setPaint(new GradientPaint(0, h - 220, new Color(80, 120, 170, 0), 0, h - 60, new Color(80, 140, 190, 45)));
        g2.fillRect(0, h - 220, w, 220);
    }

    private void paintStars(Graphics2D g2, int w, int h) {
        int starCount = 90;
        for (int i = 0; i < starCount; i++) {
            int baseX = (i * 97 + 23) % Math.max(1, w);
            int baseY = (i * 53 + 17) % Math.max(1, h - 140);
            double drift = (cameraAltitude * 0.002 * ((i % 5) + 1)) % Math.max(1, h - 140);
            int sy = (int) ((baseY + drift) % Math.max(1, h - 140));
            float alpha = 0.35f + ((i % 5) * 0.1f);
            if ((tick / 10 + i) % 7 == 0) alpha = Math.min(1f, alpha + 0.25f);
            g2.setColor(new Color(1f, 1f, 1f, Math.min(1f, alpha)));
            int r = (i % 4 == 0) ? 3 : 2;
            g2.fillOval(baseX, sy, r, r);
        }
    }

    private void paintGround(Graphics2D g2, int w, int h) {
        int groundY = h - 72;
        g2.setPaint(new GradientPaint(0, groundY, GROUND_LIGHT, 0, h, GROUND_DARK));
        g2.fillRect(0, groundY, w, h - groundY);
        g2.setColor(new Color(95, 130, 90));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(0, groundY, w, groundY);
        // distant hills
        g2.setColor(new Color(30, 45, 38, 180));
        int[] hx = {0, w / 5, w / 3, w / 2, 2 * w / 3, 5 * w / 6, w};
        int[] hy = {groundY, groundY - 28, groundY - 12, groundY - 36, groundY - 10, groundY - 26, groundY};
        g2.fillPolygon(hx, hy, hx.length);
    }

    private void paintPad(Graphics2D g2, int centerX, int groundY) {
        g2.setColor(new Color(70, 78, 90));
        g2.fillRoundRect(centerX - 90, groundY - 10, 180, 16, 6, 6);
        g2.setColor(new Color(110, 120, 135));
        g2.fillRect(centerX - 110, groundY + 2, 220, 8);
        // tower
        g2.setColor(new Color(120, 130, 150));
        g2.fillRect(centerX + 62, groundY - 150, 8, 150);
        g2.fillRect(centerX + 40, groundY - 150, 30, 6);
        g2.fillRect(centerX + 40, groundY - 110, 30, 6);
        g2.fillRect(centerX + 40, groundY - 70, 30, 6);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(centerX + 62, groundY - 140, centerX + 48, groundY - 116);
        g2.drawLine(centerX + 70, groundY - 100, centerX + 48, groundY - 76);
        // pad lights
        Color lamp = (tick / 10) % 2 == 0 ? new Color(255, 120, 90) : new Color(255, 200, 120);
        g2.setColor(lamp);
        g2.fillOval(centerX - 86, groundY - 7, 6, 6);
        g2.fillOval(centerX + 80, groundY - 7, 6, 6);
    }

    private void paintParticles(Graphics2D g2, int centerX, int rocketBaseY, boolean flying) {
        for (Particle p : particles) {
            float alpha = (float) Math.max(0, Math.min(1, p.life / p.maxLife));
            Color c = p.color;
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (alpha * (c.getAlpha() / 255f) * 180)));
            int px = (int) (centerX + p.x);
            int py = (int) (rocketBaseY + p.y);
            int s = Math.max(2, (int) p.size);
            g2.fillOval(px - s / 2, py - s / 2, s, s);
        }
        if (flying) {
            // core glow
            RadialGradientPaint glow = new RadialGradientPaint(new Point2D.Double(centerX, rocketBaseY + 28), 55,
                    new float[]{0f, 1f}, new Color[]{new Color(255, 200, 120, 180), new Color(255, 90, 20, 0)});
            g2.setPaint(glow);
            g2.fillOval(centerX - 55, rocketBaseY - 10, 110, 110);
        }
    }

    private void paintRocket(Graphics2D g2, int centerX, int baseY, int totalHeight, boolean flying) {
        int stageHeight = 72;
        int stageWidth = 86;
        int bodyX = centerX - stageWidth / 2;

        // fins behind body
        g2.setPaint(new GradientPaint(centerX - 70, baseY - 60, new Color(140, 155, 180), centerX - 40, baseY, new Color(80, 95, 120)));
        g2.fillPolygon(new int[]{centerX - 43, centerX - 86, centerX - 43}, new int[]{baseY - 62, baseY - 8, baseY - 8}, 3);
        g2.setPaint(new GradientPaint(centerX + 70, baseY - 60, new Color(140, 155, 180), centerX + 40, baseY, new Color(80, 95, 120)));
        g2.fillPolygon(new int[]{centerX + 43, centerX + 86, centerX + 43}, new int[]{baseY - 62, baseY - 8, baseY - 8}, 3);
        g2.setColor(new Color(200, 215, 235, 90));
        g2.drawPolygon(new int[]{centerX - 43, centerX - 86, centerX - 43}, new int[]{baseY - 62, baseY - 8, baseY - 8}, 3);
        g2.drawPolygon(new int[]{centerX + 43, centerX + 86, centerX + 43}, new int[]{baseY - 62, baseY - 8, baseY - 8}, 3);

        for (int i = 0; i < 3; i++) {
            int stageNumber = i + 1;
            int y = baseY - (i + 1) * stageHeight;
            boolean active = state != null && state.getActiveStageIndex() == stageNumber;
            boolean separated = isSeparated(stageNumber);

            Color base = separated ? new Color(92, 98, 112) : new Color(82, 140, 215);
            if (active && !separated) {
                base = new Color(245, 140, 55);
            }
            GradientPaint bodyPaint = new GradientPaint(bodyX, y, base.brighter(), bodyX + stageWidth, y, base.darker());
            g2.setPaint(bodyPaint);
            g2.fillRoundRect(bodyX, y, stageWidth, stageHeight - 8, 18, 18);

            // panel lines / rivets
            g2.setColor(new Color(255, 255, 255, 45));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(bodyX + 10, y + 10, bodyX + 10, y + stageHeight - 18);
            g2.drawLine(bodyX + stageWidth - 10, y + 10, bodyX + stageWidth - 10, y + stageHeight - 18);
            g2.drawLine(bodyX + 8, y + stageHeight / 2, bodyX + stageWidth - 8, y + stageHeight / 2);
            g2.setColor(new Color(230, 240, 255, 140));
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawRoundRect(bodyX, y, stageWidth, stageHeight - 8, 18, 18);

            // labels
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(Font.BOLD, 12f));
            String label = "Ступень " + stageNumber;
            int labelY = y + 18;
            g2.drawString(label, centerX - g2.getFontMetrics().stringWidth(label) / 2, labelY);

            // window / emblem
            if (i == 2) {
                int wy = y + 23;
                g2.setColor(new Color(20, 35, 60, 140));
                g2.fillOval(centerX - 9, wy, 18, 18);
                g2.setPaint(new GradientPaint(centerX - 7, wy + 2, new Color(140, 210, 255), centerX + 7, wy + 14, new Color(30, 90, 150)));
                g2.fillOval(centerX - 7, wy + 2, 14, 14);
                g2.setColor(new Color(220, 245, 255, 160));
                g2.drawOval(centerX - 7, wy + 2, 14, 14);
            }

            g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
            String status = state == null ? "\u0421\u0442\u0430\u0440\u0442" : (separated ? "\u043e\u0442\u0434\u0435\u043b\u0435\u043d\u0430" : (active ? "\u0430\u043a\u0442\u0438\u0432\u043d\u0430" : "\u043e\u0436\u0438\u0434\u0430\u0435\u0442"));
            g2.setColor(separated ? new Color(205, 210, 220) : new Color(240, 246, 255));
            int statusY = (i == 2) ? y + 56 : y + 38;
            g2.drawString(status, centerX - g2.getFontMetrics().stringWidth(status) / 2, statusY);

            if (active && !separated && state != null) {
                float pulse = 0.45f + (float) (Math.sin(tick * 0.25) * 0.15);
                g2.setColor(new Color(255, 210, 120, (int) (pulse * 255)));
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawRoundRect(bodyX - 4, y - 4, stageWidth + 8, stageHeight, 22, 22);
            }

            // engine bells
            g2.setColor(new Color(150, 160, 180));
            g2.fillRoundRect(bodyX + 10, y + stageHeight - 12, 20, 10, 4, 4);
            g2.fillRoundRect(bodyX + stageWidth - 30, y + stageHeight - 12, 20, 10, 4, 4);
            g2.setColor(new Color(90, 100, 120));
            g2.drawRoundRect(bodyX + 10, y + stageHeight - 12, 20, 10, 4, 4);
            g2.drawRoundRect(bodyX + stageWidth - 30, y + stageHeight - 12, 20, 10, 4, 4);
        }

        // nose cone
        int topY = baseY - 3 * stageHeight;
        g2.setPaint(new GradientPaint(centerX, topY - 62, new Color(250, 110, 100), centerX, topY, new Color(170, 45, 45)));
        int[] xs = {centerX, centerX - 43, centerX + 43};
        int[] ys = {topY - 62, topY, topY};
        g2.fillPolygon(xs, ys, 3);
        g2.setColor(new Color(255, 225, 225, 160));
        g2.drawPolygon(xs, ys, 3);
        g2.setColor(new Color(255, 255, 255, 60));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(centerX - 10, topY - 38, centerX - 28, topY - 2);

        // flame
        if (flying) {
            paintFlame(g2, centerX, baseY);
        }
    }

    private void paintFlame(Graphics2D g2, int centerX, int baseY) {
        int flicker = (int) (Math.sin(tick * 0.8) * 6 + Math.cos(tick * 1.3) * 4);
        int flameH = 58 + flicker;
        int flameW = 20;
        g2.setPaint(new GradientPaint(centerX, baseY, new Color(255, 255, 210), centerX, baseY + flameH, new Color(255, 80, 10, 0)));
        g2.fillPolygon(new int[]{centerX - flameW, centerX, centerX + flameW}, new int[]{baseY, baseY + flameH, baseY}, 3);
        g2.setPaint(new GradientPaint(centerX, baseY, new Color(255, 245, 170), centerX, baseY + flameH - 16, new Color(255, 150, 30, 0)));
        g2.fillPolygon(new int[]{centerX - flameW / 2, centerX, centerX + flameW / 2}, new int[]{baseY, baseY + flameH - 16, baseY}, 3);
        g2.setColor(new Color(255, 240, 180, 180));
        g2.fillOval(centerX - 12, baseY - 6, 24, 12);
    }

    private void paintHud(Graphics2D g2, int w, int h) {
        g2.setColor(TEXT);
        g2.setFont(getFont().deriveFont(Font.BOLD, 14f));
        String alt = state == null ? "\u0412\u044b\u0441\u043e\u0442\u0430: 0 \u043c" : String.format("\u0412\u044b\u0441\u043e\u0442\u0430: %.1f \u043c", state.getAltitude());
        String vel = state == null ? "\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c: 0 \u043c/\u0441" : String.format("\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c: %.1f \u043c/\u0441", state.getVelocity());
        String st = state == null ? "\u041e\u0441\u0442\u0430\u043b\u043e\u0441\u044c \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439: 3" : "\u041e\u0441\u0442\u0430\u043b\u043e\u0441\u044c \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439: " + state.getStagesLeft();
        g2.drawString(alt, 16, 28);
        g2.drawString(vel, 16, 48);
        g2.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        g2.setColor(new Color(185, 205, 235));
        g2.drawString(st, 16, 68);

        // legend
        int lx = w - 160;
        int ly = 36;
        g2.setColor(new Color(18, 28, 46, 190));
        g2.fillRoundRect(lx - 12, ly - 20, 156, 92, 12, 12);
        g2.setColor(new Color(110, 140, 180));
        g2.drawRoundRect(lx - 12, ly - 20, 156, 92, 12, 12);
        legend(g2, lx, ly, new Color(245, 140, 55), "активная");
        legend(g2, lx, ly + 22, new Color(82, 140, 215), "ожидает");
        legend(g2, lx, ly + 44, new Color(92, 98, 112), "отделена");

        // small hint
        if (state != null && !state.isFinished() && state.getTime() > 0.0) {
            String hint = "Идёт симуляция";
            g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
            g2.setColor(new Color(170, 220, 170));
            g2.drawString(hint, lx, ly + 68);
        } else if (state != null && state.isFinished()) {
            g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
            g2.setColor(new Color(255, 210, 120));
            g2.drawString("Симуляция завершена", lx - 2, ly + 68);
        } else {
            g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
            g2.setColor(new Color(170, 200, 235));
            g2.drawString("Готово к запуску", lx - 2, ly + 68);
        }
    }

    private boolean isSeparated(int stageNumber) {
        if (state == null) {
            return false;
        }
        if (state.getActiveStageIndex() == -1) {
            return true;
        }
        return stageNumber < state.getActiveStageIndex();
    }

    private void legend(Graphics2D g2, int x, int y, Color color, String text) {
        g2.setColor(color);
        g2.fillRoundRect(x, y - 10, 14, 14, 4, 4);
        g2.setColor(new Color(225, 235, 245));
        g2.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        g2.drawString(text, x + 22, y + 2);
    }

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        float it = 1f - t;
        return new Color(
                (int) (a.getRed() * it + b.getRed() * t),
                (int) (a.getGreen() * it + b.getGreen() * t),
                (int) (a.getBlue() * it + b.getBlue() * t));
    }

    private static void styleTitledBorder(JComponent c, Color color, Font font) {
        Border b = c.getBorder();
        if (b instanceof TitledBorder tb) {
            tb.setTitleColor(color);
            tb.setTitleFont(font);
            return;
        }
        if (b instanceof CompoundBorder cb) {
            Border inside = cb.getInsideBorder();
            Border outside = cb.getOutsideBorder();
            TitledBorder tb = null;
            if (inside instanceof TitledBorder) tb = (TitledBorder) inside;
            if (outside instanceof TitledBorder) tb = (TitledBorder) outside;
            if (inside instanceof CompoundBorder cb2) {
                if (cb2.getInsideBorder() instanceof TitledBorder) tb = (TitledBorder) cb2.getInsideBorder();
                if (cb2.getOutsideBorder() instanceof TitledBorder) tb = (TitledBorder) cb2.getOutsideBorder();
            }
            if (tb != null) {
                tb.setTitleColor(color);
                tb.setTitleFont(font);
            }
        }
    }
}
