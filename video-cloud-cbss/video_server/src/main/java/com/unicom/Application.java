package com.unicom;

import com.unicom.video_server.component.CanalClient;
import com.unicom.video_server.component.KafkaClient;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.annotation.Resource;

@EnableAsync
@MapperScan("com.unicom.**.mapper")
@EnableScheduling
@SpringBootApplication
public class Application implements CommandLineRunner {

    @Resource
    private CanalClient canalClient;

    @Resource
    private KafkaClient kafkaClient;

    public static void main(String[] args) {
        System.setProperty("spring.devtools.restart.enabled", "false");//禁用eclipse启动时的自动进入断点
        SpringApplication.run(Application.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        //canal 监听z
        canalClient.run();
        //kafka 监听
        kafkaClient.run();
    }
}
