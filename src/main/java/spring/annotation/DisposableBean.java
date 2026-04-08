package spring.annotation;

public interface DisposableBean {
    void destroy() throws Exception;
}
