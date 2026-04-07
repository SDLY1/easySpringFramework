package spring;

import net.bytebuddy.asm.Advice;
import spring.aop.AroundProxyBeanPostProcessor;
import spring.aop.ObjectFactory;
import spring.sub.Dog;


import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

public class ApplicationContext {

    public ApplicationContext(String packageName) throws IOException {
        initContext(packageName);
    }

    private Map<String, BeanDefinition> beanDefinitionMap = new HashMap<>();
    // 一级缓存：完全创建好的Bean
    private Map<String, Object> ioc = new HashMap<>();
    // 二级缓存：提前曝光的代理（早期代理）
    private Map<String, Object> earlySingletonCache = new HashMap<>();
    // 三级缓存：Bean工厂，用于生成提前代理
    private Map<String, ObjectFactory<?>> singletonFactories = new HashMap<>();

    // 正在创建的Bean
    private Set<String> singletonsCurrentlyInCreation = new HashSet<>();
    private List<BeanPostProcessor> postProcessors = new ArrayList<>();

    public Object getBean(String name) {
        if (name == null) {
            return null;
        }
        Object bean = this.ioc.get(name);
        if (bean != null) {
            return bean;
        }
        if (beanDefinitionMap.containsKey(name)) {
            return createBean(beanDefinitionMap.get(name));
        }
        return null;
    }

    public <T> T getBean(Class<T> beanType) {
        String beanName = this.beanDefinitionMap.values()
                .stream()
                .filter(bd -> beanType.isAssignableFrom(bd.getBeanType()))
                .map(BeanDefinition::getName)
                .findFirst()
                .orElse(null);

        return (T) getBean(beanName);
    }

    public <T> List<T> getBeans(Class<T> beanType) {
        return this.beanDefinitionMap.values()
                .stream()
                .filter(bd -> beanType.isAssignableFrom(bd.getBeanType()))
                .map(BeanDefinition::getName)
                .map(this::getBean)
                .map((bean) -> (T) (bean))
                .toList();
    }

    public void initContext(String packageName) throws IOException {
//        ApplicationContext.class.getClassLoader().getResource("");

//        List<Class<?>> compontentClassList= scanpackage(packageName).stream().filter(c -> c.isAnnotationPresent(Component.class)).toList();
        scanPackage(packageName).stream()
                .filter(this::canCreate)
                .forEach(this::wrapper);
        initBeanPostProcessor();

        beanDefinitionMap.values()
                .forEach(this::createBean);
    }

    private void initBeanPostProcessor() {
        postProcessors.add(new AroundProxyBeanPostProcessor(this));
        beanDefinitionMap.values()
                .stream()
                .filter(bd ->
                    BeanPostProcessor.class.isAssignableFrom(bd.getBeanType())
                )
                .map(this::createBean)
                .map(bean -> (BeanPostProcessor) bean)
                .forEach(postProcessors::add);
    }

    private List<Class<?>> scanPackage(String packageName) throws IOException {
        List<Class<?>> classList = new ArrayList<>();
        // a.b.v a/b/c
        URL resource = this.getClass()
                .getClassLoader()
                .getResource(packageName.replace(".", File.separator));
        String url = resource.getPath();


        if (url.startsWith("/") && url.contains(":")) {
            url = url.substring(1);
        }

        Path path = Path.of(url);

        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path absolutePath = file.toAbsolutePath();
                if (absolutePath.toString()
                        .endsWith(".class")) {
                    String replaceStr = absolutePath.toString()
                            .replace(File.separator, ".");
                    int packageIndex = replaceStr.indexOf(packageName);
                    String className = replaceStr.substring(packageIndex, replaceStr.length() - ".class".length());
                    try {
                        classList.add(Class.forName(className));
                    } catch (ClassNotFoundException e) {
                        throw new RuntimeException(e);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });

        return classList;
    }

    protected boolean canCreate(Class<?> type) {
        return type.isAnnotationPresent(Component.class);
    }

    protected BeanDefinition wrapper(Class<?> type) {
        BeanDefinition beanDefinition = new BeanDefinition(type);
        if (beanDefinitionMap.containsKey(beanDefinition.getName())) {
            throw new RuntimeException("bean名字重复");
        }
        beanDefinitionMap.put(beanDefinition.getName(), beanDefinition);
        return beanDefinition;
    }

    protected Object createBean(BeanDefinition beanDefinition) {
        String name = beanDefinition.getName();
        Object bean = getSingleton(name);
        if(bean!=null){
            return bean;
        }
        return doCreateBean(beanDefinition);
    }
    private Object getSingleton(String beanName) {
        // 一级缓存有，直接返回
        Object bean = ioc.get(beanName);
        // 正在创建 && 一级缓存没有 → 尝试获取提前代理
        if (bean == null && singletonsCurrentlyInCreation.contains(beanName)) {
            // 先从二级缓存拿
            bean = earlySingletonCache.get(beanName);
            if (bean == null) {
                // 从三级缓存的工厂生成代理
                ObjectFactory<?> factory = singletonFactories.get(beanName);
                if (factory != null) {
                    bean = factory.getObject();
                    // 放入二级缓存
                    earlySingletonCache.put(beanName, bean);
                    // 移除三级缓存
                    singletonFactories.remove(beanName);
                }
            }
        }
        return bean;
    }

    private Object doCreateBean(BeanDefinition beanDefinition) {
        String beanName=beanDefinition.getName();
        Constructor<?> constructor = beanDefinition.getConstructor();
        Object bean;
        boolean inCreation = false;
        try {
            bean = constructor.newInstance();

            singletonsCurrentlyInCreation.add(beanName);
            inCreation = true;

            Object finalBean = bean;
            singletonFactories.put(beanName, () -> {

                Object earlyBean = finalBean;
                for (BeanPostProcessor bp : postProcessors) {
                    if (bp instanceof SmartInstantiationAwareBeanPostProcessor smart) {
                        earlyBean = smart.getEarlyBeanReference(earlyBean, beanName);
                    }
                }
                return earlyBean;
            });
            autowiredBean(bean, beanDefinition);
            bean = initializeBean(bean, beanDefinition);
            ioc.put(beanDefinition.getName(), bean);
            return bean;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (inCreation) {
                singletonsCurrentlyInCreation.remove(beanName);
            }
            singletonFactories.remove(beanName);
            earlySingletonCache.remove(beanName);
        }
    }

    private Object initializeBean(Object bean, BeanDefinition beanDefinition) throws IllegalAccessException, InvocationTargetException {
        System.out.println("进入initializeBean，bean = " + bean);
        for (BeanPostProcessor postProcessor : postProcessors) {
            bean = postProcessor.beforeInitializeBean(bean, beanDefinition.getName());
        }
        System.out.println("before执行完，bean = " + bean);
        Method postConstructMethod = beanDefinition.getPostConstructMethod();
        if (postConstructMethod != null) {
            postConstructMethod.invoke(bean);
        }
        for (BeanPostProcessor postProcessor : postProcessors) {
            bean = postProcessor.afterInitializeBean(bean, beanDefinition.getName());
        }
        return bean;
    }

    private void autowiredBean(Object bean, BeanDefinition beanDefinition) throws IllegalAccessException {
        for (Field autowriedField : beanDefinition.getAutowiredFields()) {
            autowriedField.setAccessible(true);
//            Object autowireBean = null;

            autowriedField.set(bean, getBean(autowriedField.getType()));
        }
    }
//    public BeanDefinition findBeanDefinition(String handlerName){
//        return beanDefinitionMap.get(handlerName);
//    }
    public Object createBeanIfNotExists(String beanName){
        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) {
            throw new RuntimeException("Bean不存在：" + beanName);
        }
        return createBean(bd);
    }

}
