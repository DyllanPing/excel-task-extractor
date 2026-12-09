package com.unicom.video_server.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

@Slf4j
@Configuration
public class RedisConfig {

    @Bean
    public LettuceConnectionFactory redisConnectionFactory(
            @Value("${spring.redis.host}") String host,
            @Value("${spring.redis.port}") int port,
            @Value("${spring.redis.username:#{null}}") String username,
            @Value("${spring.redis.password}") String password) {

        RedisURI.Builder redisUriBuilder = RedisURI.builder()
                .withHost(host)
                .withPort(port);

        if (username != null && !username.trim().isEmpty()) {
            redisUriBuilder.withAuthentication(username, password);
        } else {
            redisUriBuilder.withPassword(password);
        }

        RedisURI redisURI = redisUriBuilder.build();

        LettuceConnectionFactory connectionFactory = new LettuceConnectionFactory(host, port) {
            @Override
            protected AbstractRedisClient createClient() {
                return RedisClient.create(redisURI);
            }
        };
        return connectionFactory;
    }
}
