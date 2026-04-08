package spring.jdbc;

import spring.annotation.Autowired;
import spring.annotation.Component;
import spring.annotation.Transactional;
import spring.aop.Around;
import spring.aop.MethodInterceptor;

import java.lang.reflect.Method;

@Component
@Around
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
            transactionManager.begin();
            result = method.invoke(target, args);
            transactionManager.commit();
        } catch (Exception e) {
            transactionManager.rollback();
            throw e;
        }
        return result;
    }
}
