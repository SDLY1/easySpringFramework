package spring;

import spring.annotation.*;
import spring.aop.AroundProxyBeanPostProcessor;
import spring.aop.ObjectFactory;
import spring.jdbc.TransactionBeanPostProcessor;


import java.io.File;
import java.io.IOException;
import java.io.InputStream;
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

    private List<String> basePackages;
    private Properties configProperties = new Properties();
    public ApplicationContext(List<String> basePackages) {
        this.basePackages = basePackages;
        registerShutdownHook();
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

    private  Map<String, Object> disposableBeans = new LinkedHashMap<>();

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
//    public void initContext(String packageName) throws IOException {
//        initBeanPostProcessor();
//    }
    private void initBeanPostProcessor() {
        postProcessors.add(new AroundProxyBeanPostProcessor(this));
        postProcessors.add(new TransactionBeanPostProcessor(this));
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
        String packageDirName = packageName.replace(".", "/");

        // 获取类加载器中的资源
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        java.util.Enumeration<URL> dirs = classLoader.getResources(packageDirName);

        while (dirs.hasMoreElements()) {
            URL url = dirs.nextElement();
            String protocol = url.getProtocol();

            if ("file".equals(protocol)) {
                // 1. 本地文件系统扫描（在 IDE 中直接运行时的逻辑）
                String filePath = java.net.URLDecoder.decode(url.getFile(), "UTF-8");
                scanFileClasses(new File(filePath), packageName, classList);
            } else if ("jar".equals(protocol)) {
                // 2. JAR 包内部扫描（打包成可执行 jar 后的运行逻辑）
                scanJarClasses(url, packageDirName, classList);
            }
        }
        return classList;
    }

    // --- 新增：文件系统扫描逻辑 ---
    private void scanFileClasses(File dir, String packageName, List<Class<?>> classList) {
        File[] files = dir.listFiles();
        if (files == null){ return;}

        for (File file : files) {
            if (file.isDirectory()) {
                // 递归扫描子目录
                scanFileClasses(file, packageName + "." + file.getName(), classList);
            } else if (file.getName().endsWith(".class")) {
                // 提取类名并加载
                String className = packageName + "." + file.getName().substring(0, file.getName().length() - 6);
                try {
                    classList.add(Class.forName(className));
                } catch (ClassNotFoundException e) {
                    System.err.println("无法加载类: " + className);
                }
            }
        }
    }

    // --- 新增：JAR 包扫描逻辑 ---
    private void scanJarClasses(URL url, String packageDirName, List<Class<?>> classList) throws IOException {
        java.net.JarURLConnection jarURLConnection = (java.net.JarURLConnection) url.openConnection();
        java.util.jar.JarFile jarFile = jarURLConnection.getJarFile();
        java.util.Enumeration<java.util.jar.JarEntry> jarEntries = jarFile.entries();

        while (jarEntries.hasMoreElements()) {
            java.util.jar.JarEntry jarEntry = jarEntries.nextElement();
            String name = jarEntry.getName();

            // 过滤出当前包下且以 .class 结尾的文件
            if (name.startsWith(packageDirName) && name.endsWith(".class")) {
                String className = name.substring(0, name.length() - 6).replace("/", ".");
                try {
                    classList.add(Class.forName(className));
                } catch (ClassNotFoundException | NoClassDefFoundError e) {
                    // 忽略无法加载的类（可能是某些没有引入依赖的可选类）
                }
            }
        }
    }

    protected boolean canCreate(Class<?> type) {
        if (type.isAnnotation()) {
            return false;
        }
        return type.isAnnotationPresent(Component.class)|| type.isAnnotationPresent(Configuration.class);
    }

    protected BeanDefinition wrapper(Class<?> type) {
        BeanDefinition beanDefinition = new BeanDefinition(type);
        if (beanDefinitionMap.containsKey(beanDefinition.getName())) {
            System.out.println("重复Bean: " + beanDefinition.getName()
                    + " 类: " + type.getName());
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
            if (beanDefinition.isFactoryBean()) {
                Method factoryMethod = beanDefinition.getFactoryMethod();
                Object configBean = beanDefinition.getFactoryBean();
                // 方法参数注入（Spring标准：按类型从容器取）
                Object[] args = Arrays.stream(factoryMethod.getParameterTypes())
                        .map(this::getBean)
                        .toArray();
                // 执行@Bean方法，创建Bean
                bean = factoryMethod.invoke(configBean, args);
            } else {
                // 原有逻辑：类构造
                bean = constructor.newInstance();
            }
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
            if (beanDefinition.getBeanType().isAnnotationPresent(Configuration.class)) {
                parseConfigBean(bean);
            }
            ioc.put(beanDefinition.getName(), bean);
            registerDisposableBeanIfNecessary(beanName, bean, beanDefinition);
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

            if (autowriedField.isAnnotationPresent(Autowired.class)) {
                autowriedField.set(bean, getBean(autowriedField.getType()));
            }
            if (autowriedField.isAnnotationPresent(Value.class)) {
                Value valueAnno = autowriedField.getAnnotation(Value.class);
                String key = valueAnno.value().replace("${", "").replace("}", "");
                String value = configProperties.getProperty(key);
                if (value != null) {
                    // 基础类型转换逻辑
                    if (autowriedField.getType() == Integer.class || autowriedField.getType() == int.class) {
                        autowriedField.set(bean, Integer.parseInt(value));
                    } else {
                        autowriedField.set(bean, value);
                    }
                }
            }
        }
    }

    public Object createBeanIfNotExists(String beanName){
        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) {
            throw new RuntimeException("Bean不存在：" + beanName);
        }
        return createBean(bd);
    }
    private void registerDisposableBeanIfNecessary(String beanName, Object bean, BeanDefinition bd) {
        // 判断是否需要销毁：实现DisposableBean 或 有@PreDestroy 或 有@Bean(destroyMethod)
        boolean needDestroy = bean instanceof DisposableBean
                || bd.getPreDestroyMethod() != null
                || (bd.getDestroyMethodName() != null && !bd.getDestroyMethodName().isEmpty());

        if (needDestroy) {
            disposableBeans.put(beanName, bean);
        }
    }
    public void destroySingletons() {
        // 逆序销毁（原生Spring：先销毁依赖者，再销毁被依赖者）
        ArrayList<String> beanNames = new ArrayList<>(disposableBeans.keySet());
        Collections.reverse(beanNames);

        for (String beanName : beanNames) {
            Object bean = disposableBeans.remove(beanName);
            BeanDefinition bd = beanDefinitionMap.get(beanName);

            try {
                // 执行顺序：@PreDestroy → DisposableBean.destroy() → @Bean(destroyMethod)
                // 1. 执行@PreDestroy
                if (bd.getPreDestroyMethod() != null) {
                    bd.getPreDestroyMethod().setAccessible(true);
                    bd.getPreDestroyMethod().invoke(bean);
                }
                // 2. 执行DisposableBean接口
                if (bean instanceof DisposableBean disposableBean) {
                    disposableBean.destroy();
                }
                // 3. 执行@Bean指定的销毁方法
                if (bd.getDestroyMethodName() != null && !bd.getDestroyMethodName().isEmpty()) {
                    java.lang.reflect.Method destroyMethod = bean.getClass().getMethod(bd.getDestroyMethodName());
                    destroyMethod.invoke(bean);
                }
            } catch (Exception e) {
                System.err.println("销毁Bean [" + beanName + "] 失败：" + e.getMessage());
            }
        }

        // 清空所有缓存
        ioc.clear();
        earlySingletonCache.clear();
        singletonFactories.clear();
        disposableBeans.clear();
    }

    // 3. 容器关闭入口（原生Spring：close()）
    public void close() {
        destroySingletons();
    }

    // 4. 注册JVM关闭钩子（原生Spring：程序退出自动销毁）
    private void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::close));
    }
    private void parseConfigBean(Object configBean) {
        Class<?> configClass = configBean.getClass();

        for (Method method : configClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Bean.class)) {
                Bean beanAnno = method.getAnnotation(Bean.class);
                String beanName = beanAnno.value().isEmpty()
                        ? method.getName()
                        : beanAnno.value();

                BeanDefinition bd = new BeanDefinition(method.getReturnType(), beanName);
                // 新增：保存@Bean指定的销毁方法名
                bd.setDestroyMethodName(beanAnno.destroyMethod());
                bd.setFactoryMethod(method);
                bd.setFactoryBean(configBean);
                beanDefinitionMap.put(beanName, bd);
            }
        }
    }
    public void refresh() {
        try {
            //加载配置文件
            loadEnvironmentProperties();
            // 1. 扫描并注册 BeanDefinition
            scanAndRegisterBeanDefinitions();

            // 2. 初始化 BeanPostProcessor
            initBeanPostProcessor();

            // 3. 先创建配置类（@Configuration）
            createConfigurationBeans();

            // 4. 创建所有普通 Bean
            createAllBeans();

        } catch (Exception e) {
            throw new RuntimeException("容器启动失败", e);
        }
    }

    private void createAllBeans() {
        List<BeanDefinition> allBeans = new ArrayList<>(beanDefinitionMap.values());
        // 遍历复制后的List，创建所有Bean
        allBeans.forEach(this::createBean);
    }

    private void createConfigurationBeans() {
        List<BeanDefinition> configBeans = new ArrayList<>();
        for (BeanDefinition bd : beanDefinitionMap.values()) {
            if (bd.getBeanType().isAnnotationPresent(Configuration.class)) {
                configBeans.add(bd);
            }
        }
        // 遍历复制后的List，创建配置类
        configBeans.forEach(this::createBean);
    }

    private void scanAndRegisterBeanDefinitions() throws IOException {
        for(String basePackage:basePackages) {
            scanPackage(basePackage).stream()
                    .filter(this::canCreate)
                    .forEach(this::wrapper);
        }
    }
    private void loadEnvironmentProperties() {
        try {
            // 获取类加载器
            ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
            // 读取 classpath 下的 application.properties 文件
            InputStream inputStream = classLoader.getResourceAsStream("application.properties");

            if (inputStream != null) {
                configProperties.load(inputStream);
                System.out.println("成功加载 application.properties 配置文件");
            } else {
                System.out.println("未找到 application.properties，将使用默认配置运行");
            }
        } catch (Exception e) {
            throw new RuntimeException("读取配置文件失败", e);
        }
    }


    public String getProperty(String key, String defaultValue) {
        return configProperties.getProperty(key, defaultValue);
    }
}
