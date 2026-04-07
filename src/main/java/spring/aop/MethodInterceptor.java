package spring.aop;

import java.lang.reflect.Method;

/**
 * Stateless interceptor that can wrap method invocation.
 * The target instance is provided per-invocation, so implementations are safe as singletons.
 */
@FunctionalInterface
public interface MethodInterceptor {
    Object invoke(Object target, Method method, Object[] args) throws Throwable;
}

