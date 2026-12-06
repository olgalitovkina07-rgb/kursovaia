package rocket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rocket.data.DatabaseExporter;
import rocket.model.RocketState;
import rocket.model.SimulationParameters;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseExporterTest {

    @Test
    void saveAndLoadRunRoundTrip(@TempDir Path tempDir) throws Exception {
        DatabaseExporter exporter = new DatabaseExporter(
                "jdbc:sqlite:" + tempDir.resolve("test.db").toAbsolutePath());
        SimulationParameters parameters = new SimulationParameters(9.80665, 0.05, 600, 3000);
        List<RocketState> states = List.of(
                new RocketState(0, 0, 0, 5, 1000, 500, 1, 3, false, "Старт"),
                new RocketState(0.05, 0.01, 0.25, 6, 999, 499, 1, 3, false, null));

        exporter.saveRun(parameters, states);

        List<Long> runs = exporter.listRuns();
        assertEquals(1, runs.size());

        List<RocketState> loaded = exporter.loadRun(runs.get(0));
        assertEquals(2, loaded.size());
        assertEquals(0.05, loaded.get(1).getTime(), 1e-9);
        assertEquals(0.01, loaded.get(1).getAltitude(), 1e-9);
        assertEquals(0.25, loaded.get(1).getVelocity(), 1e-9);
        assertEquals(1000, loaded.get(0).getTotalMass(), 1e-9);
        assertEquals("Старт", loaded.get(0).getLastEvent());
    }
}
