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
import java.util.ArrayList;
import java.util.List;

public class DatabaseExporter {
    private static final String DEFAULT_URL = "jdbc:sqlite:simulation_results.db";

    private final String url;

    public DatabaseExporter() {
        this(DEFAULT_URL);
    }

    public DatabaseExporter(String url) {
        this.url = url;
    }

    public synchronized void saveRun(SimulationParameters params, Iterable<RocketState> states) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setAutoCommit(false);
            try {
                createSchema(connection);
                long runId = insertRun(connection, params);
                insertStates(connection, runId, states);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public synchronized List<Long> listRuns() throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url)) {
            createSchema(connection);
            try (Statement statement = connection.createStatement();
                 var rs = statement.executeQuery("SELECT id FROM runs ORDER BY id")) {
                while (rs.next()) {
                    ids.add(rs.getLong(1));
                }
            }
        }
        return ids;
    }

    public synchronized List<RocketState> loadRun(long runId) throws SQLException {
        List<RocketState> states = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url)) {
            createSchema(connection);
            String sql = "SELECT t_s,altitude_m,velocity_m_s,acceleration_m_s2,total_mass_kg,"
                    + "stage_fuel_kg,active_stage,stages_left,event FROM run_points "
                    + "WHERE run_id=? ORDER BY id";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, runId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        states.add(new RocketState(
                                rs.getDouble(1),
                                rs.getDouble(2),
                                rs.getDouble(3),
                                rs.getDouble(4),
                                rs.getDouble(5),
                                rs.getDouble(6),
                                rs.getInt(7),
                                rs.getInt(8),
                                false,
                                rs.getString(9)));
                    }
                }
            }
        }
        return states;
    }

    private static void createSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS runs ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "created_at TEXT NOT NULL,"
                    + "gravity REAL NOT NULL,"
                    + "time_step REAL NOT NULL,"
                    + "max_time REAL NOT NULL)");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS run_points ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "run_id INTEGER NOT NULL,"
                    + "t_s REAL NOT NULL,"
                    + "altitude_m REAL NOT NULL,"
                    + "velocity_m_s REAL NOT NULL,"
                    + "acceleration_m_s2 REAL NOT NULL,"
                    + "total_mass_kg REAL NOT NULL,"
                    + "stage_fuel_kg REAL NOT NULL,"
                    + "active_stage INTEGER NOT NULL,"
                    + "stages_left INTEGER NOT NULL,"
                    + "event TEXT,"
                    + "FOREIGN KEY(run_id) REFERENCES runs(id))");
        }
    }

    private static long insertRun(Connection connection, SimulationParameters params) throws SQLException {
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
        throw new SQLException("Не удалось получить идентификатор прогона");
    }

    private static void insertStates(Connection connection, long runId, Iterable<RocketState> states) throws SQLException {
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
