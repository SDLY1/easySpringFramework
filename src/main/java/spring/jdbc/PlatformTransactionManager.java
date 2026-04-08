package spring.jdbc;

public interface PlatformTransactionManager {
    void begin();
    void commit();
    void rollback();
}
