package com.unicom.video_server.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MCLZ API集成的配置属性
 */
@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "mclz.api")
public class MclzApiProperties {

    /**
     * MCLZ API的基础URL
     */
    private String baseUrl;

    /**
     * API认证的客户端ID
     */
    private String clientId;

    /**
     * API认证的客户端密钥
     */
    private String clientSecret;

    /**
     * 令牌过期时间（秒）（默认：30分钟）
     */
    private long tokenExpiresIn = 1800L;

	/**
	 * 推送数据时,默认的设备id
	 * <p>后续可能会有变动</p>
	 */
	private String deviceId = "43012105941187000002";
}
