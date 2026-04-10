package spring.test;

import spring.App;
import spring.ApplicationContext;
import spring.EasySpringApplication;
import spring.annotation.ComponentScan;

import java.util.List;
@ComponentScan({"spring", "spring/hhh"})
public class TestSpring {
    public static void main(String[] args) throws Exception {
        // 启动容器
        ApplicationContext ctx = EasySpringApplication.run(TestSpring.class);
//        ctx.refresh();
        System.out.println("================ 容器启动成功 ================");

        UserService userService = ctx.getBean(UserService.class);

        // ============== 1. 正常插入 ==============
//        User user = new User();
//        user.setUsername("test-user");
//        user.setPassword("123456");
//        user.setNickname("测试用户"); // 补充nickname
//        user.setPhone("13800138000");

//        userService.add(user);
//        System.out.println("✅ 插入成功");

        // ============== 2. 查询 ==============
//        List<User> list = userService.findAll();
//        System.out.println("✅ 查询结果：");
//        list.forEach(System.out::println);

        // ============== 3. 事务回滚测试 ==============
        try {
            userService.testTx();
        } catch (RuntimeException e) {
            System.out.println("\n⚠️ 异常触发，事务已回滚");
            e.printStackTrace(); // 打印异常栈，方便调试
        }

        // ============== 4. 回滚后查询 ==============
        List<User> afterList = userService.findAll();
        System.out.println("✅ 回滚后数据数量：" + afterList.size());
        if (afterList.isEmpty()) {
            System.out.println("=============================================");
            System.out.println("           ✅ 事务测试：全部回滚成功！");
            System.out.println("=============================================");
        }

        ctx.close();
    }
}