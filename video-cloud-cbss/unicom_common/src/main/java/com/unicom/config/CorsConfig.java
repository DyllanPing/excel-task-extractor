package com.unicom.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import java.util.Arrays;

/**
 * @author yangpeng
 * @version 创建时间：2020年8月5日 上午10:25:12
 * 类说明:解决跨域问题
 */
@Configuration
@MapperScan("com.unicom.mapper")
public class CorsConfig {

    @Value("${spring.cors.allowedOrigin}")
    private String allowedOrigin;

    private CorsConfiguration buildConfig() {

        CorsConfiguration corsConfiguration = new CorsConfiguration();
        // 允许任何域名使用
        corsConfiguration.setAllowedOrigins(Arrays.asList(allowedOrigin.split(",")));
        // 允许任何头
        corsConfiguration.addAllowedHeader("*");
        // 允许任何方法（post、get等）
        corsConfiguration.addAllowedMethod("*");

        //开启AXIOS session支持
        corsConfiguration.setAllowCredentials(true);

        return corsConfiguration;
    }


    @Bean
    public CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // 对接口配置跨域设置
        source.registerCorsConfiguration("/**", buildConfig());
        return new CorsFilter(source);
    }
}
