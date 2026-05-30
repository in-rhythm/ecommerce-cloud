package com.ecommerce.common.result;

import com.ecommerce.common.enums.ResultCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

import java.io.Serializable;

/**
 * 统一响应结果
 *
 * 阿里规范：
 * - 类名 Result，见名知意
 * - 实现 Serializable（远程调用必须序列化）
 * - 使用 @Getter 而非 @Data（避免生成不必要的setter）
 * - 使用 @JsonInclude(NON_NULL) 过滤null字段
 * - 构造方法私有，通过静态工厂方法创建实例
 * - isSuccess() 判断是否成功（阿里推荐布尔判断方法用is前缀）
 *
 * @param <T> 响应数据类型
 * @author ecommerce
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态码 */
    private final Integer code;

    /** 提示信息 */
    private final String message;

    /** 响应数据 */
    private final T data;

    /** 时间戳 */
    private final Long timestamp;

    /**
     * 私有构造方法
     */
    private Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    // ==================== 静态工厂方法 ====================

    /**
     * 成功（无数据）
     */
    public static <T> Result<T> success() {
        return new Result<>(ResultCode.SUCCESS.getCode(),
                ResultCode.SUCCESS.getMessage(),
                null);
    }

    /**
     * 成功（带数据）
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(),
                ResultCode.SUCCESS.getMessage(),
                data);
    }

    /**
     * 成功（自定义消息 + 数据）
     */
    public static <T> Result<T> success(String message, T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), message, data);
    }

    /**
     * 失败（使用 ResultCode）
     */
    public static <T> Result<T> failure(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    /**
     * 失败（使用 ResultCode + 自定义消息）
     */
    public static <T> Result<T> failure(ResultCode resultCode, String message) {
        return new Result<>(resultCode.getCode(), message, null);
    }

    /**
     * 失败（自定义状态码 + 消息）
     */
    public static <T> Result<T> failure(Integer code, String message) {
        return new Result<>(code, message, null);
    }

    // ==================== 判断方法 ====================

    /**
     * 是否成功
     * 阿里规范：布尔判断方法用 is 前缀
     */
    public boolean isSuccess() {
        return ResultCode.SUCCESS.getCode().equals(this.code);
    }
}