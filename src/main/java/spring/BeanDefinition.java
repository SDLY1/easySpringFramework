package spring;

import spring.annotation.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BeanDefinition {
    private final String name;
    private final Constructor<?> constructor;
    private final Method postConstructMethod;
    private final List<Field> autowiredFields;
    private  final Class<?> beanType;
    private final Method preDestroyMethod;
    private Method factoryMethod;
    private Object factoryBean;
    private String destroyMethodName;
    public  BeanDefinition(Class<?> type){
        this.beanType=type;
        Component component = type.getDeclaredAnnotation(Component.class);

        if(component!=null) {
            this.name = component.name().isEmpty() ? type.getSimpleName() : component.name();
        }else if (type.isAnnotationPresent(Configuration.class)) {
            // 用类名首字母小写
            String simpleName = type.getSimpleName();
            char[] chars = simpleName.toCharArray();
            chars[0] = Character.toLowerCase(chars[0]);
             this.name = new String(chars);
        }else{
            this.name=type.getSimpleName();
        }

        try {
            this.constructor=type.getConstructor();
            this.postConstructMethod=Arrays.stream(type.getDeclaredMethods()).filter(m ->m.isAnnotationPresent(PostConstruct.class)).findFirst().orElse(null);
            this.preDestroyMethod = Arrays.stream(type.getDeclaredMethods()).filter(m -> m.isAnnotationPresent(PreDestroy.class)).findFirst().orElse(null);
            this.autowiredFields =Arrays.stream(type.getDeclaredFields()).filter(f->f.isAnnotationPresent(Autowired.class)|| f.isAnnotationPresent(Value.class)).toList();
        }catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }
    public BeanDefinition(Class<?> type, String beanName) {
        this.beanType = type;
        this.name = beanName;
        // 关键：不获取构造函数！因为 @Bean 是通过方法调用创建的
        this.constructor = null;
        this.postConstructMethod = null;
        this.preDestroyMethod = null;
        this.autowiredFields = Collections.emptyList();
    }
    public String getName(){
        return name;
    }
    public Constructor<?> getConstructor(){
        return constructor;
    }

    public Method getPostConstructMethod(){
        return postConstructMethod;
    }

    public List<Field> getAutowiredFields() {
        return autowiredFields;
    }

    public Class<?> getBeanType() {
        return beanType;
    }
    public Method getPreDestroyMethod() { return preDestroyMethod; }
    public String getDestroyMethodName() { return destroyMethodName; }
    public void setDestroyMethodName(String destroyMethodName) { this.destroyMethodName = destroyMethodName; }
    public Method getFactoryMethod() { return factoryMethod; }
    public void setFactoryMethod(Method factoryMethod) { this.factoryMethod = factoryMethod; }
    public Object getFactoryBean() { return factoryBean; }
    public void setFactoryBean(Object factoryBean) { this.factoryBean = factoryBean; }

    // 判断是否是@Bean工厂Bean
    public boolean isFactoryBean() { return factoryMethod != null; }
}
