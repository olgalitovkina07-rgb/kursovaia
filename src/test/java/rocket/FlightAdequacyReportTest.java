package rocket;

import org.junit.jupiter.api.Test;
import rocket.controller.SimulationController;
import rocket.controller.SimulationListener;
import rocket.data.DataExporter;
import rocket.data.TrendCollector;
import rocket.events.StageSeparationEvent;
import rocket.model.Rocket;
import rocket.model.RocketStage;
import rocket.model.RocketState;
import rocket.model.SimulationParameters;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class FlightAdequacyReportTest {

    @Test
    void realTimeScenarioCollectsParametersAndBuildsAdequacyReport() throws Exception {
        Rocket rocket = new Rocket(List.of(
                new RocketStage("S1", 100, 40, 30000),
                new RocketStage("S2", 80, 30, 20000),
                new RocketStage("S3", 60, 20, 12000)), 100);
        SimulationParameters params = new SimulationParameters(9.80665, 0.05, 600, 3000);

        SimulationController controller = new SimulationController();
        controller.setTimeScale(200);
        TrendCollector collector = new TrendCollector();
        List<RocketState> states = new ArrayList<>();
        List<Integer> separated = new ArrayList<>();
        AtomicInteger finished = new AtomicInteger();

        controller.addListener(new SimulationListener() {
            @Override public void onStateUpdated(RocketState state) {
                synchronized (states) { states.add(state); }
                collector.addSample(state.getTime(), state.getAltitude(), state.getVelocity(), state.getTotalMass());
            }
            @Override public void onStageSeparated(StageSeparationEvent event) { synchronized (separated) { separated.add(event.getStageIndex()); } }
            @Override public void onSimulationFinished(RocketState finalState) { finished.incrementAndGet(); }
            @Override public void onSimulationMessage(String message) { }
        });

        controller.reset(rocket, params);
        controller.start(); // управляющее событие: старт
        Thread.sleep(150);
        controller.pause(); // управляющее событие: пауза
        double paused = controller.getLatestState().getTime();
        Thread.sleep(150);
        assertEquals(paused, controller.getLatestState().getTime(), 1e-6);
        controller.resume(); // управляющее событие: продолжение

        long deadline = System.currentTimeMillis() + 8000;
        while (finished.get() == 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        controller.shutdown();

        assertEquals(1, finished.get());
        assertEquals(List.of(1, 2, 3), separated);
        RocketState last;
        synchronized (states) { assertFalse(states.isEmpty()); last = states.get(states.size() - 1); }
        assertTrue(last.isFinished());
        assertTrue(last.getAltitude() > 100);
        assertTrue(last.getVelocity() > 0);
        assertTrue(last.getTotalMass() < states.get(0).getTotalMass());
        assertEquals(0, last.getStagesLeft());

        Path dir = Path.of("build", "reports");
        Files.createDirectories(dir);
        Path csv = dir.resolve("flight-adequacy.csv");
        DataExporter exporter = new DataExporter();
        synchronized (states) {
            for (RocketState s : states) exporter.addState(s);
        }
        exporter.export(csv);

        String report = buildReport(states, separated, paused);
        Files.writeString(dir.resolve("flight-adequacy-report.txt"), report);
        System.out.println(report);

        assertTrue(Files.exists(csv));
        assertTrue(Files.size(csv) > 100);
        assertTrue(report.contains("ВЫВОД"));
    }

    private String buildReport(List<RocketState> states, List<Integer> separated, double pausedAt) throws IOException {
        RocketState first = states.get(0);
        RocketState last = states.get(states.size() - 1);
        double maxAlt = states.stream().mapToDouble(RocketState::getAltitude).max().orElse(0);
        double maxVel = states.stream().mapToDouble(RocketState::getVelocity).max().orElse(0);
        StringBuilder sb = new StringBuilder();
        sb.append("=== Отчёт по проверке адекватности модели (вариант 9) ===\n");
        sb.append("Управляющие события: старт, пауза, продолжение, завершение.\n");
        sb.append(String.format("Пауза зафиксирована на t=%.3f с, время при паузе не росло.%n", pausedAt));
        sb.append(String.format("Начало: t=%.2f с, h=%.2f м, v=%.2f м/с, m=%.2f кг, ступеней=%d%n",
                first.getTime(), first.getAltitude(), first.getVelocity(), first.getTotalMass(), first.getStagesLeft()));
        sb.append(String.format("Конец:  t=%.2f с, h=%.2f м, v=%.2f м/с, m=%.2f кг, ступеней=%d%n",
                last.getTime(), last.getAltitude(), last.getVelocity(), last.getTotalMass(), last.getStagesLeft()));
        sb.append(String.format("Максимум: h=%.2f м, v=%.2f м/с%n", maxAlt, maxVel));
        sb.append("Отделения ступеней (callback): ").append(separated).append("\n");
        sb.append("ВЫВОД: масса уменьшается при расходе топлива, высота и скорость растут при положительной тяге, ");
        sb.append("ступени отделяются последовательно по одному разу после исчерпания топлива, ");
        sb.append("управление старт/пауза/продолжение влияет на ход симуляции в реальном времени. ");
        sb.append("Поведение модели согласуется с заданными упрощёнными физическими допущениями.\n");
        return sb.toString();
    }
}
