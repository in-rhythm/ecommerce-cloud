package com.ecommerce.common.enums;

/**
 * 响应状态码枚举
 *
 * 阿里规范：
 * - 枚举类名以 Code/Enum 结尾
 * - 枚举值全大写，下划线分隔
 * - 必须包含 code 和 message 两个字段
 *
 * @author ecommerce
 */
public enum ResultCode {

    /* ==================== 成功状态 ==================== */
    SUCCESS(200, "操作成功"),

    /* ==================== 客户端错误 4xx ==================== */
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权，请先登录"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),
    PARAM_VALID_ERROR(422, "参数校验失败"),

    /* ==================== 服务端错误 5xx ==================== */
    INTERNAL_ERROR(500, "服务器内部错误"),
    SERVICE_UNAVAILABLE(503, "服务暂时不可用"),

    /* ==================== 业务错误码 1xxx ==================== */
    USER_NOT_EXIST(1001, "用户不存在"),
    USERNAME_EXIST(1002, "用户名已存在"),
    PASSWORD_ERROR(1003, "密码错误"),
    USER_NOT_LOGIN(1004, "用户未登录或Token已过期"),

    /* ==================== 业务错误码 2xxx ==================== */
    PRODUCT_NOT_EXIST(2001, "商品不存在"),
    STOCK_INSUFFICIENT(2002, "库存不足"),
    STOCK_DEDUCT_FAILED(2003, "库存扣减失败，请重试"),

    /* ==================== 业务错误码 3xxx ==================== */
    ORDER_NOT_EXIST(3001, "订单不存在"),
    ORDER_CREATE_FAILED(3002, "订单创建失败");

    /** 状态码 */
    private final Integer code;

    /** 状态描述 */
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}