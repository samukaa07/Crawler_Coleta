package org.example.crawler_coleta;

import org.example.crawler_coleta.service.OrchestratorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties
public class CrawlerColetaApplication implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CrawlerColetaApplication.class);

    private final OrchestratorService orchestratorService;

    public CrawlerColetaApplication(OrchestratorService orchestratorService) {
        this.orchestratorService = orchestratorService;
    }

    public static void main(String[] args) {
        SpringApplication.run(CrawlerColetaApplication.class, args);
    }

    @Override
    public void run(String... args) {
        log.info("Iniciando Crawler iFood...");
        orchestratorService.executar();
    }
}
