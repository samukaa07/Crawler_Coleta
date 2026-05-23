package org.example.crawler_coleta.service;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lê o arquivo de entrada CSV e retorna a lista de URLs para processar.
 * Aceita arquivo com ou sem cabeçalho.
 */
@Service
public class CsvReaderService {

    private static final Logger log = LoggerFactory.getLogger(CsvReaderService.class);

    public List<String> lerUrls(String caminho) {
        List<String> urls = new ArrayList<>();

        File arquivo = new File(caminho);
        if (!arquivo.exists()) {
            log.error("Arquivo de entrada não encontrado: {}", caminho);
            return urls;
        }

        try (CSVReader reader = new CSVReader(
                new InputStreamReader(new FileInputStream(arquivo), StandardCharsets.UTF_8))) {

            String[] linha;
            boolean primeiraLinha = true;

            while ((linha = reader.readNext()) != null) {
                if (linha.length == 0 || linha[0].isBlank()) continue;

                String valor = linha[0].trim();

                // Pula cabeçalho se existir
                if (primeiraLinha) {
                    primeiraLinha = false;
                    if (valor.equalsIgnoreCase("url") || valor.equalsIgnoreCase("urls")
                            || !valor.startsWith("http")) {
                        continue;
                    }
                }

                if (valor.startsWith("http")) {
                    urls.add(valor);
                }
            }

        } catch (IOException | CsvValidationException e) {
            log.error("Erro ao ler arquivo CSV {}: {}", caminho, e.getMessage());
        }

        log.info("Total de URLs carregadas: {}", urls.size());
        return urls;
    }
}
