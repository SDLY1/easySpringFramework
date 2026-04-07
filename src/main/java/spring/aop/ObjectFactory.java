package spring.aop;

@FunctionalInterface
public interface ObjectFactory<T> {

    T getObject();
}