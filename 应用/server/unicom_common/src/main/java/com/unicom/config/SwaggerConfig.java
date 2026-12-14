package com.unicom.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.oas.annotations.EnableOpenApi;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;

/**
 * Created by henChamps on 2020/8/31.
 */
@Configuration
@EnableOpenApi
public class SwaggerConfig{
    @Bean
    public Docket docket1() {
        return new Docket(DocumentationType.OAS_30)
                .pathMapping("/")
                .groupName("系统模块")
                .apiInfo(apiInfo())
                .select()
                .apis(RequestHandlerSelectors.basePackage("com.unicom.role_right_shiro.controller"))
                .paths(PathSelectors.any())
                .build();
    }

    @Bean
    public Docket docket2() {
        return new Docket(DocumentationType.OAS_30)
                .pathMapping("/")
                .groupName("功能模块")
                .apiInfo(apiInfo())
                .select()
                .apis(RequestHandlerSelectors.basePackage("com.unicom.video_server.controller"))
                .paths(PathSelectors.any())
                .build();
    }

    private ApiInfo apiInfo() {
        return new ApiInfoBuilder()
                .title("AI视界")
                .description("AI视界接口文档")
                .version("V1.0.1")
                .build();
    }
}
