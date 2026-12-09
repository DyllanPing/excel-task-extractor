package com.unicom.video_server.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "eleme")
public class ElemeConfig {

    private String appKey;

    private String appSecret;

    private String supplyId;

    private String url;

    private String sandboxUrl;
}
