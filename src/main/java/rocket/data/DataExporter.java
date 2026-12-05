package rocket.data;

import rocket.model.RocketState;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DataExporter {
    private final List<String> rows = new ArrayList<>();

    public DataExporter() {
        rows.add("t_s,altitude_m,velocity_m_s,acceleration_m_s2,total_mass_kg,stage_fuel_kg,active_stage,stages_left,event");
    }

    public synchronized void addState(RocketState state) {
        String event = state.getLastEvent() == null ? "" : state.getLastEvent().replace(',', ';');
        String row = String.format(Locale.US,
                "%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%d,%d,%s",
                state.getTime(),
                state.getAltitude(),
                state.getVelocity(),
                state.getAcceleration(),
                state.getTotalMass(),
                state.getCurrentStageFuel(),
                state.getActiveStageIndex(),
                state.getStagesLeft(),
                event);
        rows.add(row);
    }

    public synchronized void clear() {
        rows.clear();
        rows.add("t_s,altitude_m,velocity_m_s,acceleration_m_s2,total_mass_kg,stage_fuel_kg,active_stage,stages_left,event");
    }

    public synchronized void export(Path path) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            for (String row : rows) {
                writer.write(row);
                writer.newLine();
            }
        }
    }

    public synchronized int getRowCount() {
        return rows.size();
    }
}
