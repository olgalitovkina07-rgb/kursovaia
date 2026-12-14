package rocket.gui;

import rocket.model.RocketStage;
import rocket.model.SimulationParameters;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;
import javax.swing.border.CompoundBorder;
import javax.swing.JComponent;
import javax.swing.border.Border;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.GridBagConstraints;
import java.awt.Font;
import java.awt.Color;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

public class SettingsPanel extends JPanel {
    private static final Color PANEL = new Color(28, 37, 56);
    private static final Color TEXT = new Color(235, 240, 248);
    private static final Color MUTED = new Color(170, 184, 204);
    private static final Color FIELD = new Color(40, 52, 76);

    private final JSpinner[] dryMass = new JSpinner[3];
    private final JSpinner[] fuelMass = new JSpinner[3];
    private final JSpinner[] thrust = new JSpinner[3];
    private final JSpinner payloadSpinner;
    private final JSpinner gravitySpinner;
    private final JSpinner dtSpinner;
    private final JSpinner ispSpinner;
    private final JButton applyButton = new JButton("\u041f\u0440\u0438\u043c\u0435\u043d\u0438\u0442\u044c \u043f\u0430\u0440\u0430\u043c\u0435\u0442\u0440\u044b");

    public SettingsPanel() {
        setOpaque(true);
        setBackground(PANEL);
        setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(70, 90, 125)), "\u041f\u0430\u0440\u0430\u043c\u0435\u0442\u0440\u044b \u0437\u0430\u043f\u0443\u0441\u043a\u0430"));
        setLayout(new GridBagLayout());
        styleTitledBorder(this, TEXT, getFont().deriveFont(Font.BOLD, 13f));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 1; c.gridy = 0; add(label("\u0421\u0443\u0445\u0430\u044f \u043c\u0430\u0441\u0441\u0430, \u043a\u0433"), c);
        c.gridx = 2; add(label("\u0422\u043e\u043f\u043b\u0438\u0432\u043e, \u043a\u0433"), c);
        c.gridx = 3; add(label("\u0422\u044f\u0433\u0430, \u041d"), c);

        double[] defDry = {12000, 5000, 2000};
        double[] defFuel = {70000, 30000, 10000};
        double[] defThrust = {1500000, 500000, 150000};

        for (int i = 0; i < 3; i++) {
            c.gridy = i + 1;
            c.gridx = 0;
            add(label("\u0421\u0442\u0443\u043f\u0435\u043d\u044c " + (i + 1)), c);
            dryMass[i] = styledSpinner(new JSpinner(new SpinnerNumberModel(defDry[i], 100, 1_000_000, 100)));
            fuelMass[i] = styledSpinner(new JSpinner(new SpinnerNumberModel(defFuel[i], 100, 5_000_000, 100)));
            thrust[i] = styledSpinner(new JSpinner(new SpinnerNumberModel(defThrust[i], 1000, 50_000_000, 1000)));
            c.gridx = 1; add(dryMass[i], c);
            c.gridx = 2; add(fuelMass[i], c);
            c.gridx = 3; add(thrust[i], c);
        }

        c.gridy = 4; c.gridx = 0; add(label("g, \u043c/\u0441\u00b2"), c);
        gravitySpinner = styledSpinner(new JSpinner(new SpinnerNumberModel(SimulationParameters.DEFAULT_G, 0.1, 30.0, 0.1)));
        c.gridx = 1; add(gravitySpinner, c);
        c.gridx = 2; add(label("\u0428\u0430\u0433 dt, \u0441"), c);
        dtSpinner = styledSpinner(new JSpinner(new SpinnerNumberModel(SimulationParameters.DEFAULT_DT, 0.01, 1.0, 0.01)));
        c.gridx = 3; add(dtSpinner, c);

        c.gridy = 5; c.gridx = 0; add(label("\u041c\u0430\u0441\u0441\u0430 \u041f\u041d, \u043a\u0433"), c);
        payloadSpinner = styledSpinner(new JSpinner(new SpinnerNumberModel(1000.0, 0.0, 1_000_000.0, 50.0)));
        c.gridx = 1; add(payloadSpinner, c);
        c.gridx = 2; add(label("\u0422\u044f\u0433\u0430 \u043d\u0430 1 \u043a\u0433/\u0441 (Isp), \u041d"), c);
        ispSpinner = styledSpinner(new JSpinner(new SpinnerNumberModel(SimulationParameters.DEFAULT_SPECIFIC_IMPULSE, 100, 20000, 100)));
        c.gridx = 3; add(ispSpinner, c);

        styleApplyButton();
        c.gridy = 6; c.gridx = 2; c.gridwidth = 2;
        add(applyButton, c);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(MUTED);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 12f));
        return l;
    }

    private JSpinner styledSpinner(JSpinner spinner) {
        spinner.setFont(spinner.getFont().deriveFont(Font.PLAIN, 12f));
        JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) spinner.getEditor();
        editor.getTextField().setBackground(FIELD);
        editor.getTextField().setForeground(TEXT);
        editor.getTextField().setCaretColor(TEXT);
        editor.getTextField().setColumns(7);
        editor.getTextField().setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        editor.getTextField().setFocusLostBehavior(javax.swing.JFormattedTextField.PERSIST);
        spinner.setBorder(BorderFactory.createLineBorder(new Color(70, 90, 125)));
        spinner.setPreferredSize(new java.awt.Dimension(96, 28));
        return spinner;
    }

    private void styleApplyButton() {
        applyButton.setBackground(new Color(76, 120, 190));
        applyButton.setForeground(Color.WHITE);
        applyButton.setFocusPainted(false);
        applyButton.setFont(applyButton.getFont().deriveFont(Font.BOLD, 12f));
    }

    public JButton getApplyButton() {
        return applyButton;
    }

    public List<RocketStage> buildStages() {
        List<RocketStage> stages = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            stages.add(new RocketStage(
                    "\u0421\u0442\u0443\u043f\u0435\u043d\u044c " + (i + 1),
                    readDouble(dryMass[i], "\u0421\u0443\u0445\u0430\u044f \u043c\u0430\u0441\u0441\u0430, \u0441\u0442\u0443\u043f\u0435\u043d\u044c " + (i + 1), 100, 1_000_000, "\u043a\u0433"),
                    readDouble(fuelMass[i], "\u041c\u0430\u0441\u0441\u0430 \u0442\u043e\u043f\u043b\u0438\u0432\u0430, \u0441\u0442\u0443\u043f\u0435\u043d\u044c " + (i + 1), 100, 5_000_000, "\u043a\u0433"),
                    readDouble(thrust[i], "\u0422\u044f\u0433\u0430, \u0441\u0442\u0443\u043f\u0435\u043d\u044c " + (i + 1), 1000, 50_000_000, "\u041d")
            ));
        }
        return stages;
    }

    public double getPayloadMass() {
        return readDouble(payloadSpinner, "\u041c\u0430\u0441\u0441\u0430 \u043f\u043e\u043b\u0435\u0437\u043d\u043e\u0439 \u043d\u0430\u0433\u0440\u0443\u0437\u043a\u0438", 0, 1_000_000, "\u043a\u0433");
    }

    public SimulationParameters buildParameters() {
        return new SimulationParameters(
                readDouble(gravitySpinner, "g", 0.1, 30.0, "\u043c/\u0441\u00b2"),
                readDouble(dtSpinner, "\u0428\u0430\u0433 dt", 0.01, 1.0, "\u0441"),
                SimulationParameters.DEFAULT_MAX_TIME,
                readDouble(ispSpinner, "\u0422\u044f\u0433\u0430 \u043d\u0430 1 \u043a\u0433/\u0441 (Isp)", 100, 20000, "\u041d")
        );
    }

    private double readDouble(JSpinner spinner, String fieldName, double min, double max, String unit) {
        JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) spinner.getEditor();
        String text = editor.getTextField().getText().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(fieldName + ": \u043f\u043e\u043b\u0435 \u043f\u0443\u0441\u0442\u043e\u0435. \u0412\u0432\u0435\u0434\u0438\u0442\u0435 \u0447\u0438\u0441\u043b\u043e \u043e\u0442 " + format(min) + " \u0434\u043e " + format(max) + " " + unit + ".");
        }
        try {
            spinner.commitEdit();
        } catch (java.text.ParseException e) {
            Number parsed = tryParseNumber(text);
            if (parsed == null) {
                throw new IllegalArgumentException(fieldName + ": \"" + text + "\" \u043d\u0435 \u044f\u0432\u043b\u044f\u0435\u0442\u0441\u044f \u0447\u0438\u0441\u043b\u043e\u043c. \u0412\u0432\u0435\u0434\u0438\u0442\u0435 \u0447\u0438\u0441\u043b\u043e \u043e\u0442 " + format(min) + " \u0434\u043e " + format(max) + " " + unit + ".");
            }
            double value = parsed.doubleValue();
            if (value < min || value > max) {
                throw new IllegalArgumentException(fieldName + ": \u0437\u043d\u0430\u0447\u0435\u043d\u0438\u0435 " + format(value) + " \u0432\u043d\u0435 \u0434\u043e\u043f\u0443\u0441\u0442\u0438\u043c\u043e\u0433\u043e \u0434\u0438\u0430\u043f\u0430\u0437\u043e\u043d\u0430 [" + format(min) + "; " + format(max) + "] " + unit + ".");
            }
            throw new IllegalArgumentException(fieldName + ": \u043d\u0435\u0432\u0435\u0440\u043d\u044b\u0439 \u0444\u043e\u0440\u043c\u0430\u0442 \u0437\u043d\u0430\u0447\u0435\u043d\u0438\u044f \"" + text + "\". \u0412\u0432\u0435\u0434\u0438\u0442\u0435 \u0447\u0438\u0441\u043b\u043e \u043e\u0442 " + format(min) + " \u0434\u043e " + format(max) + " " + unit + ".");
        }
        Object value = spinner.getValue();
        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(fieldName + ": \u043d\u0435\u0432\u0435\u0440\u043d\u043e\u0435 \u0437\u043d\u0430\u0447\u0435\u043d\u0438\u0435. \u0412\u0432\u0435\u0434\u0438\u0442\u0435 \u0447\u0438\u0441\u043b\u043e \u043e\u0442 " + format(min) + " \u0434\u043e " + format(max) + " " + unit + ".");
        }
        double result = ((Number) value).doubleValue();
        if (Double.isNaN(result) || Double.isInfinite(result)) {
            throw new IllegalArgumentException(fieldName + ": \u0437\u043d\u0430\u0447\u0435\u043d\u0438\u0435 \u043d\u0435 \u044f\u0432\u043b\u044f\u0435\u0442\u0441\u044f \u043a\u043e\u043d\u0435\u0447\u043d\u044b\u043c \u0447\u0438\u0441\u043b\u043e\u043c. \u0412\u0432\u0435\u0434\u0438\u0442\u0435 \u0447\u0438\u0441\u043b\u043e \u043e\u0442 " + format(min) + " \u0434\u043e " + format(max) + " " + unit + ".");
        }
        if (result < min || result > max) {
            throw new IllegalArgumentException(fieldName + ": \u0437\u043d\u0430\u0447\u0435\u043d\u0438\u0435 " + format(result) + " \u0432\u043d\u0435 \u0434\u043e\u043f\u0443\u0441\u0442\u0438\u043c\u043e\u0433\u043e \u0434\u0438\u0430\u043f\u0430\u0437\u043e\u043d\u0430 [" + format(min) + "; " + format(max) + "] " + unit + ".");
        }
        return result;
    }

    private static Number tryParseNumber(String text) {
        try {
            java.text.NumberFormat fmt = java.text.NumberFormat.getInstance();
            java.text.ParsePosition pos = new java.text.ParsePosition(0);
            Number n = fmt.parse(text, pos);
            if (n == null || pos.getIndex() != text.length()) {
                return null;
            }
            return n;
        } catch (Exception e) {
            return null;
        }
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return String.format(java.util.Locale.US, "%.0f", value);
        }
        return String.format(java.util.Locale.US, "%.3f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    public void setInputsEnabled(boolean enabled) {
        for (int i = 0; i < 3; i++) {
            dryMass[i].setEnabled(enabled);
            fuelMass[i].setEnabled(enabled);
            thrust[i].setEnabled(enabled);
        }
        payloadSpinner.setEnabled(enabled);
        gravitySpinner.setEnabled(enabled);
        dtSpinner.setEnabled(enabled);
        ispSpinner.setEnabled(enabled);
        applyButton.setEnabled(enabled);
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
