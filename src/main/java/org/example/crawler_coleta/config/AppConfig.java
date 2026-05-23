package org.example.crawler_coleta.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Configuração central da aplicação.
 * Define o pool de threads para execução paralela e habilita Spring Retry.
 */
@EnableRetry
@Configuration
public class AppConfig {

    private final CrawlerProperties props;

    public AppConfig(CrawlerProperties props) {
        this.props = props;
    }

    @Bean
    public ExecutorService crawlerExecutor() {
        return Executors.newFixedThreadPool(props.getThreads());
    }
}
