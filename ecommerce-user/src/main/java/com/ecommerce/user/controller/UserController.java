package com.ecommerce.user.controller;

import com.ecommerce.common.enums.ResultCode;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.common.util.JwtUtil;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务控制器
 *
 * @author ecommerce
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 健康检查
     */
    @GetMapping("/hello")
    public Result<String> hello() {
        return Result.success("你好，这是用户服务！");
    }

    /**
     * 根据 ID 查询用户
     * 供 Feign 远程调用使用
     */
    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable("id") Long id) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        // 安全：返回前清除密码
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 用户注册
     *
     * 校验规则：
     * - username：不能为空，3-50个字符
     * - password：不能为空，6-100个字符
     * - email/phone：可选
     *
     * @param request 注册请求体（只包含注册需要的字段，不暴露 User 实体全部字段）
     * @return 注册成功的用户信息（不含密码）
     */
    @PostMapping("/register")
    public Result<User> register(@Valid @RequestBody RegisterRequest request) {
        // 将请求体转换为 User 实体
        // 这样做的好处：前端无法伪造 id、status、createTime 等字段
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(request.getPassword());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());

        User registeredUser = userService.register(user);
        return Result.success(registeredUser);
    }

    /**
     * 注册请求体（DTO）
     *
     * 为什么不用 User 实体直接接收请求？
     * 1. User 实体包含 id、status、createTime 等注册时不需要的字段
     * 2. 攻击者可能伪造这些字段
     * 3. 每个接口的入参不同，用独立 DTO 更清晰
     *
     * 校验注解说明：
     * @NotBlank：不能为 null、不能为空字符串、不能全空格
     * @Size：字符串长度限制
     */
    @Data
    public static class RegisterRequest {

        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 50, message = "用户名长度为3-50个字符")
        private String username;

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 100, message = "密码长度为6-100个字符")
        private String password;

        private String email;

        private String phone;
    }


// 在 UserController 类中新增以下两个方法

    /**
     * 用户登录
     *
     * 流程：
     * 1. 根据用户名查询用户
     * 2. BCrypt 验证密码
     * 3. 生成 JWT Token 返回
     *
     * 注意：登录接口不校验 Token（在网关白名单中）
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        // 1. 查询用户
        User user = userService.getByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        // 2. 验证密码
        if (!userService.checkPassword(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        // 3. 生成 JWT Token
        String token = JwtUtil.generateToken(user.getId(), user.getUsername());

        // 4. 返回用户信息 + Token
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userId", user.getId());
        data.put("username", user.getUsername());

        return Result.success("登录成功", data);
    }

    /**
     * 登录请求体
     */
    @Data
    public static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;

        @NotBlank(message = "密码不能为空")
        private String password;
    }

}