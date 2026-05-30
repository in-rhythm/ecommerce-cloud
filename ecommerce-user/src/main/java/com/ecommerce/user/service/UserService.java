package com.ecommerce.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.user.entity.User;

/**
 * 用户服务接口
 *
 * @author ecommerce
 */
public interface UserService extends IService<User> {

    /**
     * 根据用户名查询用户
     */
    User getByUsername(String username);

    /**
     * 用户注册
     */
    User register(User user);

    /**
     * 校验密码
     */
    boolean checkPassword(String rawPassword, String encodedPassword);
}