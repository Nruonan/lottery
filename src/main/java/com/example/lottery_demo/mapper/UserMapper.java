package com.example.lottery_demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.lottery_demo.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Optional;

/**
 * 用户Mapper
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据用户名查找用户
     * @param username 用户名
     * @return 用户
     */
    @Select("SELECT * FROM t_user WHERE username = #{username}")
    User findByUsername(String username);

    /**
     * 根据手机号查找用户
     * @param phone 手机号
     * @return 用户
     */
    @Select("SELECT * FROM t_user WHERE phone = #{phone}")
    User findByPhone(String phone);

    /**
     * 检查用户名是否存在
     * @param username 用户名
     * @return 是否存在
     */
    @Select("SELECT COUNT(1) > 0 FROM t_user WHERE username = #{username}")
    boolean existsByUsername(String username);

    /**
     * 检查手机号是否存在
     * @param phone 手机号
     * @return 是否存在
     */
    @Select("SELECT COUNT(1) > 0 FROM t_user WHERE phone = #{phone}")
    boolean existsByPhone(String phone);

    /**
     * 统计用户总数
     * @return 用户总数
     */
    @Select("SELECT COUNT(1) FROM t_user")
    long count();
}