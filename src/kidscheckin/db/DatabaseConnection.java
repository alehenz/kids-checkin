package kidscheckin.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton that owns the single JDBC connection for this desktop app.
 * Settings come from db.properties in the project root (the folder NetBeans
 * runs from). Defaults match the MySQL Docker container described in the README.
 *
 * Trade-off: a Singleton is global state. Fine for a single-user desktop app,
 * but a multi-user server would use a connection pool instead.
 */
public final class DatabaseConnection {

    private static DatabaseConnection instance;

    private final String url;
    private final String user;
    private final String password;
    private Connection connection;

    private DatabaseConnection() {
        Properties props = new Properties();
        try (InputStream in = new FileInputStream("db.properties")) {
            props.load(in);
        } catch (IOException e) {
            System.err.println("db.properties not found, using defaults.");
        }
        url = props.getProperty("db.url", "jdbc:mysql://localhost:3306/kidscheckin");
        user = props.getProperty("db.user", "kidscheckin");
        password = props.getProperty("db.password", "change_me");
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /** Opens the connection on first use, and reopens it if it was closed. */
    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(url, user, password);
            connection.setAutoCommit(true);
        }
        return connection;
    }

    public void beginTransaction() throws SQLException {
        getConnection().setAutoCommit(false);
    }

    public void commit() throws SQLException {
        Connection c = getConnection();
        c.commit();
        c.setAutoCommit(true);
    }

    /** Never throws, so it is safe to call from a catch block. */
    public void rollback() {
        try {
            Connection c = getConnection();
            c.rollback();
            c.setAutoCommit(true);
        } catch (SQLException e) {
            System.err.println("Rollback failed: " + e.getMessage());
        }
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Close failed: " + e.getMessage());
        }
    }
}
