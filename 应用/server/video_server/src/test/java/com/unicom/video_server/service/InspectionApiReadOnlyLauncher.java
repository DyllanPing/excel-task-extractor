package com.unicom.video_server.service;

import com.unicom.Application;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.config.TaskManagementConfigUtils;

/** GET-only acceptance service; scheduled jobs disabled, normal login writes allowed. */
public class InspectionApiReadOnlyLauncher {
    public static void main(String[] args) {
        System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication app = new SpringApplication(Application.class);
        app.addInitializers((ConfigurableApplicationContext context) ->
                context.addBeanFactoryPostProcessor(factory -> {
                    BeanDefinitionRegistry registry = (BeanDefinitionRegistry) factory;
                    if (registry.containsBeanDefinition(TaskManagementConfigUtils.SCHEDULED_ANNOTATION_PROCESSOR_BEAN_NAME)) {
                        registry.removeBeanDefinition(TaskManagementConfigUtils.SCHEDULED_ANNOTATION_PROCESSOR_BEAN_NAME);
                    }
                }));
        app.run("--server.address=127.0.0.1", "--server.port=" + (args.length == 1 ? args[0] : "9900"),
                "--spring.datasource.druid.connection-init-sqls[0]=SET SESSION block_encryption_mode = 'aes-256-ecb'",
                "--spring.datasource.druid.connection-init-sqls[1]=SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci",
                "--mybatis-plus.configuration.log-impl=org.apache.ibatis.logging.nologging.NoLoggingImpl",
                "--canal.enabled=false", "--kafka.enabled=false");
    }
}
