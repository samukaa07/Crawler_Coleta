package org.example.crawler_coleta.service;

import com.opencsv.CSVWriter;
import org.example.crawler_coleta.dto.ProdutoDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Gera o arquivo CSV de saída com os produtos coletados.
 * Cria o diretório de saída se necessário.
 */
@Service
public class CsvWriterService {

    private static final Logger log = LoggerFactory.getLogger(CsvWriterService.class);

    private static final String[] CABECALHO = {
        "url_original", "merchant_id", "item_id",
        "nome_produto", "descricao", "image_url",
        "preco_normal", "preco_promocional",
        "nome_loja", "cidade_estado",
        "status", "mensagem_erro", "data_hora_coleta", "tempo_ms"
    };

    public void salvar(List<ProdutoDto> produtos, String caminho) {
        File arquivo = new File(caminho);
        arquivo.getParentFile().mkdirs();

        try (CSVWriter writer = new CSVWriter(
                new OutputStreamWriter(new FileOutputStream(arquivo), StandardCharsets.UTF_8))) {

            writer.writeNext(CABECALHO);

            for (ProdutoDto p : produtos) {
                writer.writeNext(toLinhaCSV(p));
            }

            log.info("CSV salvo em: {} ({} registros)", caminho, produtos.size());

        } catch (IOException e) {
            log.error("Erro ao salvar CSV em {}: {}", caminho, e.getMessage());
        }
    }

    private String[] toLinhaCSV(ProdutoDto p) {
        return new String[]{
            nvl(p.getUrlOriginal()),
            nvl(p.getMerchantId()),
            nvl(p.getItemId()),
            nvl(p.getNomeProduto()),
            nvl(p.getDescricao()),
            nvl(p.getImageUrl()),
            p.getPrecoNormal()      != null ? String.format("%.2f", p.getPrecoNormal())      : "",
            p.getPrecoPromocional() != null ? String.format("%.2f", p.getPrecoPromocional()) : "",
            nvl(p.getNomeLoja()),
            nvl(p.getCidadeEstado()),
            p.getStatus() != null ? p.getStatus().name() : "",
            nvl(p.getMensagemErro()),
            nvl(p.getDataHoraColeta()),
            String.valueOf(p.getTempoColetaMs())
        };
    }

    private String nvl(String valor) {
        return valor != null ? valor : "";
    }
}
