package spring;

/**
 * BeanPostProcessor variant that can expose an early reference (typically a proxy)
 * to resolve circular references while keeping injected references consistent.
 */
public interface SmartInstantiationAwareBeanPostProcessor extends BeanPostProcessor {
    default Object getEarlyBeanReference(Object bean, String beanName) {
        return bean;
    }
}

