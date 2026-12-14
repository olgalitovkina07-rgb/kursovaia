package rocket.gui;

import rocket.events.StageSeparationEvent;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;
import javax.swing.border.CompoundBorder;
import javax.swing.JComponent;
import javax.swing.border.Border;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

public class EventsPanel extends JPanel {
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private boolean autoScroll = true;

    public EventsPanel() {
        setOpaque(true);
        setBackground(new Color(28, 37, 56));
        setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(70, 90, 125)), "Журнал событий"));
        styleTitledBorder(this, new Color(235, 240, 248), getFont().deriveFont(Font.BOLD, 13f));
        setLayout(new BorderLayout());
        list.setBackground(new Color(20, 28, 44));
        list.setForeground(new Color(220, 230, 245));
        list.setSelectionBackground(new Color(60, 90, 140));
        list.setSelectionForeground(Color.WHITE);
        list.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(55, 72, 102)));
        scroll.getViewport().setBackground(new Color(20, 28, 44));
        add(scroll, BorderLayout.CENTER);
    }

    public void addMessage(String message) {
        model.addElement(message);
        if (autoScroll) {
            int last = model.size() - 1;
            if (last >= 0) {
                list.ensureIndexIsVisible(last);
            }
        }
    }

    public void addSeparation(StageSeparationEvent event) {
        addMessage(String.format("t=%.2f \u0441: \u043e\u0442\u0434\u0435\u043b\u0435\u043d\u0430 %s (h=%.1f \u043c, v=%.1f \u043c/\u0441)",
                event.getTime(), event.getStageName(), event.getAltitude(), event.getVelocity()));
    }

    public void clear() {
        model.clear();
    }

    public void setAutoScroll(boolean autoScroll) {
        this.autoScroll = autoScroll;
        if (autoScroll) {
            int last = model.size() - 1;
            if (last >= 0) {
                list.ensureIndexIsVisible(last);
            }
        }
    }

    public java.util.List<String> getMessages() {
        java.util.ArrayList<String> messages = new java.util.ArrayList<>();
        for (int i = 0; i < model.size(); i++) {
            messages.add(model.getElementAt(i));
        }
        return messages;
    }

    public void addMessages(java.util.List<String> messages) {
        for (String message : messages) {
            addMessage(message);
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
