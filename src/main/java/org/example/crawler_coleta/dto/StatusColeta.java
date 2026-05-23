package org.example.crawler_coleta.dto;

/**
 * Status possíveis após tentativa de coleta de um produto.
 */
public enum StatusColeta {
    SUCESSO,
    NAO_ENCONTRADO,
    LOJA_INATIVA,
    URL_INVALIDA,
    TIMEOUT,
    HTTP_403,
    HTTP_404,
    HTTP_429,
    ERRO
}
