package com.unicom.video_server.dto;

import lombok.Data;

/**
 * API认证响应DTO类
 */
@Data
public class AuthTokenResp {

	/**
	 * 过期时间(单位:秒)
	 */
	private Long expiresIn;

    /**
     * 访问令牌
     */
    private String accessToken;
}
