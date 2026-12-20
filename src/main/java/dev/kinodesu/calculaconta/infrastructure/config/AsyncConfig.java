package dev.kinodesu.calculaconta.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Executor dedicado às requisições assíncronas (chamadas JDBC bloqueantes).
 * Evita o ForkJoinPool comum, que tem ~1 thread em máquinas com 1-2 CPUs.
 */
@Configuration
public class AsyncConfig {

    public static final String API_EXECUTOR = "apiExecutor";

    @Bean(name = API_EXECUTOR)
    public ThreadPoolTaskExecutor apiExecutor(
            @Value("${app.async.core-size:8}") int coreSize,
            @Value("${app.async.max-size:16}") int maxSize,
            @Value("${app.async.queue-capacity:200}") int queueCapacity
    ) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("api-");
        executor.setCorePoolSize(coreSize);
        executor.setMaxPoolSize(maxSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        return executor;
    }
}
