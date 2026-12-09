package com.unicom.video_server.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Data
public class KafkaConfig {

    @Value("${kafka.enabled}")
    private boolean enabled;

    @Value("${kafka.topic}")
    private String topic;

    @Value("${kafka.producer.username}")
    private String producerUsername;

    @Value("${kafka.producer.password}")
    private String producerPassword;

    @Value("${kafka.producer.servers}")
    private String producerServers;

    @Value("${kafka.consumer.username}")
    private String consumerUsername;

    @Value("${kafka.consumer.password}")
    private String consumerPassword;

    @Value("${kafka.consumer.group}")
    private String consumerGroup;

    @Value("${kafka.consumer.servers}")
    private String consumerServers;
}
