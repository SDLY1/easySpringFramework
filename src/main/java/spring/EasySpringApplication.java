package spring;

import spring.annotation.ComponentScan;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EasySpringApplication {
    public static ApplicationContext run(Class<?> primaryClass) throws IOException {


        List<String> basePackages = new ArrayList<>();
        // 1. 推导包路径
        basePackages.add(primaryClass.getPackageName());
        if (primaryClass.isAnnotationPresent(ComponentScan.class)) {
            ComponentScan scan = primaryClass.getAnnotation(ComponentScan.class);

            if (scan.value().length > 0) {
                basePackages.clear();
                basePackages.addAll(Arrays.asList(scan.value()));
            }
        }

        System.out.println("Boot启动，扫描包：" + basePackages.toString());
        // 2. 创建容器
        ApplicationContext ctx = new ApplicationContext(basePackages);

        // 3. 启动容器
        ctx.refresh();

        return ctx;
    }
}
