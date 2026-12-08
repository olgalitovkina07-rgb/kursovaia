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
    private final javax.swing.JCheckBox showAltitudeCheck = new javax.swing.JCheckBox("Высота", true);
    private final javax.swing.JCheckBox showVelocityCheck = new javax.swing.JCheckBox("Скорость", true);
    private final javax.swing.JCheckBox showMassCheck = new javax.swing.JCheckBox("Масса", true);
    private final JSpinner periodSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 10));
    private final List<GraphPanel> extraGraphPanels = new ArrayList<>();
    private int graphWindowSeq = 0;
    private int telemetryWindowSeq = 0;
    private int eventsWindowSeq = 0;

    private final JButton startButton = createButton("Старт", new Color(46, 160, 98));
    private final JButton pauseButton = createButton("Пауза", new Color(196, 140, 40));
    private final JButton resumeButton = createButton("Продолжить", new Color(52, 140, 219));
    private final JButton resetButton = createButton("Сброс", new Color(120, 130, 150));
    private final JButton saveCsvButton = createButton("Сохранить CSV", new Color(78, 110, 170));
    private final JButton loadCsvButton = createButton("Загрузить CSV", new Color(70, 125, 155));
    private final JButton saveDbButton = createButton("Сохранить в БД", new Color(108, 92, 190));
    private final JButton loadDbButton = createButton("Загрузить из БД", new Color(130, 95, 170));
    private final JButton saveTrendButton = createButton("Сохранить тренды (bin)", new Color(90, 140, 120));
    private final JButton loadTrendButton = createButton("Загрузить тренды (bin)", new Color(120, 140, 90));
    private final JButton graphsWindowButton = createButton("Окно графиков", new Color(70, 120, 160));
    private final JButton telemetryWindowButton = createButton("Окно телеметрии", new Color(70, 120, 160));
    private final JButton eventsWindowButton = createButton("Окно журнала", new Color(70, 120, 160));
    private final JButton benchmarkButton = createButton("Сравнить JNI/Java", new Color(120, 110, 80));
    private final JSpinner speedSpinner = new JSpinner(new SpinnerNumberModel(10.0, 0.5, 200.0, 0.5));
    private final JSpinner sampleIntervalSpinner = new JSpinner(new SpinnerNumberModel(100, 20, 5000, 20));
    private final JSpinner displayPointsSpinner = new JSpinner(new SpinnerNumberModel(300, 20, 2000, 10));
    private final JLabel statusLabel = new JLabel("Готово к запуску");
    private final JLabel phaseLabel = new JLabel("Фаза: ожидание");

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

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row2.setOpaque(false);
        row2.add(saveCsvButton);
        row2.add(loadCsvButton);
        row2.add(saveDbButton);
        row2.add(loadDbButton);
        row2.add(saveTrendButton);
        row2.add(loadTrendButton);
        row2.add(graphsWindowButton);
        row2.add(telemetryWindowButton);
        row2.add(eventsWindowButton);

        controls.add(row1);
        controls.add(row2);

        header.add(titleBlock, BorderLayout.NORTH);
        header.add(controls, BorderLayout.CENTER);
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

        JPanel graphControls = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
        graphControls.setBackground(PANEL);
        styleCheck(showAltitudeCheck);
        styleCheck(showVelocityCheck);
        styleCheck(showMassCheck);
        JLabel pLabel = new JLabel("Период, с (0=всё)");
        pLabel.setForeground(MUTED);
        periodSpinner.setPreferredSize(new Dimension(80, 28));
        JLabel nLabel = new JLabel("Показать точек N");
        nLabel.setForeground(MUTED);
        displayPointsSpinner.setPreferredSize(new Dimension(80, 28));
        JLabel trendLabel = new JLabel("Параметры тренда:");
        trendLabel.setForeground(TEXT);

        JPanel graphRow1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        graphRow1.setOpaque(false);
        graphRow1.add(trendLabel);
        graphRow1.add(showAltitudeCheck);
        graphRow1.add(showVelocityCheck);
        graphRow1.add(showMassCheck);

        JPanel graphRow2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        graphRow2.setOpaque(false);
        graphRow2.add(pLabel);
        graphRow2.add(periodSpinner);
        graphRow2.add(nLabel);
        graphRow2.add(displayPointsSpinner);

        graphControls.add(graphRow1);
        graphControls.add(graphRow2);

        JPanel right = new JPanel(new BorderLayout(10, 10));
        right.setOpaque(false);
        right.add(graphControls, BorderLayout.NORTH);
        right.add(graphPanel, BorderLayout.CENTER);
        right.add(eventsPanel, BorderLayout.SOUTH);
        graphPanel.setPreferredSize(new Dimension(600, 320));
        eventsPanel.setPreferredSize(new Dimension(600, 220));

        left.setMinimumSize(new Dimension(340, 0));
        visual.setMinimumSize(new Dimension(320, 0));
        right.setMinimumSize(new Dimension(420, 0));

        JSplitPane topSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, visual);
        topSplit.setResizeWeight(0.45);
        topSplit.setBorder(null);
        topSplit.setDividerSize(8);
        topSplit.setContinuousLayout(true);
        topSplit.setOpaque(false);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, topSplit, right);
        mainSplit.setResizeWeight(0.60);
        mainSplit.setBorder(null);
        mainSplit.setDividerSize(8);
        mainSplit.setContinuousLayout(true);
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
        java.awt.event.ActionListener graphOptions = e -> updateGraphOptions();
        showAltitudeCheck.addActionListener(graphOptions);
        showVelocityCheck.addActionListener(graphOptions);
        showMassCheck.addActionListener(graphOptions);
        periodSpinner.addChangeListener(e -> updateGraphOptions());
        displayPointsSpinner.addChangeListener(e -> updateGraphOptions());
        graphsWindowButton.addActionListener(e -> openGraphsWindow());
        telemetryWindowButton.addActionListener(e -> openTelemetryWindow());
        eventsWindowButton.addActionListener(e -> openEventsWindow());
        benchmarkButton.addActionListener(e -> runBenchmark());
        updateGraphOptions();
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
        loadCsvButton.addActionListener(e -> loadCsv());
        saveDbButton.addActionListener(e -> saveDb());
        loadDbButton.addActionListener(e -> loadDb());
        saveTrendButton.addActionListener(e -> saveTrends());
        loadTrendButton.addActionListener(e -> loadTrends());
    }

    private void applyParameters() {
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
            statusLabel.setText("Параметры применены. Готово к запуску.");
            phaseLabel.setText("Фаза: ожидание");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка параметров", JOptionPane.ERROR_MESSAGE);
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

    private void loadDb() {
        try {
            List<Long> runs = databaseExporter.listRuns();
            if (runs.isEmpty()) {
                JOptionPane.showMessageDialog(this, "В БД нет сохраненных прогонов.", "БД", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String input = JOptionPane.showInputDialog(this,
                    "Доступные ID прогонов: " + runs + "\nВведите ID прогона для загрузки:",
                    String.valueOf(runs.get(runs.size() - 1)));
            if (input == null || input.isBlank()) {
                return;
            }
            long runId = Long.parseLong(input.trim());
            List<RocketState> states = databaseExporter.loadRun(runId);
            if (states.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Прогон " + runId + " не содержит точек.", "БД", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            loadStatesAsTrend(states, "БД, прогон " + runId);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Некорректный ID прогона.", "Ошибка БД", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Не удалось загрузить из БД: " + ex.getMessage(), "Ошибка БД", JOptionPane.ERROR_MESSAGE);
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
                eventsPanel.addMessage("Тренды сохранены: " + path.getFileName());
                statusLabel.setText("Тренды сохранены: " + path.getFileName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Не удалось сохранить тренды: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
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
                eventsPanel.addMessage("Тренды загружены: " + path.getFileName());
                statusLabel.setText("Тренды загружены: " + path.getFileName());
                graphPanel.repaint();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Не удалось загрузить тренды: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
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
                    JOptionPane.showMessageDialog(this, "В CSV нет данных.", "CSV", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                loadStatesAsTrend(states, "CSV " + path.getFileName());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Не удалось загрузить CSV: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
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
        eventsPanel.addMessage("Загружены данные: " + source + " (" + states.size() + " точек)");
        statusLabel.setText("Загружены данные: " + source);
        phaseLabel.setText("Фаза: загруженные данные");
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

    private void styleCheck(javax.swing.JCheckBox check) {
        check.setOpaque(false);
        check.setForeground(TEXT);
        check.setFont(check.getFont().deriveFont(Font.PLAIN, 12f));
    }

    private void openGraphsWindow() {
        graphWindowSeq++;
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
        styleCheck(alt); styleCheck(vel); styleCheck(mass);
        JSpinner period = new JSpinner(new SpinnerNumberModel(((Number) periodSpinner.getValue()).doubleValue(), 0, 100000, 10));
        JSpinner n = new JSpinner(new SpinnerNumberModel(((Number) displayPointsSpinner.getValue()).intValue(), 20, 2000, 10));
        period.setPreferredSize(new Dimension(80, 28));
        n.setPreferredSize(new Dimension(80, 28));
        JButton refresh = createButton("Обновить", new Color(70, 120, 160));
        JButton applyMain = createButton("Взять из главного", new Color(90, 120, 90));
        JLabel pLbl = new JLabel("Период, с (0=всё)"); pLbl.setForeground(MUTED);
        JLabel nLbl = new JLabel("Точек N"); nLbl.setForeground(MUTED);
        controls.add(alt); controls.add(vel); controls.add(mass); controls.add(pLbl); controls.add(period); controls.add(nLbl); controls.add(n); controls.add(refresh); controls.add(applyMain);
        java.awt.event.ActionListener sync = e -> {
            panel.setSeriesVisible(alt.isSelected(), vel.isSelected(), mass.isSelected());
            panel.setPeriodSeconds(((Number) period.getValue()).doubleValue());
            panel.setDisplayLastN(((Number) n.getValue()).intValue());
            panel.repaint();
        };
        alt.addActionListener(sync); vel.addActionListener(sync); mass.addActionListener(sync);
        period.addChangeListener(e -> sync.actionPerformed(null));
        n.addChangeListener(e -> sync.actionPerformed(null));
        refresh.addActionListener(sync);
        applyMain.addActionListener(e -> {
            alt.setSelected(showAltitudeCheck.isSelected());
            vel.setSelected(showVelocityCheck.isSelected());
            mass.setSelected(showMassCheck.isSelected());
            period.setValue(((Number) periodSpinner.getValue()).doubleValue());
            n.setValue(((Number) displayPointsSpinner.getValue()).intValue());
            sync.actionPerformed(null);
        });

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        stylePanel(panel);
        root.add(controls, BorderLayout.NORTH);
        root.add(panel, BorderLayout.CENTER);

        JFrame frame = new JFrame("Графики #" + graphWindowSeq + " (общий контроллер)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.getContentPane().setBackground(BG);
        frame.setContentPane(root);
        frame.setSize(920, 460);
        frame.setLocationByPlatform(true);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                extraGraphPanels.remove(panel);
            }
        });
        frame.setVisible(true);
    }

    private void openTelemetryWindow() {
        telemetryWindowSeq++;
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
        resetBtn.addActionListener(e -> { applyParameters(); settingsPanel.setInputsEnabled(true); });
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

        JFrame frame = new JFrame("Телеметрия #" + telemetryWindowSeq + " (общий контроллер)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(root);
        frame.setSize(520, 420);
        frame.setLocationByPlatform(true);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                controller.removeListener(listener);
            }
        });
        frame.setVisible(true);
    }

    private void openEventsWindow() {
        eventsWindowSeq++;
        EventsPanel panel = new EventsPanel();
        panel.addMessages(eventsPanel.getMessages());

        JCheckBox autoScroll = new JCheckBox("Автопрокрутка", true);
        styleCheck(autoScroll);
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
            status.setText((q.isEmpty() ? "Показаны все сообщения: " : "Фильтр: " + q + ", сообщений: ") + shown);
        };
        clear.addActionListener(e -> { sourceMessages.clear(); render.run(); });
        applyFilter.addActionListener(e -> render.run());
        filter.addActionListener(e -> render.run());
        showAll.addActionListener(e -> { filter.setText(""); render.run(); });
        autoScroll.addActionListener(e -> { panel.setAutoScroll(autoScroll.isSelected()); status.setText(autoScroll.isSelected() ? "Автопрокрутка включена" : "Автопрокрутка выключена"); });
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

        JFrame window = new JFrame("Журнал событий #" + eventsWindowSeq + " (общий контроллер)");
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
            }
        });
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

    private JFrame createAuxWindow(String title, JPanel panel, int w, int h) {
        JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.getContentPane().setBackground(BG);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        stylePanel(panel);
        root.add(panel, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.setSize(w, h);
        frame.setLocationRelativeTo(this);
        return frame;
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
