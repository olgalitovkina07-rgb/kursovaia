package rocket.gui;

import rocket.controller.SimulationController;
import rocket.controller.SimulationListener;
import rocket.events.StageSeparationEvent;
import rocket.model.Rocket;
import rocket.model.RocketStage;
import rocket.model.RocketState;
import rocket.model.SimulationParameters;
import rocket.physics.PerformanceBenchmark;
import rocket.physics.PhysicsModel;
import rocket.physics.RocketNative;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class TestsWindow extends JFrame {
    private static final Color BG = new Color(18, 24, 38);
    private static final Color PANEL_2 = new Color(34, 45, 67);
    private static final Color TEXT = new Color(235, 240, 248);
    private static final Color MUTED = new Color(170, 184, 204);
    private static final Color GREEN = new Color(90, 190, 120);
    private static final Color RED = new Color(230, 100, 100);

    private final DefaultTableModel model;
    private final JLabel summaryLabel = new JLabel("Тесты не запускались");
    private final JLabel nativeLabel = new JLabel();
    private final JTextArea detailsArea = new JTextArea();

    public TestsWindow() {
        setTitle("Тестирование и JNI");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(980, 620);
        setLocationByPlatform(true);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(10, 10));

        model = new DefaultTableModel(new Object[]{"Тест", "Ожидалось", "Фактически", "Статус"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setBackground(PANEL_2);
        table.setForeground(TEXT);
        table.setGridColor(new Color(65, 82, 110));
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        table.setFont(table.getFont().deriveFont(Font.PLAIN, 12f));
        table.getTableHeader().setBackground(new Color(45, 58, 84));
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 12f));
        table.setSelectionBackground(new Color(60, 90, 140));
        table.setSelectionForeground(TEXT);
        table.getColumnModel().getColumn(0).setPreferredWidth(280);
        table.getColumnModel().getColumn(1).setPreferredWidth(250);
        table.getColumnModel().getColumn(2).setPreferredWidth(250);
        table.getColumnModel().getColumn(3).setPreferredWidth(90);
        DefaultTableCellRenderer statusRenderer = new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                java.awt.Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                String s = String.valueOf(value);
                if (!isSelected) {
                    c.setForeground("OK".equals(s) ? GREEN : ("FAIL".equals(s) ? RED : TEXT));
                    c.setBackground(PANEL_2);
                }
                setHorizontalAlignment(SwingConstants.CENTER);
                return c;
            }
        };
        table.getColumnModel().getColumn(3).setCellRenderer(statusRenderer);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(PANEL_2);
        tableScroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 72, 102)),
                new EmptyBorder(0, 0, 0, 0)));

        JButton runTestsButton = makeButton("Запустить тесты модели", new Color(70, 150, 95));
        JButton benchmarkButton = makeButton("Сравнить Java / JNI", new Color(70, 120, 170));
        JButton clearButton = makeButton("Очистить", new Color(120, 130, 150));

        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(10, 10, 0, 10));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(runTestsButton);
        buttons.add(benchmarkButton);
        buttons.add(clearButton);

        JPanel info = new JPanel(new BorderLayout(6, 6));
        info.setOpaque(false);
        summaryLabel.setForeground(TEXT);
        summaryLabel.setFont(summaryLabel.getFont().deriveFont(Font.BOLD, 13f));
        nativeLabel.setForeground(MUTED);
        updateNativeStatus();
        info.add(summaryLabel, BorderLayout.NORTH);
        info.add(nativeLabel, BorderLayout.SOUTH);

        top.add(buttons, BorderLayout.NORTH);
        top.add(info, BorderLayout.SOUTH);

        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setBackground(PANEL_2);
        detailsArea.setForeground(TEXT);
        detailsArea.setCaretColor(TEXT);
        detailsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        detailsArea.setBorder(new EmptyBorder(8, 8, 8, 8));
        JScrollPane detailsScroll = new JScrollPane(detailsArea);
        detailsScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 90, 125)),
                "Подробности",
                0, 0, detailsScroll.getFont().deriveFont(Font.BOLD, 12f), TEXT));
        detailsScroll.getViewport().setBackground(PANEL_2);
        detailsScroll.setPreferredSize(new Dimension(100, 180));

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(0, 10, 10, 10));
        center.add(tableScroll, BorderLayout.CENTER);
        center.add(detailsScroll, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);

        runTestsButton.addActionListener(e -> runTests());
        benchmarkButton.addActionListener(e -> runBenchmark());
        clearButton.addActionListener(e -> {
            model.setRowCount(0);
            detailsArea.setText("");
            summaryLabel.setText("Тесты не запускались");
            summaryLabel.setForeground(TEXT);
            updateNativeStatus();
        });
    }

    private void updateNativeStatus() {
        String status = RocketNative.isLoaded()
                ? "JNI: библиотека rocketnative загружена"
                : "JNI: нативная библиотека не загружена, используется Java-fallback";
        String err = RocketNative.getLoadError();
        if (!RocketNative.isLoaded() && err != null && !err.isBlank()) {
            status += " (" + err + ")";
        }
        nativeLabel.setText(status);
    }

    private void runTests() {
        model.setRowCount(0);
        detailsArea.setText("");
        summaryLabel.setText("Выполняются тесты...");
        summaryLabel.setForeground(TEXT);
        new Thread(() -> {
            List<TestResult> results = new ArrayList<>();
            results.add(testInitialMass());
            results.add(testFuelConsumption());
            results.add(testFuelNotNegative());
            results.add(testAltitudeVelocityChange());
            results.add(testFuelDepletionAndSeparation());
            results.add(testDetachedMassExcluded());
            results.add(testSequentialStages());
            results.add(testSingleSeparationEvent());
            results.add(testPauseResumeReset());
            results.add(testInvalidParameters());

            int passed = 0;
            StringBuilder details = new StringBuilder();
            for (TestResult r : results) {
                if (r.ok) passed++;
                details.append(r.ok ? "[OK] " : "[FAIL] ").append(r.name).append("\n");
                if (r.message != null && !r.message.isBlank()) {
                    details.append("  ").append(r.message).append("\n");
                }
            }
            final int passedFinal = passed;
            final String detailsText = details.toString();
            SwingUtilities.invokeLater(() -> {
                model.setRowCount(0);
                for (TestResult r : results) {
                    model.addRow(new Object[]{r.name, r.expected, r.actual, r.ok ? "OK" : "FAIL"});
                }
                summaryLabel.setText("Результат: " + passedFinal + " / " + results.size() + " тестов пройдено");
                summaryLabel.setForeground(passedFinal == results.size() ? GREEN : RED);
                detailsArea.setText(detailsText);
                detailsArea.setCaretPosition(0);
            });
        }, "model-tests-ui").start();
    }

    private void runBenchmark() {
        benchmarkButtonSetEnabled(false);
        detailsArea.append("\nЗапуск сравнения Java/JNI...\n");
        new Thread(() -> {
            String result;
            try {
                result = PerformanceBenchmark.compareAcceleration();
            } catch (Throwable t) {
                result = "Ошибка сравнения: " + t.getMessage();
            }
            String finalResult = result;
            SwingUtilities.invokeLater(() -> {
                updateNativeStatus();
                detailsArea.append(finalResult + "\n");
                detailsArea.setCaretPosition(detailsArea.getDocument().getLength());
                benchmarkButtonSetEnabled(true);
            });
        }, "jni-benchmark-ui").start();
    }

    private void benchmarkButtonSetEnabled(boolean enabled) {
        java.awt.Component top = getContentPane().getComponent(0);
        if (top instanceof JPanel topPanel) {
            for (java.awt.Component c : topPanel.getComponents()) {
                if (c instanceof JPanel panel) {
                    for (java.awt.Component b : panel.getComponents()) {
                        if (b instanceof JButton btn && btn.getText().contains("JNI")) {
                            btn.setEnabled(enabled);
                        }
                    }
                }
            }
        }
    }

    private TestResult testInitialMass() {
        try {
            Rocket rocket = demoRocket();
            double expected = 1000 + (12000 + 70000) + (5000 + 30000) + (2000 + 10000);
            double actual = rocket.getTotalMass();
            boolean ok = Math.abs(actual - expected) < 0.001;
            return new TestResult("Начальная масса", fmt(expected), fmt(actual), ok,
                    "полезная нагрузка + сухие массы + топливо всех ступеней");
        } catch (Throwable t) {
            return TestResult.fail("Начальная масса", t);
        }
    }

    private TestResult testFuelConsumption() {
        try {
            Rocket rocket = demoRocket();
            PhysicsModel model = new PhysicsModel(rocket, SimulationParameters.defaults());
            double before = rocket.getActiveStage().getCurrentFuelMass();
            model.step();
            double after = rocket.getActiveStage().getCurrentFuelMass();
            boolean ok = after < before;
            return new TestResult("Расход топлива", "топливо уменьшилось", "до=" + fmt(before) + ", после=" + fmt(after), ok, "");
        } catch (Throwable t) {
            return TestResult.fail("Расход топлива", t);
        }
    }

    private TestResult testFuelNotNegative() {
        try {
            Rocket rocket = demoRocket();
            PhysicsModel model = new PhysicsModel(rocket, SimulationParameters.defaults());
            for (int i = 0; i < 20000 && !rocket.isFinished(); i++) model.step();
            double fuel = rocket.hasActiveStage() ? rocket.getActiveStage().getCurrentFuelMass() : 0.0;
            boolean ok = fuel >= 0.0;
            return new TestResult("Топливо не отрицательное", ">= 0", fmt(fuel), ok, "");
        } catch (Throwable t) {
            return TestResult.fail("Топливо не отрицательное", t);
        }
    }

    private TestResult testAltitudeVelocityChange() {
        try {
            Rocket rocket = demoRocket();
            PhysicsModel model = new PhysicsModel(rocket, SimulationParameters.defaults());
            model.step();
            RocketState s = model.snapshot(null);
            boolean ok = s.getVelocity() > 0 && s.getAltitude() > 0;
            return new TestResult("Изменение скорости и высоты", "v>0 и h>0", "v=" + fmt(s.getVelocity()) + ", h=" + fmt(s.getAltitude()), ok, "");
        } catch (Throwable t) {
            return TestResult.fail("Изменение скорости и высоты", t);
        }
    }

    private TestResult testFuelDepletionAndSeparation() {
        try {
            RocketStage s1 = new RocketStage("Ступень 1", 1000, 100, 500000);
            RocketStage s2 = new RocketStage("Ступень 2", 1000, 5000, 400000);
            RocketStage s3 = new RocketStage("Ступень 3", 1000, 5000, 300000);
            Rocket rocket = new Rocket(List.of(s1, s2, s3), 100);
            PhysicsModel model = new PhysicsModel(rocket, new SimulationParameters(9.80665, 1.0, 300.0));
            for (int i = 0; i < 20 && !s1.isSeparated(); i++) model.step();
            boolean ok = s1.isSeparated() && rocket.getActiveStage() == s2;
            return new TestResult("Исчерпание топлива и отделение",
                    "ступень 1 отделена, активна 2",
                    "s1Separated=" + s1.isSeparated() + ", active=" + (rocket.getActiveStage() == null ? "null" : rocket.getActiveStage().getName()), ok, "");
        } catch (Throwable t) {
            return TestResult.fail("Исчерпание топлива и отделение", t);
        }
    }

    private TestResult testDetachedMassExcluded() {
        try {
            RocketStage s1 = new RocketStage("Ступень 1", 1000, 100, 500000);
            RocketStage s2 = new RocketStage("Ступень 2", 1000, 5000, 400000);
            RocketStage s3 = new RocketStage("Ступень 3", 1000, 5000, 300000);
            Rocket rocket = new Rocket(List.of(s1, s2, s3), 100);
            PhysicsModel model = new PhysicsModel(rocket, new SimulationParameters(9.80665, 1.0, 300.0));
            while (!s1.isSeparated() && !rocket.isFinished()) model.step();
            double mass = rocket.getTotalMass();
            double expectedMax = 100 + (1000 + 5000) + (1000 + 5000);
            boolean ok = s1.isSeparated() && mass <= expectedMax + 0.001;
            return new TestResult("Масса отделённой ступени исключена", "<= " + fmt(expectedMax), fmt(mass), ok,
                    "после отделения S1 масса = payload + S2 + S3");
        } catch (Throwable t) {
            return TestResult.fail("Масса отделённой ступени исключена", t);
        }
    }

    private TestResult testSequentialStages() {
        try {
            Rocket rocket = new Rocket(List.of(
                    new RocketStage("S1", 1000, 50, 500000),
                    new RocketStage("S2", 1000, 50, 400000),
                    new RocketStage("S3", 1000, 50, 300000)), 100);
            PhysicsModel model = new PhysicsModel(rocket, new SimulationParameters(9.80665, 1.0, 300.0));
            int before = rocket.getActiveStageIndex();
            while (rocket.getActiveStageIndex() == before && !rocket.isFinished()) model.step();
            boolean ok = rocket.getActiveStageIndex() == before + 1;
            return new TestResult("Последовательная работа ступеней", "переход 1 -> 2", "активная ступень: " + (rocket.getActiveStageIndex() + 1), ok, "");
        } catch (Throwable t) {
            return TestResult.fail("Последовательная работа ступеней", t);
        }
    }

    private TestResult testSingleSeparationEvent() {
        SimulationController controller = new SimulationController();
        try {
            Rocket rocket = new Rocket(List.of(
                    new RocketStage("S1", 1000, 50, 500000),
                    new RocketStage("S2", 1000, 50, 400000),
                    new RocketStage("S3", 1000, 50, 300000)), 100);
            SimulationParameters params = new SimulationParameters(9.80665, 0.05, 300.0);
            AtomicInteger count = new AtomicInteger();
            controller.addListener(new SimulationListener() {
                @Override public void onStateUpdated(RocketState state) { }
                @Override public void onStageSeparated(StageSeparationEvent event) { count.incrementAndGet(); }
                @Override public void onSimulationFinished(RocketState finalState) { }
                @Override public void onSimulationMessage(String message) { }
            });
            controller.reset(rocket, params);
            controller.setTimeScale(500.0);
            controller.start();
            long deadline = System.currentTimeMillis() + 8000;
            while (controller.isRunning() && System.currentTimeMillis() < deadline) {
                Thread.sleep(20);
            }
            long settle = System.currentTimeMillis() + 500;
            while (count.get() < 3 && System.currentTimeMillis() < settle) {
                Thread.sleep(20);
            }
            controller.shutdown();
            boolean ok = count.get() == 3;
            return new TestResult("Однократное событие отделения", "3 события", String.valueOf(count.get()), ok, "");
        } catch (Throwable t) {
            return TestResult.fail("Однократное событие отделения", t);
        } finally {
            controller.shutdown();
        }
    }

    private TestResult testPauseResumeReset() {
        SimulationController controller = new SimulationController();
        try {
            controller.reset(demoRocket(), SimulationParameters.defaults());
            controller.setTimeScale(200.0);
            controller.start();
            long waitStart = System.currentTimeMillis() + 2000;
            while ((controller.getLatestState() == null || controller.getLatestState().getTime() <= 0.0)
                    && System.currentTimeMillis() < waitStart) {
                Thread.sleep(20);
            }
            controller.pause();
            Thread.sleep(150);
            RocketState paused = controller.getLatestState();
            Thread.sleep(250);
            RocketState paused2 = controller.getLatestState();
            boolean pauseOk = paused != null && paused2 != null && Math.abs(paused.getTime() - paused2.getTime()) < 0.0001;
            controller.resume();
            long resumeDeadline = System.currentTimeMillis() + 2000;
            RocketState resumed = controller.getLatestState();
            while ((resumed == null || paused2 == null || resumed.getTime() <= paused2.getTime() + 0.0001)
                    && System.currentTimeMillis() < resumeDeadline) {
                Thread.sleep(20);
                resumed = controller.getLatestState();
            }
            boolean resumeOk = paused2 != null && resumed != null && resumed.getTime() > paused2.getTime() + 0.0001;
            controller.reset(demoRocket(), SimulationParameters.defaults());
            RocketState reset = controller.getLatestState();
            boolean resetOk = reset != null && reset.getTime() == 0.0 && reset.getAltitude() == 0.0 && reset.getVelocity() == 0.0;
            controller.shutdown();
            boolean ok = pauseOk && resumeOk && resetOk;
            return new TestResult("Пауза / продолжение / сброс",
                    "pause стоп, resume идёт, reset в 0",
                    "pause=" + pauseOk + ", resume=" + resumeOk + ", reset=" + resetOk, ok, "");
        } catch (Throwable t) {
            return TestResult.fail("Пауза / продолжение / сброс", t);
        } finally {
            controller.shutdown();
        }
    }

    private TestResult testInvalidParameters() {
        try {
            boolean threw = false;
            try {
                new RocketStage("bad", 0, 1, 1);
            } catch (IllegalArgumentException e) {
                threw = true;
            }
            return new TestResult("Некорректные параметры", "IllegalArgumentException", threw ? "IllegalArgumentException" : "нет исключения", threw, "");
        } catch (Throwable t) {
            return TestResult.fail("Некорректные параметры", t);
        }
    }

    private Rocket demoRocket() {
        return new Rocket(List.of(
                new RocketStage("Ступень 1", 12000, 70000, 1500000),
                new RocketStage("Ступень 2", 5000, 30000, 500000),
                new RocketStage("Ступень 3", 2000, 10000, 150000)
        ), 1000);
    }

    private static String fmt(double v) {
        return String.format(java.util.Locale.US, "%.3f", v);
    }

    private JButton makeButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(bg.darker()),
                new EmptyBorder(7, 12, 7, 12)));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 12f));
        return b;
    }

    private static final class TestResult {
        final String name;
        final String expected;
        final String actual;
        final boolean ok;
        final String message;

        TestResult(String name, String expected, String actual, boolean ok, String message) {
            this.name = name;
            this.expected = expected;
            this.actual = actual;
            this.ok = ok;
            this.message = message;
        }

        static TestResult fail(String name, Throwable t) {
            return new TestResult(name, "без исключения", t.getClass().getSimpleName(), false,
                    String.valueOf(t.getMessage()));
        }
    }
}
