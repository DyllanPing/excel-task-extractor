package com.unicom.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableAsync
@Slf4j
public class ExecutorConfig {
    @Bean
    public Executor asyncServiceExecutor() {
        log.info("-------通知线程池初始化------------");
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        //配置核心线程数
        executor.setCorePoolSize(Runtime.getRuntime().availableProcessors());
        //配置最大线程数
        executor.setMaxPoolSize(Runtime.getRuntime().availableProcessors() * 2);
        //配置队列大小
        executor.setQueueCapacity(30);
        //配置线程池中的线程的名称前缀
        executor.setThreadNamePrefix("video-service-");

        // rejection-policy：当pool已经达到max size的时候，如何处理新任务
        // CALLER_RUNS：不在新线程中执行任务，而是有调用者所在的线程来执行
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        //执行初始化
        executor.initialize();
        return executor;
    }

    // 2. 新增日志专用线程池
    @Bean("logAsyncExecutor")
    public Executor logAsyncExecutor() {
        int cpuCores = Runtime.getRuntime().availableProcessors(); // 动态获取CPU核心数
        log.info("\n-------日志线程池初始化: 核心{} 最大{} 队列1000-------\n", cpuCores*2, cpuCores*4);
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(cpuCores * 2); // 核心线程数 = CPU核数×2
        executor.setMaxPoolSize(cpuCores * 4);  // 最大线程数 = CPU核数×4
        executor.setQueueCapacity(1000);        // 队列容量保持1000
        executor.setThreadNamePrefix("log-async-");
        executor.setKeepAliveSeconds(60);
        // CALLER_RUNS：不在新线程中执行任务，而是有调用者所在的线程来执行
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

}
