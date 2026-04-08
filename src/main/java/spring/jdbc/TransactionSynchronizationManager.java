package spring.jdbc;

import java.sql.Connection;

public class TransactionSynchronizationManager {
    private static final ThreadLocal<Connection> CONNECTION_HOLDER = new ThreadLocal<>();

    public static void bindConnection(Connection conn) {
        CONNECTION_HOLDER.set(conn);
    }

    public static Connection getConnection() {
        return CONNECTION_HOLDER.get();
    }

    public static void unbindConnection() {
        CONNECTION_HOLDER.remove();
    }
}
