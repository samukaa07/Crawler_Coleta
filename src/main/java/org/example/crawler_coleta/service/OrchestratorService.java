package org.example.crawler_coleta.service;

import org.example.crawler_coleta.config.CrawlerProperties;
import org.example.crawler_coleta.dto.ProdutoDto;
import org.example.crawler_coleta.dto.StatusColeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Orquestra a coleta completa: lê as URLs, processa em paralelo e salva o resultado.
 * Usa ExecutorService para concorrência configurável.
 */
@Service
public class OrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(OrchestratorService.class);

    private final CrawlerProperties props;
    private final CsvReaderService  csvReader;
    private final CsvWriterService  csvWriter;
    private final IfoodCrawler      crawler;
    private final ExecutorService   executor;

    public OrchestratorService(CrawlerProperties props,
                                CsvReaderService csvReader,
                                CsvWriterService csvWriter,
                                IfoodCrawler crawler,
                                ExecutorService executor) {
        this.props     = props;
        this.csvReader = csvReader;
        this.csvWriter = csvWriter;
        this.crawler   = crawler;
        this.executor  = executor;
    }

    public void executar() {
        long tempoTotal = System.currentTimeMillis();

        List<String> urls = csvReader.lerUrls(props.getInputFile());
        if (urls.isEmpty()) {
            log.warn("Nenhuma URL encontrada em: {}", props.getInputFile());
            return;
        }

        int total = urls.size();
        log.info("=== Iniciando coleta de {} URLs | {} threads ===", total, props.getThreads());

        List<ProdutoDto> resultados  = new ArrayList<>(total);
        AtomicInteger    processados = new AtomicInteger(0);
        AtomicInteger    sucessos    = new AtomicInteger(0);
        AtomicInteger    falhas      = new AtomicInteger(0);

        // Submete todas as tarefas ao pool de threads
        List<Future<ProdutoDto>> futures = new ArrayList<>(total);
        for (String url : urls) {
            futures.add(executor.submit(() -> crawler.coletar(url)));
        }

        // Coleta resultados na ordem original
        for (int i = 0; i < futures.size(); i++) {
            int num = i + 1;
            String url = urls.get(i);
            try {
                ProdutoDto produto = futures.get(i).get();
                resultados.add(produto);

                int n = processados.incrementAndGet();
                if (produto.getStatus() == StatusColeta.SUCESSO) {
                    sucessos.incrementAndGet();
                    log.info("[{}/{}] OK | {} | {} | R$ {}",
                        n, total,
                        produto.getNomeProduto(),
                        produto.getNomeLoja() != null ? produto.getNomeLoja() : "-",
                        produto.getPrecoNormal() != null
                            ? String.format("%.2f", produto.getPrecoNormal()) : "n/d");
                } else {
                    falhas.incrementAndGet();
                    log.warn("[{}/{}] {} — {}",
                        n, total, produto.getStatus(), produto.getMensagemErro());
                }

                // Checkpoint a cada 100 itens
                if (n % 100 == 0) {
                    csvWriter.salvar(new ArrayList<>(resultados), props.getOutputFile());
                    log.info("[checkpoint] {} registros salvos", n);
                }

            } catch (Exception e) {
                processados.incrementAndGet();
                falhas.incrementAndGet();
                log.error("[{}/{}] Erro inesperado para {}: {}", num, total, url, e.getMessage());
                resultados.add(ProdutoDto.builder()
                    .urlOriginal(url)
                    .status(StatusColeta.ERRO)
                    .mensagemErro(e.getMessage())
                    .build());
            }
        }

        // Salva resultado final
        csvWriter.salvar(resultados, props.getOutputFile());

        long segundos  = (System.currentTimeMillis() - tempoTotal) / 1000;
        double taxa    = total > 0 ? (sucessos.get() * 100.0 / total) : 0;

        log.info("========================================");
        log.info("         RESUMO FINAL DA COLETA         ");
        log.info("========================================");
        log.info("Total de URLs     : {}", total);
        log.info("Sucessos          : {}", sucessos.get());
        log.info("Falhas/Nao achado : {}", falhas.get());
        log.info("Taxa de sucesso   : {}%", String.format("%.1f", taxa));
        log.info("Tempo total       : {}s", segundos);
        log.info("Arquivo de saida  : {}", props.getOutputFile());
        log.info("========================================");
    }
}
