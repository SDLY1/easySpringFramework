package spring.aop;

import spring.ApplicationContext;
import spring.BeanDefinition;
import spring.SmartInstantiationAwareBeanPostProcessor;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;

public class AroundProxyBeanPostProcessor implements SmartInstantiationAwareBeanPostProcessor {
    private final ApplicationContext ctx;

    // 构造方法传入 this
    public AroundProxyBeanPostProcessor(ApplicationContext ctx) {
        this.ctx = ctx;
    }
    private final Map<String, Object> proxyBeans = new HashMap<>();


    @Override
    public Object beforeInitializeBean(Object bean, String beanName) {
        if (bean instanceof SmartInstantiationAwareBeanPostProcessor) {

            return bean;
        }
        if (proxyBeans.containsKey(beanName)) {
            return bean;
        }
        Class<?> beanClass = bean.getClass();
        Around around = beanClass.getAnnotation(Around.class);
        if(around!=null){
            String handlerName = null;
            try {
                handlerName= (String) around.annotationType().getMethod("value").invoke(around);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            proxyBeans.put(beanName, createProxy(beanClass, bean, handlerName));
            return bean;
        }
        return bean;
    }

    @Override
    public Object getEarlyBeanReference(Object bean, String beanName) {
        if (bean instanceof SmartInstantiationAwareBeanPostProcessor) {
            return bean;
        }
        Object existing = proxyBeans.get(beanName);
        if (existing != null) {
            return existing;
        }
        Class<?> beanClass = bean.getClass();
        Around around = beanClass.getAnnotation(Around.class);
        if (around == null) {
            return bean;
        }
        String handlerName;
        try {
            handlerName = (String) around.annotationType().getMethod("value").invoke(around);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        Object proxy = createProxy(beanClass, bean, handlerName);
        proxyBeans.put(beanName, proxy);
        return proxy;
    }

    private Object createProxy(Class<?> beanClass, Object bean, String handlerName) {

        Object handlerBean= ctx.createBeanIfNotExists(handlerName);

        if (!(handlerBean instanceof MethodInterceptor)) {
            throw new RuntimeException("不合法的处理器：" + handlerName);
        }

        return ProxyResolver.getInstance().createProxy(bean, (MethodInterceptor) handlerBean);
    }

    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        return proxyBeans.getOrDefault(beanName, bean);
    }
}
