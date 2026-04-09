package spring.jdbc;

import spring.ApplicationContext;
import spring.SmartInstantiationAwareBeanPostProcessor;
import spring.annotation.Transactional;
import spring.aop.MethodInterceptor;
import spring.aop.ProxyResolver;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public class TransactionBeanPostProcessor implements SmartInstantiationAwareBeanPostProcessor {

    private final ApplicationContext ctx;
    private  Map<String, Object> proxyCache = new HashMap<>();
    public TransactionBeanPostProcessor(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public Object getEarlyBeanReference(Object bean, String beanName) {
        if (proxyCache.containsKey(beanName)) {
            return proxyCache.get(beanName);
        }
        if (!needTransaction(bean)) {
            return bean;
        }

        MethodInterceptor interceptor = ctx.getBean(TransactionInterceptor.class);

        return ProxyResolver.getInstance().createProxy(bean, interceptor);
    }

    private boolean needTransaction(Object bean) {
        Class<?> clazz = bean.getClass();

        // 类上有
        if (clazz.isAnnotationPresent(Transactional.class)) {
            return true;
        }

        // 方法上有
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Transactional.class)) {
                return true;
            }
        }

        return false;
    }
    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        // 如果在处理循环依赖时已经生成过代理，直接返回缓存中的代理对象
        if (proxyCache.containsKey(beanName)) {
            return proxyCache.get(beanName);
        }
        // 如果不需要事务，返回原对象
        if (!needTransaction(bean)) {
            return bean;
        }

        // 创建代理对象
        MethodInterceptor interceptor = ctx.getBean(TransactionInterceptor.class);
        Object proxy = ProxyResolver.getInstance().createProxy(bean, interceptor);
        proxyCache.put(beanName, proxy);
        return proxy;
    }
}