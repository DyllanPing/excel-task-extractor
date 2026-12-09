package com.unicom.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Component;

/**
 * @auth yangmao
 * @date 2024/8/23 15:19
 * @description
 */

@Component
@PropertySource(value = "classpath:key.properties")
@Getter
@Schema
public class RSAConfig {
    @Value("${unicom.privateKey}")
    private String privateKey;

    @Value("${unicom.publicKey}")
    private String publicKey;
}
