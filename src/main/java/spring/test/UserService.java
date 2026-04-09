package spring.test;

import spring.annotation.Autowired;
import spring.annotation.Component;
import spring.annotation.Transactional;

import java.util.List;

@Component
@Transactional
public class UserService {

    @Autowired
    private UserDao userDao;

    // 正常插入
    public void add(User user) {
        userDao.insert(user);
    }

    // 查询全部
    public List<User> findAll() {
        return userDao.findAll();
    }

    // 事务回滚测试
    public void testTx() {
        userDao.truncate();

        User u1 = new User();
        u1.setUsername("张三1");
        u1.setPassword("123");
        u1.setNickname("张三1昵称"); // 补充nickname
        u1.setPhone("110");
        userDao.insert(u1);

        User u2 = new User();
        u2.setUsername("李四1");
        u2.setPassword("456");
        u2.setNickname("李四1昵称"); // 补充nickname
        u2.setPhone("120");
        userDao.insert(u2);

        // 抛异常 → 事务回滚
        System.out.println("准备抛异常...");
        int i = 1 / 0;
    }
}