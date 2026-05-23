package org.example.crawler_coleta.util;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Utilitário para extrair as informações relevantes de uma URL do iFood.
 *
 * Exemplo de URL:
 * https://www.ifood.com.br/delivery/sao-paulo-sp/carrefour-hiper---giovani-gronchi-vila-andrade/26dc0387-2264-4566-9f53-0d8b3bdbd994?item=04264723-a92c-4066-999b-cf7e5b219e92
 */
public class UrlParser {

    /**
     * Extrai o UUID do merchant (loja) a partir da URL.
     */
    public static String extrairMerchantId(String url) {
        try {
            URI uri = new URI(url);
            String path = uri.getPath(); // /delivery/cidade/loja/uuid
            String[] partes = path.split("/");
            // O UUID fica na última parte do path
            return partes[partes.length - 1];
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Extrai o UUID do item (produto) a partir do query param 'item'.
     */
    public static String extrairItemId(String url) {
        try {
            URI uri = new URI(url);
            String query = uri.getQuery(); // item=uuid
            if (query != null && query.startsWith("item=")) {
                return query.replace("item=", "").trim();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Extrai a cidade/estado a partir do path da URL.
     * Ex: /delivery/sao-paulo-sp/... -> "sao-paulo-sp"
     */
    public static String extrairCidadeEstado(String url) {
        try {
            URI uri = new URI(url);
            String[] partes = uri.getPath().split("/");
            if (partes.length >= 3) {
                return partes[2]; // delivery/{cidade}/...
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Extrai o slug do nome da loja a partir do path.
     * Ex: /delivery/sao-paulo-sp/carrefour-hiper---giovani-gronchi-vila-andrade/uuid
     */
    public static String extrairNomeLoja(String url) {
        try {
            URI uri = new URI(url);
            String[] partes = uri.getPath().split("/");
            if (partes.length >= 4) {
                return partes[3].replace("---", " - ").replace("-", " ");
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
