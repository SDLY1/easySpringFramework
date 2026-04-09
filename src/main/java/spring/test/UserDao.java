package spring.test;

import spring.annotation.Autowired;
import spring.annotation.Component;
import spring.jdbc.JdbcTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class UserDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 新增
    // UserDao.java 中的 insert 方法
    public void insert(User user) {
        // 修正后的SQL：只包含表中存在的字段
        String sql = "INSERT INTO user (username, password, nickname, phone) VALUES (?, ?, ?, ?)";
        // 补充nickname赋值（如果为null则设为空字符串）
        String nickname = user.getNickname() == null ? "" : user.getNickname();
        jdbcTemplate.update(sql,
                user.getUsername(),
                user.getPassword(),
                nickname,
                user.getPhone()
        );
    }

    // 查询全部
    public List<User> findAll() {
        String sql = "SELECT * FROM user";
        return jdbcTemplate.query(sql, this::mapRow);
    }

    // 清空表
    public void truncate() {
        jdbcTemplate.update("TRUNCATE TABLE user");
    }

    // 结果映射
    private User mapRow(ResultSet rs, int rowNum) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id")); // 修正：直接用getInt避免类型转换问题
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setNickname(rs.getString("nickname")); // 补充映射nickname
        user.setPhone(rs.getString("phone"));
        user.setCreateTime(String.valueOf(rs.getObject("create_time", LocalDateTime.class)));
        user.setUpdateTime(String.valueOf(rs.getObject("update_time", LocalDateTime.class)));
        return user;
    }
}