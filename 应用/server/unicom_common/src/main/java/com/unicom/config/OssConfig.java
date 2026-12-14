package com.unicom.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Data
public class OssConfig {

    @Value("${unicom.oss.region}")
    private String region;
    @Value("${unicom.oss.endPoint}")
    private String endPoint;
    @Value("${unicom.oss.accessKey}")
    private String accessKey;
    @Value("${unicom.oss.keySecret}")
    private String keySecret;
    @Value("${unicom.oss.bucketName}")
    private String bucketName;
    @Value("${unicom.oss.internal}")
    private boolean internal;
}
