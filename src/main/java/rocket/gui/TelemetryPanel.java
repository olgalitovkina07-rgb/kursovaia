package rocket.gui;

import rocket.model.RocketState;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;
import javax.swing.border.CompoundBorder;
import javax.swing.JComponent;
import javax.swing.border.Border;
import java.awt.GridLayout;
import java.awt.Font;
import java.awt.Color;

public class TelemetryPanel extends JPanel {
    private static final Color PANEL = new Color(28, 37, 56);
    private static final Color TEXT = new Color(235, 240, 248);
    private static final Color MUTED = new Color(170, 184, 204);
    private static final Color ACCENT = new Color(120, 200, 255);

    private final JLabel timeLabel = valueLabel();
    private final JLabel altitudeLabel = valueLabel();
    private final JLabel velocityLabel = valueLabel();
    private final JLabel accelerationLabel = valueLabel();
    private final JLabel massLabel = valueLabel();
    private final JLabel fuelLabel = valueLabel();
    private final JLabel stageLabel = valueLabel();
    private final JLabel stagesLeftLabel = valueLabel();

    public TelemetryPanel() {
        setOpaque(true);
        setBackground(PANEL);
        setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(70, 90, 125)), "Телеметрия"));
        styleTitledBorder(this, TEXT, getFont().deriveFont(Font.BOLD, 13f));
        setLayout(new GridLayout(0, 2, 8, 6));
        addRow("Время", timeLabel);
        addRow("Высота", altitudeLabel);
        addRow("Скорость", velocityLabel);
        addRow("Ускорение", accelerationLabel);
        addRow("Общая масса", massLabel);
        addRow("Топливо активной ступени", fuelLabel);
        addRow("Активная ступень", stageLabel);
        addRow("Оставшихся ступеней", stagesLeftLabel);
    }

    private void addRow(String name, JLabel value) {
        JLabel n = new JLabel(name);
        n.setForeground(MUTED);
        n.setFont(n.getFont().deriveFont(Font.PLAIN, 12f));
        add(n);
        add(value);
    }

    private static JLabel valueLabel() {
        JLabel l = new JLabel("-");
        l.setForeground(new Color(235, 240, 248));
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        return l;
    }

    public void update(RocketState state) {
        timeLabel.setText(String.format("%.2f s", state.getTime()));
        altitudeLabel.setText(String.format("%.2f m", state.getAltitude()));
        velocityLabel.setText(String.format("%.2f m/s", state.getVelocity()));
        accelerationLabel.setText(String.format("%.2f m/s^2", state.getAcceleration()));
        massLabel.setText(String.format("%.2f kg", state.getTotalMass()));
        fuelLabel.setText(String.format("%.2f kg", state.getCurrentStageFuel()));
        stageLabel.setText(state.getActiveStageIndex() <= 0 ? "нет" : String.valueOf(state.getActiveStageIndex()));
        stagesLeftLabel.setText(String.valueOf(state.getStagesLeft()));
        stageLabel.setForeground(state.getActiveStageIndex() > 0 ? ACCENT : TEXT);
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
            if (inside instanceof CompoundBorder) {
                CompoundBorder cb2 = (CompoundBorder) inside;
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
