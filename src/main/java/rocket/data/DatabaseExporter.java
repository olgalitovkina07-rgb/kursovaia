package rocket.data;

import rocket.model.RocketState;
import rocket.model.SimulationParameters;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DatabaseExporter {
    private static final String URL = "jdbc:sqlite:simulation_results.db";

    public synchronized void saveRun(SimulationParameters params, Iterable<RocketState> states) throws SQLException {
        try (Connection connection = DriverManager.getConnection(URL)) {
            connection.setAutoCommit(false);
            createSchema(connection);
            long runId = insertRun(connection, params);
            insertStates(connection, runId, states);
            connection.commit();
        }
    }

    private void createSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS runs (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "created_at TEXT NOT NULL," +
                    "gravity REAL NOT NULL," +
                    "time_step REAL NOT NULL," +
                    "max_time REAL NOT NULL)");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS run_points (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "run_id INTEGER NOT NULL," +
                    "t_s REAL NOT NULL," +
                    "altitude_m REAL NOT NULL," +
                    "velocity_m_s REAL NOT NULL," +
                    "acceleration_m_s2 REAL NOT NULL," +
                    "total_mass_kg REAL NOT NULL," +
                    "stage_fuel_kg REAL NOT NULL," +
                    "active_stage INTEGER NOT NULL," +
                    "stages_left INTEGER NOT NULL," +
                    "event TEXT," +
                    "FOREIGN KEY(run_id) REFERENCES runs(id))");
        }
    }

    private long insertRun(Connection connection, SimulationParameters params) throws SQLException {
        String sql = "INSERT INTO runs(created_at, gravity, time_step, max_time) VALUES(?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            ps.setDouble(2, params.getGravity());
            ps.setDouble(3, params.getTimeStep());
            ps.setDouble(4, params.getMaxTime());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        throw new SQLException("Не удалось создать запись прогона");
    }

    private void insertStates(Connection connection, long runId, Iterable<RocketState> states) throws SQLException {
        String sql = "INSERT INTO run_points(run_id,t_s,altitude_m,velocity_m_s,acceleration_m_s2,total_mass_kg,stage_fuel_kg,active_stage,stages_left,event) VALUES(?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (RocketState state : states) {
                ps.setLong(1, runId);
                ps.setDouble(2, state.getTime());
                ps.setDouble(3, state.getAltitude());
                ps.setDouble(4, state.getVelocity());
                ps.setDouble(5, state.getAcceleration());
                ps.setDouble(6, state.getTotalMass());
                ps.setDouble(7, state.getCurrentStageFuel());
                ps.setInt(8, state.getActiveStageIndex());
                ps.setInt(9, state.getStagesLeft());
                ps.setString(10, state.getLastEvent());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
