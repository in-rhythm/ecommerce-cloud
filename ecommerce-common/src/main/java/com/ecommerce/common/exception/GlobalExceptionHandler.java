package com.ecommerce.common.exception;

import com.ecommerce.common.enums.ResultCode;
import com.ecommerce.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全局异常处理器
 *
 * @RestControllerAdvice = @ControllerAdvice + @ResponseBody
 * 作用：拦截所有 Controller 抛出的异常，统一处理返回格式
 *
 * 处理顺序：Spring 会根据异常类型匹配最具体的处理器
 * - BusinessException → handleBusinessException
 * - MethodArgumentNotValidException → handleValidationException
 * - 其他所有 Exception → handleException
 *
 * @author ecommerce
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常
     *
     * 触发场景：
     * - 用户名已存在
     * - 商品不存在
     * - 库存不足
     * 等主动抛出的 BusinessException
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return Result.failure(e.getCode(), e.getMessage());
    }

    /**
     * 处理参数校验异常
     *
     * 触发场景：
     * - @Valid 注解检测到字段不满足校验规则
     * - 比如 username 为空、password 长度不够等
     *
     * 处理逻辑：
     * 从 MethodArgumentNotValidException 中提取所有字段错误
     * 拼接成 "字段名: 错误信息" 的格式返回
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        // 提取所有字段校验失败的信息
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));

        log.warn("参数校验失败: {}", message);
        return Result.failure(ResultCode.PARAM_VALID_ERROR.getCode(), message);
    }

    /**
     * 处理未知异常（兜底）
     *
     * 触发场景：
     * - 空指针异常
     * - 数据库连接异常
     * - 其他未预料的异常
     *
     * 注意：不要把异常堆栈返回给前端，有安全风险
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常: ", e);
        return Result.failure(ResultCode.INTERNAL_ERROR);
    }
}