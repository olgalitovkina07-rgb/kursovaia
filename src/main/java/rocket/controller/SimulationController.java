package rocket.controller;

import rocket.events.StageSeparationEvent;
import rocket.model.Rocket;
import rocket.model.RocketState;
import rocket.model.SimulationParameters;
import rocket.physics.PhysicsModel;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class SimulationController {
    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicReference<RocketState> latestState = new AtomicReference<>();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean paused = new AtomicBoolean(false);

    private PhysicsModel physicsModel;
    private SimulationParameters parameters;
    private Thread worker;
    private volatile boolean stopRequested;
    private volatile double timeScale = 1.0;

    public SimulationController() {
    }

    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SimulationListener listener) {
        listeners.remove(listener);
    }

    public synchronized void initialize(Rocket rocket, SimulationParameters parameters) {
        stopRequested = true;
        running.set(false);
        paused.set(false);
        this.parameters = parameters;
        this.physicsModel = new PhysicsModel(rocket, parameters);
        RocketState initial = physicsModel.snapshot("Готово к запуску");
        latestState.set(initial);
        notifyMessage("Модель инициализирована");
        notifyState(initial);
    }

    public synchronized void start() {
        if (physicsModel == null) {
            notifyMessage("Сначала примените параметры");
            return;
        }
        if (running.get()) {
            return;
        }
        stopRequested = false;
        running.set(true);
        paused.set(false);
        worker = new Thread(this::runLoop, "simulation-thread");
        worker.setDaemon(true);
        worker.start();
        notifyMessage("Старт");
    }

    public void pause() {
        if (running.get()) {
            paused.set(true);
            notifyMessage("Пауза");
        }
    }

    public void resume() {
        if (running.get() && paused.get()) {
            paused.set(false);
            notifyMessage("Продолжение");
        }
    }

    public void setTimeScale(double timeScale) {
        this.timeScale = Math.max(0.1, Math.min(500.0, timeScale));
    }

    public double getTimeScale() {
        return timeScale;
    }

    public synchronized void reset(Rocket rocket, SimulationParameters parameters) {
        stopRequested = true;
        running.set(false);
        paused.set(false);
        Thread old = worker;
        worker = null;
        if (old != null && old != Thread.currentThread()) {
            old.interrupt();
        }
        this.parameters = parameters;
        this.physicsModel = new PhysicsModel(rocket, parameters);
        RocketState state = physicsModel.snapshot("Сброс");
        latestState.set(state);
        notifyMessage("Сброс выполнен");
        notifyState(state);
    }

    private void runLoop() {
        try {
            while (!stopRequested && !Thread.currentThread().isInterrupted()) {
                if (paused.get()) {
                    Thread.sleep(20);
                    continue;
                }

                double scale = Math.max(0.1, timeScale);
                double dt = parameters.getTimeStep();
                int stepsPerTick;
                long sleepMs;
                double stepRealMs = dt * 1000.0 / scale;
                if (stepRealMs >= 10.0) {
                    stepsPerTick = 1;
                    sleepMs = Math.max(1L, Math.round(stepRealMs));
                } else {
                    sleepMs = 20L;
                    stepsPerTick = Math.max(1, (int) Math.round((sleepMs / 1000.0 * scale) / dt));
                    stepsPerTick = Math.min(stepsPerTick, 5000);
                }

                RocketState state = null;
                List<StageSeparationEvent> eventsToNotify = new java.util.ArrayList<>();
                boolean finishedNow = false;
                synchronized (this) {
                    if (physicsModel == null || physicsModel.getRocket().isFinished()) {
                        running.set(false);
                        break;
                    }
                    for (int i = 0; i < stepsPerTick && !stopRequested && !physicsModel.getRocket().isFinished(); i++) {
                        List<StageSeparationEvent> events = physicsModel.step();
                        String msg = events.isEmpty() ? "" : "Отделение ступени";
                        state = physicsModel.snapshot(msg);
                        latestState.set(state);
                        if (!events.isEmpty()) {
                            eventsToNotify.addAll(events);
                        }
                        if (state.isFinished()) {
                            finishedNow = true;
                            break;
                        }
                    }
                }

                for (StageSeparationEvent event : eventsToNotify) {
                    notifySeparation(event);
                }
                if (state != null) {
                    notifyState(state);
                }
                if (finishedNow) {
                    running.set(false);
                    notifyFinished(state);
                    break;
                }
                Thread.sleep(sleepMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            running.set(false);
        }
    }

    public RocketState getLatestState() {
        return latestState.get();
    }

    public boolean isRunning() {
        return running.get();
    }

    public boolean isPaused() {
        return paused.get();
    }

    private void notifyState(RocketState state) {
        for (SimulationListener listener : listeners) {
            SwingUtilities.invokeLater(() -> listener.onStateUpdated(state));
        }
    }

    private void notifySeparation(StageSeparationEvent event) {
        for (SimulationListener listener : listeners) {
            SwingUtilities.invokeLater(() -> listener.onStageSeparated(event));
        }
    }

    private void notifyFinished(RocketState state) {
        for (SimulationListener listener : listeners) {
            SwingUtilities.invokeLater(() -> listener.onSimulationFinished(state));
        }
    }

    private void notifyMessage(String message) {
        for (SimulationListener listener : listeners) {
            SwingUtilities.invokeLater(() -> listener.onSimulationMessage(message));
        }
    }
}
