package com.unicom.video_server.enums;

import lombok.Getter;

/**
 * 互联网+AI监管 时间据
 * 统一响应结果编码枚举类
 * @author caiguangzhou
 */
@Getter
public enum ApiResponseEnum {

    /**
     * 成功
     */
    SUCCESS("0000", "成功"),

    /**
     * 业务异常
     */
    BUSINESS_ERROR("0001", "业务异常"),

    /**
     * 缺少Authorization参数或令牌格式错误
     */
    AUTH_PARAM_ERROR("0002", "缺少Authorization参数或令牌格式错误"),

    /**
     * 令牌无效或已过期
     */
    TOKEN_INVALID("0003", "令牌无效或已过期"),

    /**
     * 申请授权接口调用频率过高
     */
    AUTH_RATE_LIMIT_EXCEEDED("0004", "申请授权接口调用频率过高"),

	/**
	 * 申请授权时，客户端认证失败
	 */
	CLIENT_AUTH_FAILED("0005", "申请授权时，客户端认证失败"),

	/**
	 * 解密错误
	 */
	DECRYPTION_ERROR("0006", "解密错误"),

	/**
	 * 系统内部错误
	 */
	INTERNAL_SERVER_ERROR("9999", "系统内部错误");

    /**
     * 响应码
     */
    private final String code;

    /**
     * 描述消息
     */
    private final String message;

    ApiResponseEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
