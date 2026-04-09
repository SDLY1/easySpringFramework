package spring.jdbc;

import spring.annotation.Autowired;
import spring.annotation.Component;
import spring.annotation.Transactional;
import spring.aop.MethodInterceptor;

import java.lang.reflect.Method;

@Component

public class TransactionInterceptor implements MethodInterceptor {
    @Autowired
    private PlatformTransactionManager transactionManager;

    @Override
    public Object invoke(Object target, Method method, Object[] args) throws Throwable {
        // 判断是否有@Transactional
        boolean isTransactional = method.isAnnotationPresent(Transactional.class)
                || target.getClass().isAnnotationPresent(Transactional.class);

        if (!isTransactional) {
            return method.invoke(target, args);
        }

        // Spring事务流程
        Object result;
        try {
            System.out.println("事务启动了");
            transactionManager.begin();
            result = method.invoke(target, args);
            transactionManager.commit();
        } catch (java.lang.reflect.InvocationTargetException e) {
            // 💡 ：如果是反射调用的异常，我们需要回滚，并抛出里面包装的真实业务异常
            transactionManager.rollback();
            throw e.getTargetException();
        } catch (Exception e) {
            transactionManager.rollback();
            throw e;
        }
        return result;
    }
}
