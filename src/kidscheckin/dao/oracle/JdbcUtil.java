package kidscheckin.dao.oracle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import kidscheckin.db.DatabaseConnection;

/** Small helpers shared by the Oracle DAOs. Package-private on purpose. */
final class JdbcUtil {

    private JdbcUtil() { }

    static Connection conn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    static LocalDate toLocalDate(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime().toLocalDate();
    }

    static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }

    /** Reads a nullable NUMBER column as Integer (getInt returns 0 for NULL). */
    static Integer getInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.NUMERIC);
        } else {
            ps.setInt(index, value);
        }
    }

    static boolean yes(String flag) {
        return "Y".equals(flag);
    }

    static String flag(boolean value) {
        return value ? "Y" : "N";
    }
}
