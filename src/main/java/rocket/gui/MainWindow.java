package rocket.gui;

import rocket.controller.SimulationController;
import rocket.controller.SimulationListener;
import rocket.data.DataExporter;
import rocket.data.DatabaseExporter;
import rocket.data.TrendCollector;
import rocket.events.StageSeparationEvent;
import rocket.model.Rocket;
import rocket.model.RocketState;
import rocket.model.RocketStage;
import rocket.model.SimulationParameters;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingConstants;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MainWindow extends JFrame implements SimulationListener {
    private static final Color BG = new Color(18, 24, 38);
    private static final Color PANEL = new Color(28, 37, 56);
    private static final Color PANEL_2 = new Color(34, 45, 68);
    private static final Color ACCENT = new Color(76, 175, 255);
    private static final Color ACCENT_2 = new Color(255, 140, 66);
    private static final Color TEXT = new Color(235, 240, 248);
    private static final Color MUTED = new Color(160, 175, 196);

    private final SimulationController controller = new SimulationController();
    private final TrendCollector trendCollector = new TrendCollector();
    private final DataExporter dataExporter = new DataExporter();
    private final DatabaseExporter databaseExporter = new DatabaseExporter();
    private final List<RocketState> recordedStates = new ArrayList<>();

    private final SettingsPanel settingsPanel = new SettingsPanel();
    private final TelemetryPanel telemetryPanel = new TelemetryPanel();
    private final RocketView rocketView = new RocketView();
    private final GraphPanel graphPanel = new GraphPanel(trendCollector);
    private final EventsPanel eventsPanel = new EventsPanel();

    private final JButton startButton = createButton("Старт", new Color(46, 160, 98));
    private final JButton pauseButton = createButton("Пауза", new Color(196, 140, 40));
    private final JButton resumeButton = createButton("Продолжить", new Color(52, 140, 219));
    private final JButton resetButton = createButton("Сброс", new Color(120, 130, 150));
    private final JButton saveCsvButton = createButton("Сохранить CSV", new Color(78, 110, 170));
    private final JButton saveDbButton = createButton("Сохранить в БД", new Color(108, 92, 190));
    private final JSpinner speedSpinner = new JSpinner(new SpinnerNumberModel(10.0, 0.5, 200.0, 0.5));
    private final JLabel statusLabel = new JLabel("Готово к запуску");
    private final JLabel phaseLabel = new JLabel("Фаза: ожидание");

    private SimulationParameters currentParameters = SimulationParameters.defaults();

    public MainWindow() {
        super("Вариант 9 — Моделирование полета 3-ступенчатой ракеты-носителя");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1360, 820));
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(10, 10));

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        controller.addListener(this);
        wireActions();

        Timer uiTimer = new Timer(100, e -> {
            RocketState latest = controller.getLatestState();
            if (latest != null) {
                telemetryPanel.update(latest);
                rocketView.updateState(latest);
                phaseLabel.setText("Фаза: " + phaseText(latest));
            }
            graphPanel.repaint();
            rocketView.repaint();
        });
        uiTimer.start();

        applyParameters();
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 10));
        header.setOpaque(false);

        JPanel titleBlock = new JPanel(new BorderLayout());
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Симуляция полета 3-ступенчатой ракеты-носителя");
        title.setForeground(TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        JLabel subtitle = new JLabel("Вариант 9 • модель в отдельном потоке • события отделения ступеней • экспорт CSV/SQLite");
        subtitle.setForeground(MUTED);
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        titleBlock.add(title, BorderLayout.NORTH);
        titleBlock.add(subtitle, BorderLayout.SOUTH);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        JLabel speedLabel = new JLabel("Скорость x");
        speedLabel.setForeground(MUTED);
        speedLabel.setFont(speedLabel.getFont().deriveFont(Font.PLAIN, 12f));
        speedSpinner.setPreferredSize(new Dimension(72, 30));
        controls.add(speedLabel);
        controls.add(speedSpinner);
        controls.add(startButton);
        controls.add(pauseButton);
        controls.add(resumeButton);
        controls.add(resetButton);
        controls.add(saveCsvButton);
        controls.add(saveDbButton);

        header.add(titleBlock, BorderLayout.WEST);
        header.add(controls, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCenter() {
        stylePanel(settingsPanel);
        stylePanel(telemetryPanel);
        stylePanel(eventsPanel);

        JPanel left = new JPanel(new BorderLayout(10, 10));
        left.setOpaque(false);
        left.add(settingsPanel, BorderLayout.NORTH);
        left.add(telemetryPanel, BorderLayout.CENTER);

        JPanel visual = new JPanel(new BorderLayout(10, 10));
        visual.setOpaque(false);
        rocketView.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                new EmptyBorder(6, 6, 6, 6)));
        visual.add(rocketView, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(10, 10));
        right.setOpaque(false);
        right.add(graphPanel, BorderLayout.CENTER);
        right.add(eventsPanel, BorderLayout.SOUTH);
        graphPanel.setPreferredSize(new Dimension(600, 320));
        eventsPanel.setPreferredSize(new Dimension(600, 220));

        JSplitPane topSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, visual);
        topSplit.setResizeWeight(0.42);
        topSplit.setBorder(null);
        topSplit.setDividerSize(8);
        topSplit.setOpaque(false);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, topSplit, right);
        mainSplit.setResizeWeight(0.62);
        mainSplit.setBorder(null);
        mainSplit.setDividerSize(8);
        mainSplit.setOpaque(false);

        JPanel hint = new JPanel(new BorderLayout());
        hint.setBackground(PANEL_2);
        hint.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                new EmptyBorder(8, 10, 8, 10)));
        JLabel hintLabel = new JLabel("Подсказка: задайте параметры ступеней, нажмите «Старт». При исчерпании топлива ступень отделяется автоматически.");
        hintLabel.setForeground(MUTED);
        hint.add(hintLabel, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);
        center.add(mainSplit, BorderLayout.CENTER);
        center.add(hint, BorderLayout.SOUTH);
        return center;
    }

    private JPanel buildStatusBar() {
        JPanel status = new JPanel(new BorderLayout(10, 0));
        status.setBackground(PANEL);
        status.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                new EmptyBorder(8, 10, 8, 10)));
        statusLabel.setForeground(TEXT);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 12f));
        phaseLabel.setForeground(ACCENT);
        phaseLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        status.add(statusLabel, BorderLayout.WEST);
        status.add(phaseLabel, BorderLayout.EAST);
        return status;
    }

    private void wireActions() {
        speedSpinner.addChangeListener(e -> controller.setTimeScale(((Number) speedSpinner.getValue()).doubleValue()));
        controller.setTimeScale(((Number) speedSpinner.getValue()).doubleValue());
        settingsPanel.getApplyButton().addActionListener(e -> applyParameters());
        startButton.addActionListener(e -> {
            if (controller.getLatestState() == null || controller.getLatestState().isFinished()) {
                applyParameters();
            }
            controller.start();
            settingsPanel.setInputsEnabled(false);
        });
        pauseButton.addActionListener(e -> controller.pause());
        resumeButton.addActionListener(e -> controller.resume());
        resetButton.addActionListener(e -> {
            applyParameters();
            settingsPanel.setInputsEnabled(true);
        });
        saveCsvButton.addActionListener(e -> saveCsv());
        saveDbButton.addActionListener(e -> saveDb());
    }

    private void applyParameters() {
        try {
            List<RocketStage> stages = settingsPanel.buildStages();
            currentParameters = settingsPanel.buildParameters();
            validatePhysics(stages, currentParameters);
            Rocket rocket = new Rocket(stages);
            rocketView.setStages(stages);
            trendCollector.clear();
            dataExporter.clear();
            recordedStates.clear();
            eventsPanel.clear();
            controller.reset(rocket, currentParameters);
            telemetryPanel.update(controller.getLatestState());
            statusLabel.setText("Параметры применены. Готово к запуску.");
            phaseLabel.setText("Фаза: ожидание");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка параметров", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void validatePhysics(List<RocketStage> stages, SimulationParameters parameters) {
        double remainingMass = 0;
        for (RocketStage stage : stages) {
            remainingMass += stage.getTotalMass();
        }
        for (int i = 0; i < stages.size(); i++) {
            RocketStage stage = stages.get(i);
            double weight = remainingMass * parameters.getGravity();
            if (stage.getThrust() <= weight) {
                throw new IllegalArgumentException("Ступень " + (i + 1) + ": тяга должна превышать вес оставшейся ракеты (" + String.format("%.0f", weight) + " Н)");
            }
            remainingMass -= stage.getTotalMass();
        }
    }

    private void saveCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("simulation_result.csv"));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            try {
                dataExporter.export(path);
                eventsPanel.addMessage("CSV сохранен: " + path.getFileName());
                statusLabel.setText("CSV сохранен: " + path.getFileName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Не удалось сохранить CSV: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveDb() {
        try {
            synchronized (recordedStates) {
                if (recordedStates.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Нет данных для сохранения. Сначала запустите симуляцию.", "БД", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                databaseExporter.saveRun(currentParameters, new ArrayList<>(recordedStates));
            }
            eventsPanel.addMessage("Результаты сохранены в SQLite (simulation_results.db)");
            statusLabel.setText("Результаты сохранены в БД simulation_results.db");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Не удалось сохранить в БД: " + ex.getMessage(), "Ошибка БД", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void onStateUpdated(RocketState state) {
        telemetryPanel.update(state);
        trendCollector.add(state);
        dataExporter.addState(state);
        synchronized (recordedStates) {
            recordedStates.add(state);
        }
        graphPanel.repaint();
        rocketView.updateState(state);
        statusLabel.setText(String.format("t=%.2f с | h=%.1f м | v=%.1f м/с | ступень=%s",
                state.getTime(), state.getAltitude(), state.getVelocity(),
                state.getActiveStageIndex() <= 0 ? "-" : String.valueOf(state.getActiveStageIndex())));
    }

    @Override
    public void onStageSeparated(StageSeparationEvent event) {
        eventsPanel.addSeparation(event);
        statusLabel.setText("Отделение: " + event.getStageName());
    }

    @Override
    public void onSimulationFinished(RocketState finalState) {
        eventsPanel.addMessage(String.format("Симуляция завершена (t=%.2f с, h=%.2f м)", finalState.getTime(), finalState.getAltitude()));
        settingsPanel.setInputsEnabled(true);
        statusLabel.setText(String.format("Симуляция завершена. Время: %.2f с, высота: %.2f м", finalState.getTime(), finalState.getAltitude()));
        try {
            dataExporter.export(Path.of("simulation_result.csv"));
            eventsPanel.addMessage("Автосохранение CSV: simulation_result.csv");
        } catch (Exception ex) {
            eventsPanel.addMessage("Не удалось автосохранить CSV: " + ex.getMessage());
        }
    }

    @Override
    public void onSimulationMessage(String message) {
        eventsPanel.addMessage(message);
        statusLabel.setText(message);
    }

    private static void stylePanel(JPanel panel) {
        panel.setBackground(PANEL);
        panel.setForeground(TEXT);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createEmptyBorder(4, 4, 4, 4),
                        panel.getBorder()
                )));
    }

    private static JButton createButton(String text, Color color) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Color base = getModel().isPressed() ? color.darker() : (getModel().isRollover() ? color.brighter() : color);
                g2.setPaint(new GradientPaint(0, 0, base.brighter(), 0, getHeight(), base.darker()));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.setForeground(Color.WHITE);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 12f));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorder(new EmptyBorder(8, 14, 8, 14));
        return button;
    }

    private static String phaseText(RocketState state) {
        if (state.isFinished()) {
            return "завершено";
        }
        if (state.getActiveStageIndex() <= 0) {
            return "ожидание/завершено";
        }
        return "активна ступень " + state.getActiveStageIndex() + " (осталось " + state.getStagesLeft() + ")";
    }

    public static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    UIManager.put("control", PANEL);
                    UIManager.put("text", TEXT);
                    UIManager.put("nimbusBase", new Color(40, 55, 80));
                    UIManager.put("nimbusBlueGrey", new Color(50, 65, 92));
                    UIManager.put("nimbusLightBackground", PANEL_2);
                    UIManager.put("info", PANEL_2);
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // fallback to default look and feel
        }
    }
}
