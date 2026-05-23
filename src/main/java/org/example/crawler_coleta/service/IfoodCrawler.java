package org.example.crawler_coleta.service;

import org.example.crawler_coleta.config.CrawlerProperties;
import org.example.crawler_coleta.dto.ProdutoDto;
import org.example.crawler_coleta.dto.StatusColeta;
import org.example.crawler_coleta.parser.IfoodParser;
import org.example.crawler_coleta.util.UrlParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.SocketTimeoutException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Coleta os dados de um único produto do iFood com retry manual e backoff exponencial.
 */
@Service
public class IfoodCrawler {

    private static final Logger log = LoggerFactory.getLogger(IfoodCrawler.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    private final IfoodParser        parser;
    private final CrawlerProperties  props;

    public IfoodCrawler(IfoodParser parser, CrawlerProperties props) {
        this.parser = parser;
        this.props  = props;
    }

    /**
     * Coleta os dados da URL informada. Nunca lança exceção — sempre retorna um DTO preenchido.
     */
    public ProdutoDto coletar(String url) {
        long inicio = System.currentTimeMillis();

        String merchantId = UrlParser.extrairMerchantId(url);
        String itemId     = UrlParser.extrairItemId(url);
        String cidade     = UrlParser.extrairCidadeEstado(url);

        ProdutoDto base = ProdutoDto.builder()
            .urlOriginal(url)
            .merchantId(merchantId)
            .itemId(itemId)
            .cidadeEstado(cidade)
            .nomeLoja(UrlParser.extrairNomeLoja(url))
            .dataHoraColeta(LocalDateTime.now().format(FORMATTER))
            .build();

        if (merchantId == null || itemId == null) {
            return base.toBuilder()
                .status(StatusColeta.URL_INVALIDA)
                .mensagemErro("Não foi possível extrair merchantId ou itemId da URL")
                .tempoColetaMs(System.currentTimeMillis() - inicio)
                .build();
        }

        int     maxTentativas = props.getRetry().getMaxAttempts();
        long    espera        = props.getRetry().getBackoffMs();
        double  multiplicador = props.getRetry().getMultiplier();
        Exception ultimoErro  = null;

        for (int tentativa = 1; tentativa <= maxTentativas; tentativa++) {
            try {
                ProdutoDto resultado = buscarPagina(url, itemId, base, inicio);
                return resultado;

            } catch (SocketTimeoutException e) {
                ultimoErro = e;
                log.warn("[retry {}/{}] Timeout em {}", tentativa, maxTentativas, url);
            } catch (org.jsoup.HttpStatusException e) {
                if (e.getStatusCode() == 429) {
                    log.warn("[retry {}/{}] HTTP 429 (rate limit) para {}", tentativa, maxTentativas, url);
                    ultimoErro = e;
                } else if (e.getStatusCode() == 403) {
                    log.warn("HTTP 403 para {}", url);
                    return base.toBuilder()
                        .status(StatusColeta.HTTP_403)
                        .mensagemErro("Acesso bloqueado (HTTP 403)")
                        .tempoColetaMs(System.currentTimeMillis() - inicio)
                        .build();
                } else if (e.getStatusCode() == 404) {
                    return base.toBuilder()
                        .status(StatusColeta.HTTP_404)
                        .mensagemErro("Página não encontrada (HTTP 404)")
                        .tempoColetaMs(System.currentTimeMillis() - inicio)
                        .build();
                } else {
                    ultimoErro = e;
                    log.warn("[retry {}/{}] HTTP {} para {}", tentativa, maxTentativas, e.getStatusCode(), url);
                }
            } catch (Exception e) {
                ultimoErro = e;
                log.warn("[retry {}/{}] Erro inesperado para {}: {}", tentativa, maxTentativas, url, e.getMessage());
            }

            if (tentativa < maxTentativas) {
                aguardar(espera);
                espera = (long) (espera * multiplicador);
            }
        }

        String mensagem = ultimoErro != null ? ultimoErro.getMessage() : "Falha após " + maxTentativas + " tentativas";
        StatusColeta status = (ultimoErro instanceof SocketTimeoutException)
            ? StatusColeta.TIMEOUT : StatusColeta.ERRO;

        return base.toBuilder()
            .status(status)
            .mensagemErro(mensagem)
            .tempoColetaMs(System.currentTimeMillis() - inicio)
            .build();
    }

    // -----------------------------------------------------------------------
    //  Internos
    // -----------------------------------------------------------------------

    private ProdutoDto buscarPagina(String url, String itemId, ProdutoDto base, long inicio)
            throws Exception {

        Document doc = Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "pt-BR,pt;q=0.9")
            .header("Cache-Control", "no-cache")
            .timeout(props.getTimeoutMs())
            .get();

        ProdutoDto.Builder builder = base.toBuilder()
            .dataHoraColeta(LocalDateTime.now().format(FORMATTER));

        parser.extrair(doc, url, itemId, builder);

        ProdutoDto produto = builder.build();

        if (produto.getNomeProduto() == null || produto.getNomeProduto().isBlank()) {
            String titulo = doc.title().toLowerCase();
            if (titulo.contains("desativada") || titulo.contains("inativa")) {
                return produto.toBuilder()
                    .status(StatusColeta.LOJA_INATIVA)
                    .mensagemErro("Loja desativada ou inativa")
                    .tempoColetaMs(System.currentTimeMillis() - inicio)
                    .build();
            }
            return produto.toBuilder()
                .status(StatusColeta.NAO_ENCONTRADO)
                .mensagemErro("Produto não encontrado na página")
                .tempoColetaMs(System.currentTimeMillis() - inicio)
                .build();
        }

        return produto.toBuilder()
            .status(StatusColeta.SUCESSO)
            .tempoColetaMs(System.currentTimeMillis() - inicio)
            .build();
    }

    private void aguardar(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
