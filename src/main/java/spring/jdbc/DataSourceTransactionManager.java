package spring.jdbc;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class DataSourceTransactionManager implements PlatformTransactionManager {
    private final DataSource dataSource;

    public DataSourceTransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void begin() {
        try {
            Connection conn = dataSource.getConnection();
            conn.setAutoCommit(false);
            TransactionSynchronizationManager.bindConnection(conn);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void commit() {
        try {
            Connection conn = TransactionSynchronizationManager.getConnection();
            conn.commit();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            closeConnection();
        }
    }

    @Override
    public void rollback() {
        try {
            Connection conn = TransactionSynchronizationManager.getConnection();
            conn.rollback();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            closeConnection();
        }
    }

    private void closeConnection() {
        try {
            Connection conn = TransactionSynchronizationManager.getConnection();
            if (conn != null) {
                conn.close();
                TransactionSynchronizationManager.unbindConnection();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
