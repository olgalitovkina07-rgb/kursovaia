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
        setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(70, 90, 125)), "\u0422\u0435\u043b\u0435\u043c\u0435\u0442\u0440\u0438\u044f"));
        styleTitledBorder(this, TEXT, getFont().deriveFont(Font.BOLD, 13f));
        setLayout(new BorderLayout(6, 6));

        availableMetrics.add("\u0412\u0440\u0435\u043c\u044f");
        availableMetrics.add("\u0412\u044b\u0441\u043e\u0442\u0430");
        availableMetrics.add("\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c");
        availableMetrics.add("\u0423\u0441\u043a\u043e\u0440\u0435\u043d\u0438\u0435");
        availableMetrics.add("\u041e\u0431\u0449\u0430\u044f \u043c\u0430\u0441\u0441\u0430");
        availableMetrics.add("\u0422\u043e\u043f\u043b\u0438\u0432\u043e \u0430\u043a\u0442\u0438\u0432\u043d\u043e\u0439 \u0441\u0442\u0443\u043f\u0435\u043d\u0438");
        availableMetrics.add("\u0410\u043a\u0442\u0438\u0432\u043d\u0430\u044f \u0441\u0442\u0443\u043f\u0435\u043d\u044c");
        availableMetrics.add("\u041e\u0441\u0442\u0430\u043b\u043e\u0441\u044c \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439");
        for (String metric : availableMetrics) {
            metricSelector.addItem(metric);
        }

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        controls.setOpaque(false);
        JLabel hint = new JLabel("\u041f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u044c:");
        hint.setForeground(MUTED);
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 12f));
        JButton addButton = smallButton("\u0414\u043e\u0431\u0430\u0432\u0438\u0442\u044c");
        JButton removeButton = smallButton("\u0423\u0431\u0440\u0430\u0442\u044c");
        metricSelector.setPreferredSize(new Dimension(220, 28));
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
        setValue("\u0412\u0440\u0435\u043c\u044f", String.format("%.2f \u0441", state.getTime()));
        setValue("\u0412\u044b\u0441\u043e\u0442\u0430", String.format("%.2f \u043c", state.getAltitude()));
        setValue("\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c", String.format("%.2f \u043c/\u0441", state.getVelocity()));
        setValue("\u0423\u0441\u043a\u043e\u0440\u0435\u043d\u0438\u0435", String.format("%.2f \u043c/\u0441^2", state.getAcceleration()));
        setValue("\u041e\u0431\u0449\u0430\u044f \u043c\u0430\u0441\u0441\u0430", String.format("%.2f \u043a\u0433", state.getTotalMass()));
        setValue("\u0422\u043e\u043f\u043b\u0438\u0432\u043e \u0430\u043a\u0442\u0438\u0432\u043d\u043e\u0439 \u0441\u0442\u0443\u043f\u0435\u043d\u0438", String.format("%.2f \u043a\u0433", state.getCurrentStageFuel()));
        setValue("\u0410\u043a\u0442\u0438\u0432\u043d\u0430\u044f \u0441\u0442\u0443\u043f\u0435\u043d\u044c", state.getActiveStageIndex() <= 0 ? "\u043d\u0435\u0442" : String.valueOf(state.getActiveStageIndex()));
        setValue("\u041e\u0441\u0442\u0430\u043b\u043e\u0441\u044c \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439", String.valueOf(state.getStagesLeft()));
        JLabel stage = valueLabels.get("\u0410\u043a\u0442\u0438\u0432\u043d\u0430\u044f \u0441\u0442\u0443\u043f\u0435\u043d\u044c");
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
