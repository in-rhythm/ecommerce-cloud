package com.ecommerce.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ecommerce.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户Mapper
 * 继承BaseMapper后自动拥有CRUD方法：
 *   insert、deleteById、updateById、selectById、selectList 等
 * 不需要写XML，不需要写SQL（单表操作）
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}