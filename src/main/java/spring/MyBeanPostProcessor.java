package spring;
//@Component
public class MyBeanPostProcessor implements BeanPostProcessor{
    @Override
    public Object beforeInitializeBean(Object bean, String beanName) {
        return bean;
    }

    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        return bean;
    }
}
