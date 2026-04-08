package spring.jdbc;



import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcTemplate {
    private final DataSource dataSource;

    public JdbcTemplate(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // 原生Spring：update方法
    public int update(String sql, Object... args) {
        try (Connection conn = getConnection();
             PreparedStatement ps = createPreparedStatement(conn, sql, args)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // 原生Spring：queryForObject方法
    public <T> T queryForObject(String sql, RowMapper<T> rowMapper, Object... args) {
        try (Connection conn = getConnection();
             PreparedStatement ps = createPreparedStatement(conn, sql, args);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rowMapper.mapRow(rs, 1);
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // 原生Spring：query方法
    public <T> List<T> query(String sql, RowMapper<T> rowMapper, Object... args) {
        List<T> result = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = createPreparedStatement(conn, sql, args);
             ResultSet rs = ps.executeQuery()) {
            int rowNum = 1;
            while (rs.next()) {
                result.add(rowMapper.mapRow(rs, rowNum++));
            }
            return result;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // 获取连接（事务感知：优先获取事务连接）
    public Connection getConnection() throws SQLException {
        Connection conn = TransactionSynchronizationManager.getConnection();
        return conn != null ? conn : dataSource.getConnection();
    }

    private PreparedStatement createPreparedStatement(Connection conn, String sql, Object... args) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) {
            ps.setObject(i + 1, args[i]);
        }
        return ps;
    }

    // 原生Spring：RowMapper接口
    public interface RowMapper<T> {
        T mapRow(ResultSet rs, int rowNum) throws SQLException;
    }
}
