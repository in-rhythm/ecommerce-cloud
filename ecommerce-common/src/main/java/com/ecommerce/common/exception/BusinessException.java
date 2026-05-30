package com.ecommerce.common.exception;

import com.ecommerce.common.enums.ResultCode;
import lombok.Getter;

/**
 * 业务异常
 *
 * 阿里规范：
 * - 异常类以 Exception 结尾
 * - 继承 RuntimeException（运行时异常，不需要显式捕获）
 * - 构造方法提供多种重载，方便不同场景使用
 * - 必须包含错误码字段
 *
 * 使用场景：
 * - Service 层遇到业务逻辑错误时抛出
 * - 由 GlobalExceptionHandler 统一捕获处理
 * - 禁止在 Controller 层直接 try-catch 此异常
 *
 * @author ecommerce
 */
@Getter
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 错误码 */
    private final Integer code;

    /**
     * 使用 ResultCode 构造
     */
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    /**
     * 使用 ResultCode + 自定义消息
     */
    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    /**
     * 自定义错误码 + 消息
     */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 自定义消息（默认错误码500）
     */
    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.INTERNAL_ERROR.getCode();
    }
}