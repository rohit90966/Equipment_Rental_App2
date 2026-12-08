package com.farm.equipmentRental.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Async executor configuration.
 * The "loggingExecutor" is a bounded pool used exclusively for async operational-event
 * database writes, isolated from the main Spring MVC thread pool.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "loggingExecutor")
    public Executor loggingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("op-event-");
        executor.setRejectedExecutionHandler((r, ex) -> {
            // When the queue is full, silently discard the logging task
            // rather than blocking the caller or crashing the application.
        });
        executor.initialize();
        return executor;
    }
}
