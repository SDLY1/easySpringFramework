package spring.aop;

import spring.annotation.Component;

import java.lang.reflect.Method;
import java.util.Arrays;
@Component
public class AroundInvocationHandler implements MethodInterceptor {

    @Override
    public Object invoke(Object target, Method method, Object[] args) throws Throwable {
        long start = System.currentTimeMillis();

        System.out.println("【日志】方法：" + method.getName());
        System.out.println("【日志】参数：" + Arrays.toString(args));

        Object result = method.invoke(target, args);

        long end = System.currentTimeMillis();
        System.out.println("【日志】耗时：" + (end - start) + "ms");

        return result;
    }
}
