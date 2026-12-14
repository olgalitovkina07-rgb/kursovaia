package rocket.gui;

import rocket.controller.SimulationController;
import rocket.controller.SimulationListener;
import rocket.data.DataExporter;
import rocket.data.DatabaseExporter;
import rocket.data.TrendCollector;
import rocket.data.TrendFile;
import rocket.events.StageSeparationEvent;
import rocket.model.Rocket;
import rocket.model.RocketState;
import rocket.model.RocketStage;
import rocket.model.SimulationParameters;
import rocket.physics.PerformanceBenchmark;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingConstants;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.JCheckBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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
    private final javax.swing.JCheckBox showAltitudeCheck = new javax.swing.JCheckBox("\u0412\u044b\u0441\u043e\u0442\u0430", true);
    private final javax.swing.JCheckBox showVelocityCheck = new javax.swing.JCheckBox("\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c", true);
    private final javax.swing.JCheckBox showMassCheck = new javax.swing.JCheckBox("\u041c\u0430\u0441\u0441\u0430", true);
    private final JSpinner periodSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 10));
    private final List<GraphPanel> extraGraphPanels = new ArrayList<>();
    private JFrame graphsFrame;
    private JFrame telemetryFrame;
    private JFrame eventsFrame;
    private TestsWindow testsFrame;

    private final JButton startButton = createButton("\u0421\u0442\u0430\u0440\u0442", new Color(46, 160, 98));
    private final JButton pauseButton = createButton("\u041f\u0430\u0443\u0437\u0430", new Color(196, 140, 40));
    private final JButton resumeButton = createButton("\u041f\u0440\u043e\u0434\u043e\u043b\u0436\u0438\u0442\u044c", new Color(52, 140, 219));
    private final JButton resetButton = createButton("\u0421\u0431\u0440\u043e\u0441", new Color(120, 130, 150));
    private final JButton benchmarkButton = createButton("\u0421\u0440\u0430\u0432\u043d\u0438\u0442\u044c JNI/Java", new Color(120, 110, 80));
    private final JSpinner speedSpinner = new JSpinner(new SpinnerNumberModel(10.0, 0.5, 200.0, 0.5));
    private final JSpinner sampleIntervalSpinner = new JSpinner(new SpinnerNumberModel(100, 20, 5000, 20));
    private final JSpinner displayPointsSpinner = new JSpinner(new SpinnerNumberModel(300, 20, 2000, 10));
    private final JLabel statusLabel = new JLabel("\u0413\u043e\u0442\u043e\u0432\u043e \u043a \u0437\u0430\u043f\u0443\u0441\u043a\u0443");
    private final JLabel phaseLabel = new JLabel("\u0424\u0430\u0437\u0430: \u043e\u0436\u0438\u0434\u0430\u043d\u0438\u0435");

    private SimulationParameters currentParameters = SimulationParameters.defaults();
    private long lastSampleAtMs = 0;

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
        setJMenuBar(buildMenuBar());

        controller.addListener(this);
        wireActions();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.shutdown();
                controller.removeListener(MainWindow.this);
            }
        });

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
        JPanel header = new JPanel(new BorderLayout(6, 6));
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

        JPanel controls = new JPanel(new java.awt.GridLayout(2, 1, 0, 4));
        controls.setOpaque(false);

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row1.setOpaque(false);
        JLabel speedLabel = new JLabel("Скорость симуляции x");
        speedLabel.setForeground(MUTED);
        speedLabel.setFont(speedLabel.getFont().deriveFont(Font.PLAIN, 12f));
        speedSpinner.setPreferredSize(new Dimension(72, 30));
        JLabel intervalLabel = new JLabel("Опрос, мс");
        intervalLabel.setForeground(MUTED);
        intervalLabel.setFont(intervalLabel.getFont().deriveFont(Font.PLAIN, 12f));
        sampleIntervalSpinner.setPreferredSize(new Dimension(72, 30));
        row1.add(speedLabel);
        row1.add(speedSpinner);
        row1.add(intervalLabel);
        row1.add(sampleIntervalSpinner);
        row1.add(startButton);
        row1.add(pauseButton);
        row1.add(resumeButton);
        row1.add(resetButton);
        row1.add(benchmarkButton);

        controls.add(row1);

        header.add(titleBlock, BorderLayout.NORTH);
        header.add(controls, BorderLayout.CENTER);
        return header;
    }

        private JPanel buildCenter() {
        stylePanel(settingsPanel);

        JPanel hintPanel = new JPanel(new BorderLayout());
        hintPanel.setBackground(PANEL_2);
        hintPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                new EmptyBorder(6, 10, 6, 10)));
        JLabel hintLabel = new JLabel("<html><span style='font-size:10px'>\u041f\u0430\u0440\u0430\u043c\u0435\u0442\u0440\u044b \u0441\u043b\u0435\u0432\u0430, \u00ab\u0421\u0442\u0430\u0440\u0442\u00bb \u2014 \u0432\u0432\u0435\u0440\u0445\u0443. \u0413\u0440\u0430\u0444\u0438\u043a\u0438/\u0442\u0435\u043b\u0435\u043c\u0435\u0442\u0440\u0438\u044f/\u0436\u0443\u0440\u043d\u0430\u043b \u2014 \u043c\u0435\u043d\u044e \u00ab\u041e\u043a\u043d\u0430\u00bb.</span></html>");
        hintLabel.setForeground(MUTED);
        hintPanel.add(hintLabel, BorderLayout.CENTER);
        hintPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        JPanel settingsWrap = new JPanel(new BorderLayout());
        settingsWrap.setOpaque(false);
        settingsWrap.add(settingsPanel, BorderLayout.NORTH);

        JScrollPane settingsScroll = new JScrollPane(settingsWrap);
        settingsScroll.setBorder(null);
        settingsScroll.setOpaque(false);
        settingsScroll.getViewport().setOpaque(false);
        settingsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        settingsScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        settingsScroll.getVerticalScrollBar().setUnitIncrement(16);
        settingsScroll.getHorizontalScrollBar().setUnitIncrement(16);
        settingsScroll.setMinimumSize(new Dimension(260, 200));

        JPanel left = new JPanel(new BorderLayout(10, 10));
        left.setOpaque(false);
        left.add(settingsScroll, BorderLayout.CENTER);
        left.add(hintPanel, BorderLayout.SOUTH);
        left.setMinimumSize(new Dimension(260, 200));

        JPanel visual = new JPanel(new BorderLayout(10, 10));
        visual.setOpaque(false);
        rocketView.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                new EmptyBorder(6, 6, 6, 6)));
        visual.add(rocketView, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, visual);
        split.setResizeWeight(0.0);
        split.setBorder(null);
        split.setDividerSize(8);
        split.setContinuousLayout(true);
        split.setOpaque(false);
        left.setPreferredSize(new Dimension(440, 700));
        left.setMinimumSize(new Dimension(300, 200));
        visual.setMinimumSize(new Dimension(350, 300));
        Runnable fixDivider = () -> {
            int w = split.getWidth();
            if (w > 1100) {
                split.setDividerLocation(450);
            } else if (w > 0) {
                split.setDividerLocation(Math.max(300, Math.min(450, (int) (w * 0.38))));
            }
        };
        SwingUtilities.invokeLater(fixDivider);
        split.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                if (split.getDividerLocation() < 280) {
                    fixDivider.run();
                }
            }
        });

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(split, BorderLayout.CENTER);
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
        java.awt.event.ActionListener graphOptions = e -> updateGraphOptions();
        showAltitudeCheck.addActionListener(graphOptions);
        showVelocityCheck.addActionListener(graphOptions);
        showMassCheck.addActionListener(graphOptions);
        periodSpinner.addChangeListener(e -> updateGraphOptions());
        displayPointsSpinner.addChangeListener(e -> updateGraphOptions());
        benchmarkButton.addActionListener(e -> runBenchmark());
        updateGraphOptions();
        startButton.addActionListener(e -> {
            if (controller.getLatestState() == null || controller.getLatestState().isFinished()) {
                if (!applyParameters()) {
                    return;
                }
            }
            controller.start();
            settingsPanel.setInputsEnabled(false);
        });
        pauseButton.addActionListener(e -> controller.pause());
        resumeButton.addActionListener(e -> controller.resume());
        resetButton.addActionListener(e -> {
            if (applyParameters()) {
                settingsPanel.setInputsEnabled(true);
            }
        });
    }

    private boolean applyParameters() {
        try {
            List<RocketStage> stages = settingsPanel.buildStages();
            currentParameters = settingsPanel.buildParameters();
            Rocket rocket = new Rocket(stages, settingsPanel.getPayloadMass());
            rocket.validateThrustExceedsWeight(currentParameters.getGravity());
            rocketView.setStages(stages);
            graphPanel.clearData();
            for (GraphPanel panel : extraGraphPanels) {
                panel.repaint();
            }
            dataExporter.clear();
            recordedStates.clear();
            eventsPanel.clear();
            lastSampleAtMs = 0;
            controller.reset(rocket, currentParameters);
            telemetryPanel.update(controller.getLatestState());
            statusLabel.setText("\u041f\u0430\u0440\u0430\u043c\u0435\u0442\u0440\u044b \u043f\u0440\u0438\u043c\u0435\u043d\u0435\u043d\u044b. \u0413\u043e\u0442\u043e\u0432\u043e \u043a \u0437\u0430\u043f\u0443\u0441\u043a\u0443.");
            phaseLabel.setText("\u0424\u0430\u0437\u0430: \u043e\u0436\u0438\u0434\u0430\u043d\u0438\u0435");
            return true;
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "\u041e\u0448\u0438\u0431\u043a\u0430 \u043f\u0430\u0440\u0430\u043c\u0435\u0442\u0440\u043e\u0432", JOptionPane.ERROR_MESSAGE);
            return false;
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
                eventsPanel.addMessage("CSV \u0441\u043e\u0445\u0440\u0430\u043d\u0451\u043d: " + path.getFileName());
                statusLabel.setText("CSV \u0441\u043e\u0445\u0440\u0430\u043d\u0451\u043d: " + path.getFileName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c CSV: " + ex.getMessage(), "\u041e\u0448\u0438\u0431\u043a\u0430", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveDb() {
        try {
            synchronized (recordedStates) {
                if (recordedStates.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "\u041d\u0435\u0442 \u0434\u0430\u043d\u043d\u044b\u0445 \u0434\u043b\u044f \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u0438\u044f. \u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0437\u0430\u043f\u0443\u0441\u0442\u0438\u0442\u0435 \u0441\u0438\u043c\u0443\u043b\u044f\u0446\u0438\u044e.", "\u0411\u0414", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                databaseExporter.saveRun(currentParameters, new ArrayList<>(recordedStates));
            }
            eventsPanel.addMessage("\u0420\u0435\u0437\u0443\u043b\u044c\u0442\u0430\u0442\u044b \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u044b \u0432 SQLite (simulation_results.db)");
            statusLabel.setText("\u0420\u0435\u0437\u0443\u043b\u044c\u0442\u0430\u0442\u044b \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u044b \u0432 \u0411\u0414 simulation_results.db");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c \u0432 \u0411\u0414: " + ex.getMessage(), "\u041e\u0448\u0438\u0431\u043a\u0430 \u0411\u0414", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDb() {
        try {
            List<Long> runs = databaseExporter.listRuns();
            if (runs.isEmpty()) {
                JOptionPane.showMessageDialog(this, "\u0412 \u0411\u0414 \u043d\u0435\u0442 \u0441\u043e\u0445\u0440\u0430\u043d\u0451\u043d\u043d\u044b\u0445 \u043f\u0440\u043e\u0433\u043e\u043d\u043e\u0432.", "\u0411\u0414", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String input = JOptionPane.showInputDialog(this,
                    "\u0414\u043e\u0441\u0442\u0443\u043f\u043d\u044b\u0435 ID \u043f\u0440\u043e\u0433\u043e\u043d\u043e\u0432: " + runs + "\n\u0412\u0432\u0435\u0434\u0438\u0442\u0435 ID \u043f\u0440\u043e\u0433\u043e\u043d\u0430 \u0434\u043b\u044f \u0437\u0430\u0433\u0440\u0443\u0437\u043a\u0438:",
                    String.valueOf(runs.get(runs.size() - 1)));
            if (input == null || input.isBlank()) {
                return;
            }
            long runId = Long.parseLong(input.trim());
            List<RocketState> states = databaseExporter.loadRun(runId);
            if (states.isEmpty()) {
                JOptionPane.showMessageDialog(this, "\u041f\u0440\u043e\u0433\u043e\u043d " + runId + " \u043d\u0435 \u0441\u043e\u0434\u0435\u0440\u0436\u0438\u0442 \u0442\u043e\u0447\u0435\u043a.", "\u0411\u0414", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            loadStatesAsTrend(states, "\u0411\u0414, \u043f\u0440\u043e\u0433\u043e\u043d " + runId);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "\u041d\u0435\u043a\u043e\u0440\u0440\u0435\u043a\u0442\u043d\u044b\u0439 ID \u043f\u0440\u043e\u0433\u043e\u043d\u0430.", "\u041e\u0448\u0438\u0431\u043a\u0430 \u0411\u0414", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0437\u0430\u0433\u0440\u0443\u0437\u0438\u0442\u044c \u0438\u0437 \u0411\u0414: " + ex.getMessage(), "\u041e\u0448\u0438\u0431\u043a\u0430 \u0411\u0414", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveTrends() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("trends.bin"));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            try {
                TrendFile.save(path, trendCollector);
                eventsPanel.addMessage("\u0422\u0440\u0435\u043d\u0434\u044b \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u044b: " + path.getFileName());
                statusLabel.setText("\u0422\u0440\u0435\u043d\u0434\u044b \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u044b: " + path.getFileName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c \u0442\u0440\u0435\u043d\u0434\u044b: " + ex.getMessage(), "\u041e\u0448\u0438\u0431\u043a\u0430", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadTrends() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("trends.bin"));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            try {
                TrendCollector loaded = TrendFile.load(path);
                replaceTrendCollector(loaded);
                eventsPanel.addMessage("\u0422\u0440\u0435\u043d\u0434\u044b \u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d\u044b: " + path.getFileName());
                statusLabel.setText("\u0422\u0440\u0435\u043d\u0434\u044b \u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d\u044b: " + path.getFileName());
                graphPanel.repaint();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0437\u0430\u0433\u0440\u0443\u0437\u0438\u0442\u044c \u0442\u0440\u0435\u043d\u0434\u044b: " + ex.getMessage(), "\u041e\u0448\u0438\u0431\u043a\u0430", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("simulation_result.csv"));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            try {
                List<RocketState> states = readStatesFromCsv(path);
                if (states.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "\u0412 CSV \u043d\u0435\u0442 \u0434\u0430\u043d\u043d\u044b\u0445.", "CSV", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                loadStatesAsTrend(states, "CSV " + path.getFileName());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0437\u0430\u0433\u0440\u0443\u0437\u0438\u0442\u044c CSV: " + ex.getMessage(), "\u041e\u0448\u0438\u0431\u043a\u0430", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private List<RocketState> readStatesFromCsv(Path path) throws IOException {
        List<String> lines = java.nio.file.Files.readAllLines(path);
        List<RocketState> states = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] p = line.split(",", -1);
            if (p.length < 9) {
                continue;
            }
            states.add(new RocketState(
                    Double.parseDouble(p[0]),
                    Double.parseDouble(p[1]),
                    Double.parseDouble(p[2]),
                    Double.parseDouble(p[3]),
                    Double.parseDouble(p[4]),
                    Double.parseDouble(p[5]),
                    Integer.parseInt(p[6]),
                    Integer.parseInt(p[7]),
                    false,
                    p[8].isEmpty() ? null : p[8]));
        }
        return states;
    }

    private void loadStatesAsTrend(List<RocketState> states, String source) {
        TrendCollector loaded = new TrendCollector();
        for (RocketState state : states) {
            loaded.add(state);
        }
        replaceTrendCollector(loaded);
        synchronized (recordedStates) {
            recordedStates.clear();
            recordedStates.addAll(states);
        }
        RocketState last = states.get(states.size() - 1);
        telemetryPanel.update(last);
        rocketView.updateState(last);
        graphPanel.repaint();
        rocketView.repaint();
        eventsPanel.addMessage("\u0417\u0430\u0433\u0440\u0443\u0436\u0435\u043d\u044b \u0434\u0430\u043d\u043d\u044b\u0435: " + source + " (" + states.size() + " \u0442\u043e\u0447\u0435\u043a)");
        statusLabel.setText("\u0417\u0430\u0433\u0440\u0443\u0436\u0435\u043d\u044b \u0434\u0430\u043d\u043d\u044b\u0435: " + source);
        phaseLabel.setText("\u0424\u0430\u0437\u0430: \u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d\u043d\u044b\u0435 \u0434\u0430\u043d\u043d\u044b\u0435");
    }

    private void replaceTrendCollector(TrendCollector loaded) {
        graphPanel.clearData();
        List<TrendCollector.Point> a = loaded.getAltitude();
        List<TrendCollector.Point> v = loaded.getVelocity();
        List<TrendCollector.Point> m = loaded.getMass();
        int n = Math.min(a.size(), Math.min(v.size(), m.size()));
        for (int i = 0; i < n; i++) {
            graphPanel.addValue(a.get(i).t, a.get(i).value, v.get(i).value, m.get(i).value);
        }
        for (GraphPanel panel : extraGraphPanels) {
            panel.repaint();
        }
    }

    private void updateGraphOptions() {
        boolean alt = showAltitudeCheck.isSelected();
        boolean vel = showVelocityCheck.isSelected();
        boolean mass = showMassCheck.isSelected();
        double period = ((Number) periodSpinner.getValue()).doubleValue();
        int lastN = ((Number) displayPointsSpinner.getValue()).intValue();
        graphPanel.setSeriesVisible(alt, vel, mass);
        graphPanel.setPeriodSeconds(period);
        graphPanel.setDisplayLastN(lastN);
        for (GraphPanel panel : extraGraphPanels) {
            panel.setSeriesVisible(alt, vel, mass);
            panel.setPeriodSeconds(period);
            panel.setDisplayLastN(lastN);
        }
    }


    private javax.swing.JMenuBar buildMenuBar() {
        javax.swing.JMenuBar bar = new javax.swing.JMenuBar();
        bar.setBackground(PANEL);
        bar.setBorder(BorderFactory.createLineBorder(new Color(55, 72, 102)));

        javax.swing.JMenu windows = new javax.swing.JMenu("\u041e\u043a\u043d\u0430");
        windows.setForeground(TEXT);
        javax.swing.JMenuItem graphsItem = new javax.swing.JMenuItem("\u0413\u0440\u0430\u0444\u0438\u043a\u0438...");
        javax.swing.JMenuItem telemetryItem = new javax.swing.JMenuItem("\u0422\u0435\u043b\u0435\u043c\u0435\u0442\u0440\u0438\u044f...");
        javax.swing.JMenuItem eventsItem = new javax.swing.JMenuItem("\u0416\u0443\u0440\u043d\u0430\u043b \u0441\u043e\u0431\u044b\u0442\u0438\u0439...");
        graphsItem.addActionListener(e -> openGraphsWindow());
        telemetryItem.addActionListener(e -> openTelemetryWindow());
        eventsItem.addActionListener(e -> openEventsWindow());
        javax.swing.JMenuItem testsItem = new javax.swing.JMenuItem("\u0422\u0435\u0441\u0442\u0438\u0440\u043e\u0432\u0430\u043d\u0438\u0435 \u0438 JNI...");
        testsItem.addActionListener(e -> openTestsWindow());
        windows.add(graphsItem);
        windows.add(telemetryItem);
        windows.add(eventsItem);
        windows.addSeparator();
        windows.add(testsItem);

        javax.swing.JMenu data = new javax.swing.JMenu("\u0414\u0430\u043d\u043d\u044b\u0435");
        data.setForeground(TEXT);
        javax.swing.JMenuItem saveCsv = new javax.swing.JMenuItem("\u0421\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c CSV...");
        javax.swing.JMenuItem loadCsv = new javax.swing.JMenuItem("\u0417\u0430\u0433\u0440\u0443\u0437\u0438\u0442\u044c CSV...");
        javax.swing.JMenuItem saveDb = new javax.swing.JMenuItem("\u0421\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c \u0432 \u0411\u0414...");
        javax.swing.JMenuItem loadDb = new javax.swing.JMenuItem("\u0417\u0430\u0433\u0440\u0443\u0437\u0438\u0442\u044c \u0438\u0437 \u0411\u0414...");
        javax.swing.JMenuItem saveTrend = new javax.swing.JMenuItem("\u0421\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c \u0442\u0440\u0435\u043d\u0434\u044b (bin)...");
        javax.swing.JMenuItem loadTrend = new javax.swing.JMenuItem("\u0417\u0430\u0433\u0440\u0443\u0437\u0438\u0442\u044c \u0442\u0440\u0435\u043d\u0434\u044b (bin)...");
        saveCsv.addActionListener(e -> saveCsv());
        loadCsv.addActionListener(e -> loadCsv());
        saveDb.addActionListener(e -> saveDb());
        loadDb.addActionListener(e -> loadDb());
        saveTrend.addActionListener(e -> saveTrends());
        loadTrend.addActionListener(e -> loadTrends());
        data.add(saveCsv);
        data.add(loadCsv);
        data.addSeparator();
        data.add(saveDb);
        data.add(loadDb);
        data.addSeparator();
        data.add(saveTrend);
        data.add(loadTrend);

        javax.swing.JMenu tools = new javax.swing.JMenu("\u0418\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442\u044b");
        tools.setForeground(TEXT);
        javax.swing.JMenuItem bench = new javax.swing.JMenuItem("\u0421\u0440\u0430\u0432\u043d\u0438\u0442\u044c JNI/Java...");
        javax.swing.JMenuItem testsTool = new javax.swing.JMenuItem("\u041e\u0442\u043a\u0440\u044b\u0442\u044c \u043e\u043a\u043d\u043e \u0442\u0435\u0441\u0442\u043e\u0432...");
        bench.addActionListener(e -> runBenchmark());
        testsTool.addActionListener(e -> openTestsWindow());
        tools.add(bench);
        tools.add(testsTool);

        bar.add(windows);
        bar.add(data);
        bar.add(tools);
        return bar;
    }

    private void openTestsWindow() {
        if (testsFrame != null && testsFrame.isDisplayable()) {
            testsFrame.setExtendedState(JFrame.NORMAL);
            testsFrame.toFront();
            testsFrame.requestFocus();
            return;
        }
        testsFrame = new TestsWindow();
        testsFrame.setIconImages(getIconImages());
        testsFrame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                testsFrame = null;
            }
        });
        testsFrame.setVisible(true);
    }
    private void openGraphsWindow() {
        if (graphsFrame != null && graphsFrame.isDisplayable()) {
            graphsFrame.setExtendedState(JFrame.NORMAL);
            graphsFrame.toFront();
            graphsFrame.requestFocus();
            return;
        }
        GraphPanel panel = new GraphPanel(trendCollector);
        panel.setSeriesVisible(showAltitudeCheck.isSelected(), showVelocityCheck.isSelected(), showMassCheck.isSelected());
        panel.setPeriodSeconds(((Number) periodSpinner.getValue()).doubleValue());
        panel.setDisplayLastN(((Number) displayPointsSpinner.getValue()).intValue());
        extraGraphPanels.add(panel);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.setBackground(PANEL);
        JCheckBox alt = new JCheckBox("Высота", showAltitudeCheck.isSelected());
        JCheckBox vel = new JCheckBox("Скорость", showVelocityCheck.isSelected());
        JCheckBox mass = new JCheckBox("Масса", showMassCheck.isSelected());
        for (JCheckBox cb : new JCheckBox[]{alt, vel, mass}) { cb.setOpaque(false); cb.setForeground(TEXT); cb.setFont(cb.getFont().deriveFont(Font.PLAIN, 12f)); }
        JSpinner period = new JSpinner(new SpinnerNumberModel(((Number) periodSpinner.getValue()).doubleValue(), 0, 100000, 10));
        JSpinner n = new JSpinner(new SpinnerNumberModel(((Number) displayPointsSpinner.getValue()).intValue(), 20, 2000, 10));
        period.setPreferredSize(new Dimension(80, 28));
        n.setPreferredSize(new Dimension(80, 28));
        JLabel pLbl = new JLabel("Период, с (0=всё)"); pLbl.setForeground(MUTED);
        JLabel nLbl = new JLabel("Точек N"); nLbl.setForeground(MUTED);
        controls.add(new JLabel("Показать:"));
        controls.add(alt); controls.add(vel); controls.add(mass); controls.add(pLbl); controls.add(period); controls.add(nLbl); controls.add(n);
        java.awt.event.ActionListener sync = e -> {
            panel.setSeriesVisible(alt.isSelected(), vel.isSelected(), mass.isSelected());
            panel.setPeriodSeconds(((Number) period.getValue()).doubleValue());
            panel.setDisplayLastN(((Number) n.getValue()).intValue());
            panel.repaint();
        };
        alt.addActionListener(sync); vel.addActionListener(sync); mass.addActionListener(sync);
        period.addChangeListener(e -> sync.actionPerformed(null));
        n.addChangeListener(e -> sync.actionPerformed(null));

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        stylePanel(panel);
        root.add(controls, BorderLayout.NORTH);
        root.add(panel, BorderLayout.CENTER);

        JFrame frame = new JFrame("Графики (общий контроллер)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.getContentPane().setBackground(BG);
        frame.setContentPane(root);
        frame.setSize(920, 460);
        frame.setLocationByPlatform(true);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                extraGraphPanels.remove(panel);
                if (graphsFrame == frame) {
                    graphsFrame = null;
                }
            }
        });
        graphsFrame = frame;
        frame.setVisible(true);
    }

    private void openTelemetryWindow() {
        if (telemetryFrame != null && telemetryFrame.isDisplayable()) {
            telemetryFrame.setExtendedState(JFrame.NORMAL);
            telemetryFrame.toFront();
            telemetryFrame.requestFocus();
            return;
        }
        TelemetryPanel panel = new TelemetryPanel();
        RocketState latest = controller.getLatestState();
        if (latest != null) {
            panel.update(latest);
        }
        SimulationListener listener = new SimulationListener() {
            @Override public void onStateUpdated(RocketState state) { panel.update(state); }
            @Override public void onStageSeparated(StageSeparationEvent event) { }
            @Override public void onSimulationFinished(RocketState finalState) { panel.update(finalState); }
            @Override public void onSimulationMessage(String message) { }
        };
        controller.addListener(listener);

        JButton pauseBtn = createButton("Пауза", new Color(196, 140, 40));
        JButton resumeBtn = createButton("Продолжить", new Color(52, 140, 219));
        JButton resetBtn = createButton("Сброс", new Color(120, 130, 150));
        pauseBtn.addActionListener(e -> controller.pause());
        resumeBtn.addActionListener(e -> controller.resume());
        resetBtn.addActionListener(e -> { if (applyParameters()) { settingsPanel.setInputsEnabled(true); } });
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.setBackground(PANEL);
        JLabel info = new JLabel("Общий контроллер:");
        info.setForeground(MUTED);
        controls.add(info);
        controls.add(pauseBtn);
        controls.add(resumeBtn);
        controls.add(resetBtn);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        stylePanel(panel);
        root.add(controls, BorderLayout.NORTH);
        root.add(panel, BorderLayout.CENTER);

        JFrame frame = new JFrame("Телеметрия (общий контроллер)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(root);
        frame.setSize(520, 420);
        frame.setLocationByPlatform(true);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                controller.removeListener(listener);
                if (telemetryFrame == frame) {
                    telemetryFrame = null;
                }
            }
        });
        telemetryFrame = frame;
        frame.setVisible(true);
    }

    private void openEventsWindow() {
        if (eventsFrame != null && eventsFrame.isDisplayable()) {
            eventsFrame.setExtendedState(JFrame.NORMAL);
            eventsFrame.toFront();
            eventsFrame.requestFocus();
            return;
        }
        EventsPanel panel = new EventsPanel();
        panel.addMessages(eventsPanel.getMessages());

        JCheckBox autoScroll = new JCheckBox("Автопрокрутка", true);
        autoScroll.setOpaque(false); autoScroll.setForeground(TEXT); autoScroll.setFont(autoScroll.getFont().deriveFont(Font.PLAIN, 12f));
        JButton clear = createButton("Очистить окно", new Color(120, 100, 100));
        JTextField filter = new JTextField(16);
        filter.setToolTipText("Фильтр по тексту");
        JButton applyFilter = createButton("Показать фильтр", new Color(78, 110, 170));
        JButton showAll = createButton("Показать все", new Color(90, 120, 90));
        JButton exportWindow = createButton("Сохранить окно в CSV", new Color(78, 110, 170));
        JLabel status = new JLabel("Показаны все сообщения");
        status.setForeground(MUTED);

        final java.util.List<String> sourceMessages = new ArrayList<>(eventsPanel.getMessages());
        Runnable render = () -> {
            String q = filter.getText().trim().toLowerCase();
            panel.clear();
            int shown = 0;
            for (String msg : sourceMessages) {
                if (q.isEmpty() || msg.toLowerCase().contains(q)) {
                    panel.addMessage(msg);
                    shown++;
                }
            }
            status.setText((q.isEmpty() ? "\u0417\u0430\u043f\u0438\u0441\u0435\u0439 \u0432 \u0436\u0443\u0440\u043d\u0430\u043b\u0435: " : "\u0424\u0438\u043b\u044c\u0442\u0440: " + q + ", \u043f\u043e\u043a\u0430\u0437\u0430\u043d\u043e: ") + shown);
        };
        clear.addActionListener(e -> { sourceMessages.clear(); render.run(); });
        applyFilter.addActionListener(e -> render.run());
        filter.addActionListener(e -> render.run());
        showAll.addActionListener(e -> { filter.setText(""); render.run(); });
        autoScroll.addActionListener(e -> { panel.setAutoScroll(autoScroll.isSelected()); status.setText(autoScroll.isSelected() ? "\u0410\u0432\u0442\u043e\u043f\u0440\u043e\u043a\u0440\u0443\u0442\u043a\u0430 \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0430" : "\u0410\u0432\u0442\u043e\u043f\u0440\u043e\u043a\u0440\u0443\u0442\u043a\u0430 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u0430"); });
        render.run();

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.setBackground(PANEL);
        JLabel fl = new JLabel("Фильтр:"); fl.setForeground(MUTED);
        controls.add(fl); controls.add(filter); controls.add(applyFilter); controls.add(showAll); controls.add(autoScroll); controls.add(clear); controls.add(exportWindow); controls.add(status);

        SimulationListener listener = new SimulationListener() {
            @Override public void onStateUpdated(RocketState state) { }
            @Override public void onStageSeparated(StageSeparationEvent event) {
                String msg = String.format("t=%.2f с: ОТДЕЛЕНИЕ %s (h=%.1f м, v=%.1f м/с)", event.getTime(), event.getStageName(), event.getAltitude(), event.getVelocity());
                sourceMessages.add(msg);
                String q = filter.getText().trim().toLowerCase();
                if (q.isEmpty() || msg.toLowerCase().contains(q)) { panel.addMessage(msg); }
            }
            @Override public void onSimulationFinished(RocketState finalState) {
                String msg = String.format("Симуляция завершена (t=%.2f с, h=%.2f м)", finalState.getTime(), finalState.getAltitude());
                sourceMessages.add(msg);
                String q = filter.getText().trim().toLowerCase();
                if (q.isEmpty() || msg.toLowerCase().contains(q)) { panel.addMessage(msg); }
            }
            @Override public void onSimulationMessage(String message) {
                sourceMessages.add(message);
                String q = filter.getText().trim().toLowerCase();
                if (q.isEmpty() || message.toLowerCase().contains(q)) { panel.addMessage(message); }
            }
        };
        controller.addListener(listener);

        JFrame window = new JFrame("Журнал событий (общий контроллер)");
        exportWindow.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("events_window.csv"));
            if (chooser.showSaveDialog(window) == JFileChooser.APPROVE_OPTION) {
                try {
                    java.nio.file.Files.write(chooser.getSelectedFile().toPath(), panel.getMessages(), java.nio.charset.StandardCharsets.UTF_8);
                    status.setText("Сохранено: " + chooser.getSelectedFile().getName());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(window, "Не удалось сохранить: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        window.setIconImages(getIconImages());
        window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        window.setLayout(new BorderLayout(8, 8));
        window.add(controls, BorderLayout.NORTH);
        window.add(panel, BorderLayout.CENTER);
        window.pack();
        window.setSize(980, 420);
        window.setLocationByPlatform(true);
        window.setLocationRelativeTo(this);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                controller.removeListener(listener);
                if (eventsFrame == window) {
                    eventsFrame = null;
                }
            }
        });
        eventsFrame = window;
        window.setVisible(true);
    }

    private void runBenchmark() {
        benchmarkButton.setEnabled(false);
        statusLabel.setText("Выполняется сравнение производительности...");
        new Thread(() -> {
            String result = PerformanceBenchmark.compareAcceleration();
            SwingUtilities.invokeLater(() -> {
                benchmarkButton.setEnabled(true);
                eventsPanel.addMessage(result);

                statusLabel.setText("Сравнение производительности выполнено");
                JOptionPane.showMessageDialog(this, result, "JNI / Java", JOptionPane.INFORMATION_MESSAGE);
            });
        }, "benchmark-thread").start();
    }

    @Override
    public void onStateUpdated(RocketState state) {
        telemetryPanel.update(state);
        dataExporter.addState(state);
        synchronized (recordedStates) {
            recordedStates.add(state);
        }
        long now = System.currentTimeMillis();
        int interval = ((Number) sampleIntervalSpinner.getValue()).intValue();
        if (now - lastSampleAtMs >= interval || state.isFinished() || state.getTime() == 0) {
            lastSampleAtMs = now;
            graphPanel.addValue(state.getTime(), state.getAltitude(), state.getVelocity(), state.getTotalMass());
            for (GraphPanel panel : extraGraphPanels) {
                panel.repaint();
            }
        }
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
        String msg = String.format("Симуляция завершена (t=%.2f с, h=%.2f м)", finalState.getTime(), finalState.getAltitude());
        eventsPanel.addMessage(msg);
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
