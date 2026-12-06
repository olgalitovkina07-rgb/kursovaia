package rocket.gui;

import rocket.model.RocketState;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.TitledBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TelemetryPanel extends JPanel {
    private static final Color PANEL = new Color(28, 37, 56);
    private static final Color CARD = new Color(36, 47, 70);
    private static final Color TEXT = new Color(235, 240, 248);
    private static final Color MUTED = new Color(170, 184, 204);
    private static final Color ACCENT = new Color(120, 200, 255);

    private final Map<String, JLabel> valueLabels = new LinkedHashMap<>();
    private final JPanel cardsPanel = new JPanel(new GridLayout(0, 2, 8, 8));
    private final JComboBox<String> metricSelector = new JComboBox<>();
    private final List<String> availableMetrics = new ArrayList<>();
    private JPanel draggedCard;

    public TelemetryPanel() {
        setOpaque(true);
        setBackground(PANEL);
        setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(70, 90, 125)), "Телеметрия"));
        styleTitledBorder(this, TEXT, getFont().deriveFont(Font.BOLD, 13f));
        setLayout(new BorderLayout(6, 6));

        availableMetrics.add("Время");
        availableMetrics.add("Высота");
        availableMetrics.add("Скорость");
        availableMetrics.add("Ускорение");
        availableMetrics.add("Общая масса");
        availableMetrics.add("Топливо активной ступени");
        availableMetrics.add("Активная ступень");
        availableMetrics.add("Оставшихся ступеней");
        for (String metric : availableMetrics) {
            metricSelector.addItem(metric);
        }

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        controls.setOpaque(false);
        JLabel hint = new JLabel("Показатели:");
        hint.setForeground(MUTED);
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 12f));
        JButton addButton = smallButton("Добавить");
        JButton removeButton = smallButton("Убрать");
        metricSelector.setPreferredSize(new Dimension(180, 28));
        controls.add(hint);
        controls.add(metricSelector);
        controls.add(addButton);
        controls.add(removeButton);

        cardsPanel.setOpaque(false);
        JScrollPane scroll = new JScrollPane(cardsPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        add(controls, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        addButton.addActionListener(e -> addSelectedMetric());
        removeButton.addActionListener(e -> removeSelectedMetric());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateColumns();
            }
        });

        for (String metric : availableMetrics) {
            addMetric(metric);
        }
    }

    private JButton smallButton(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setBackground(new Color(64, 88, 128));
        button.setForeground(Color.WHITE);
        button.setFont(button.getFont().deriveFont(Font.PLAIN, 11f));
        return button;
    }

    private void addSelectedMetric() {
        Object selected = metricSelector.getSelectedItem();
        if (selected != null) {
            addMetric(selected.toString());
        }
    }

    private void removeSelectedMetric() {
        Object selected = metricSelector.getSelectedItem();
        if (selected == null) {
            return;
        }
        JLabel label = valueLabels.remove(selected.toString());
        if (label == null) {
            return;
        }
        JPanel parent = (JPanel) label.getParent();
        cardsPanel.remove(parent);
        cardsPanel.revalidate();
        cardsPanel.repaint();
        updateColumns();
    }

    private void addMetric(String name) {
        if (valueLabels.containsKey(name)) {
            return;
        }
        JLabel value = valueLabel();
        valueLabels.put(name, value);

        JPanel card = new JPanel(new BorderLayout(4, 2));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 90, 125)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        JLabel title = new JLabel(name);
        title.setForeground(MUTED);
        title.setFont(title.getFont().deriveFont(Font.PLAIN, 12f));
        card.add(title, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        installDrag(card);

        cardsPanel.add(card);
        cardsPanel.revalidate();
        cardsPanel.repaint();
        updateColumns();
    }

    private void installDrag(JPanel card) {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                draggedCard = card;
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ACCENT, 2),
                        BorderFactory.createEmptyBorder(5, 7, 5, 7)));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (draggedCard != null) {
                    draggedCard.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(new Color(70, 90, 125)),
                            BorderFactory.createEmptyBorder(6, 8, 6, 8)));
                }
                draggedCard = null;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (draggedCard == null) {
                    return;
                }
                Component target = cardsPanel.getComponentAt(card.getX() + e.getX(), card.getY() + e.getY());
                if (!(target instanceof JPanel) || target == card || target.getParent() != cardsPanel) {
                    return;
                }
                int from = indexOfComponent(card);
                int to = indexOfComponent(target);
                if (from < 0 || to < 0 || from == to) {
                    return;
                }
                cardsPanel.remove(card);
                cardsPanel.add(card, to);
                cardsPanel.revalidate();
                cardsPanel.repaint();
            }
        };
        card.addMouseListener(adapter);
        card.addMouseMotionListener(adapter);
        for (Component c : card.getComponents()) {
            c.addMouseListener(adapter);
            c.addMouseMotionListener(adapter);
        }
    }

    private int indexOfComponent(Component component) {
        Component[] components = cardsPanel.getComponents();
        for (int i = 0; i < components.length; i++) {
            if (components[i] == component) {
                return i;
            }
        }
        return -1;
    }

    private void updateColumns() {
        int width = Math.max(1, cardsPanel.getWidth());
        int columns = Math.max(1, Math.min(4, width / 220));
        GridLayout layout = (GridLayout) cardsPanel.getLayout();
        layout.setColumns(columns);
        cardsPanel.revalidate();
    }

    private static JLabel valueLabel() {
        JLabel l = new JLabel("-");
        l.setForeground(new Color(235, 240, 248));
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        return l;
    }

    public void update(RocketState state) {
        setValue("Время", String.format("%.2f s", state.getTime()));
        setValue("Высота", String.format("%.2f m", state.getAltitude()));
        setValue("Скорость", String.format("%.2f m/s", state.getVelocity()));
        setValue("Ускорение", String.format("%.2f m/s^2", state.getAcceleration()));
        setValue("Общая масса", String.format("%.2f kg", state.getTotalMass()));
        setValue("Топливо активной ступени", String.format("%.2f kg", state.getCurrentStageFuel()));
        setValue("Активная ступень", state.getActiveStageIndex() <= 0 ? "нет" : String.valueOf(state.getActiveStageIndex()));
        setValue("Оставшихся ступеней", String.valueOf(state.getStagesLeft()));
        JLabel stage = valueLabels.get("Активная ступень");
        if (stage != null) {
            stage.setForeground(state.getActiveStageIndex() > 0 ? ACCENT : TEXT);
        }
    }

    private void setValue(String metric, String value) {
        JLabel label = valueLabels.get(metric);
        if (label != null) {
            label.setText(value);
        }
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

