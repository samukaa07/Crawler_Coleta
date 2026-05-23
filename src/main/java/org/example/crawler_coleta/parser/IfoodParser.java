package org.example.crawler_coleta.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.crawler_coleta.dto.ProdutoDto;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;

/**
 * Parser dedicado para extrair dados de produto das páginas do iFood.
 *
 * Hierarquia de estratégias (da mais rica para a mais simples):
 *   1. __NEXT_DATA__ → initialState.catalog  (nome + preço)
 *   2. __NEXT_DATA__ → productData           (nome + imagem, sem preço SSR)
 *   3. Meta tags OG                          (nome básico)
 */
@Component
public class IfoodParser {

    private static final Logger log = LoggerFactory.getLogger(IfoodParser.class);

    private final ObjectMapper mapper = new ObjectMapper();

    // -----------------------------------------------------------------------
    //  Entrada principal
    // -----------------------------------------------------------------------

    /**
     * Tenta extrair dados do produto a partir do HTML já parseado pelo Jsoup.
     * Preenche o DTO com tudo que conseguir, sem lançar exceção.
     */
    public void extrair(Document doc, String url, String itemId, ProdutoDto.Builder builder) {
        // Estratégia 1 e 2: __NEXT_DATA__
        Element scriptEl = doc.selectFirst("script#__NEXT_DATA__");
        if (scriptEl != null) {
            try {
                JsonNode root = mapper.readTree(scriptEl.html());
                if (tentarExtrairDoNextData(root, itemId, builder)) {
                    return;
                }
            } catch (Exception e) {
                log.debug("Falha ao parsear __NEXT_DATA__ para {}: {}", url, e.getMessage());
            }
        }

        // Estratégia 3: meta OG
        extrairMetaOg(doc, builder);
    }

    // -----------------------------------------------------------------------
    //  Estratégia 1/2 — __NEXT_DATA__
    // -----------------------------------------------------------------------

    private boolean tentarExtrairDoNextData(JsonNode root, String itemId, ProdutoDto.Builder builder) {
        JsonNode props = safe(root, "props");

        // Tenta várias rotas até o estado inicial do Next.js
        JsonNode initialState = firstNonNull(
            safe(props, "pageProps", "initialState"),
            safe(props, "initialState")
        );

        // --- Rota 1: initialState.catalog (catálogo completo com preços) ---
        if (initialState != null) {
            JsonNode catalog = safe(initialState, "catalog");
            if (catalog != null && itemId != null) {
                JsonNode item = buscarItemPorId(catalog, itemId);
                if (item != null) {
                    preencherComItem(item, builder);
                    // Tenta nome da loja do merchant
                    JsonNode merchant = safe(initialState, "merchant");
                    if (merchant != null) {
                        String nomeLoja = texto(merchant, "name");
                        if (nomeLoja != null) builder.nomeLoja(nomeLoja);
                    }
                    log.debug("Dados extraídos via initialState.catalog | item={}", itemId);
                    return true;
                }
            }
        }

        // --- Rota 2: productData (SSR parcial — nome sim, preço não) ---
        JsonNode pageProps = safe(props, "pageProps");
        JsonNode productData = firstNonNull(
            safe(pageProps, "productData"),
            safe(initialState, "page", "data", "pageProps", "productData")
        );

        if (productData != null && !productData.isNull()) {
            String nome = texto(productData, "description");
            if (nome == null) nome = texto(productData, "name");
            if (nome != null) {
                builder.nomeProduto(nome);
                String detalhes = texto(productData, "details");
                if (detalhes != null) builder.descricao(detalhes);
                String logoUrl = texto(productData, "logoUrl");
                if (logoUrl != null && !logoUrl.startsWith("http")) {
                    logoUrl = "https://static.ifood-static.com.br/image/upload/t_thumbnail/logosgde/" + logoUrl;
                }
                if (logoUrl != null) builder.imageUrl(logoUrl);
                String nomeLoja = texto(productData, "merchantName");
                if (nomeLoja != null) builder.nomeLoja(nomeLoja);
                log.debug("Dados extraídos via productData (sem preço SSR) | item={}", itemId);
                return true;
            }
        }

        // --- Rota 3: busca ampla no JSON todo ---
        if (itemId != null) {
            JsonNode found = buscarItemPorId(root, itemId);
            if (found != null) {
                preencherComItem(found, builder);
                log.debug("Dados extraídos via busca ampla no NEXT_DATA | item={}", itemId);
                return true;
            }
        }

        return false;
    }

    // -----------------------------------------------------------------------
    //  Estratégia 3 — Meta tags OG
    // -----------------------------------------------------------------------

    private void extrairMetaOg(Document doc, ProdutoDto.Builder builder) {
        String ogTitle = doc.select("meta[property=og:title]").attr("content");
        String ogDesc  = doc.select("meta[property=og:description]").attr("content");
        String ogImage = doc.select("meta[property=og:image]").attr("content");
        String title   = doc.title();

        if (ogTitle != null && !ogTitle.isBlank()) {
            builder.nomeProduto(ogTitle.trim());
            if (ogDesc != null && !ogDesc.isBlank()) builder.descricao(ogDesc.trim());
            if (ogImage != null && !ogImage.isBlank()) builder.imageUrl(ogImage.trim());

            // "Produto | Nome da Loja | iFood" — extrai nome da loja do título
            if (title.contains("|")) {
                String[] parts = title.split("\\|");
                if (parts.length >= 2) {
                    String possiveLoja = parts[parts.length >= 3 ? parts.length - 2 : 1].trim();
                    if (!possiveLoja.equalsIgnoreCase("ifood")) {
                        builder.nomeLoja(possiveLoja);
                    }
                }
            }
            log.debug("Dados extraídos via meta OG (sem preço)");
        }
    }

    // -----------------------------------------------------------------------
    //  Busca recursiva por item no JSON
    // -----------------------------------------------------------------------

    /**
     * Percorre o JSON recursivamente procurando um objeto que tenha id == itemId.
     * Prioriza nós de catálogo (catalog, categories, itens, items).
     */
    private JsonNode buscarItemPorId(JsonNode node, String itemId) {
        if (node == null || node.isNull() || node.isMissingNode()) return null;

        if (node.isObject()) {
            String id  = texto(node, "id");
            String ext = texto(node, "externalCode");
            String cod = texto(node, "code");
            if (itemId.equals(id) || itemId.equals(ext) || itemId.equals(cod)) {
                // Só vale se tiver dados de produto (nome ou preço)
                if (temDadosDeProduto(node)) return node;
            }

            // Percorre campos conhecidos primeiro (mais rápido)
            for (String campo : new String[]{"catalog", "categories", "category",
                                              "itens", "items", "item", "product",
                                              "sku", "details", "subItems"}) {
                JsonNode filho = node.path(campo);
                if (!filho.isMissingNode()) {
                    JsonNode res = buscarItemPorId(filho, itemId);
                    if (res != null) return res;
                }
            }

            // Recursão geral
            for (Iterator<Map.Entry<String, JsonNode>> it = node.fields(); it.hasNext(); ) {
                JsonNode res = buscarItemPorId(it.next().getValue(), itemId);
                if (res != null) return res;
            }
        }

        if (node.isArray()) {
            for (JsonNode el : node) {
                JsonNode res = buscarItemPorId(el, itemId);
                if (res != null) return res;
            }
        }

        return null;
    }

    private boolean temDadosDeProduto(JsonNode node) {
        return node.has("description") || node.has("name") || node.has("unitPrice")
            || node.has("unitMinPrice") || node.has("originalUnitPrice");
    }

    // -----------------------------------------------------------------------
    //  Preenchimento do DTO a partir de um nó de item
    // -----------------------------------------------------------------------

    private void preencherComItem(JsonNode item, ProdutoDto.Builder builder) {
        // Nome
        String nome = firstNonNullTexto(item, "description", "name", "title");
        if (nome != null) builder.nomeProduto(nome);

        // Descrição
        String desc = firstNonNullTexto(item, "details", "shortDescription", "subtitle");
        if (desc != null) builder.descricao(desc);

        // Imagem
        String img = firstNonNullTexto(item, "logoUrl", "imageUrl", "image");
        if (img != null) {
            if (!img.startsWith("http")) {
                img = "https://static.ifood-static.com.br/image/upload/t_thumbnail/logosgde/" + img;
            }
            builder.imageUrl(img);
        }

        // Preço normal (centavos ou reais — iFood usa centavos, divide por 100)
        Double precoNormal = primeiroPreco(item,
            "originalUnitPrice", "unitPrice", "unitMinPrice", "price");
        if (precoNormal != null) builder.precoNormal(normalizar(precoNormal));

        // Preço com desconto
        Double precoPromo = primeiroPreco(item,
            "discountedUnitPrice", "promotionalPrice", "salePrice", "minPrice");
        if (precoPromo != null) builder.precoPromocional(normalizar(precoPromo));
    }

    /**
     * iFood armazena preços em centavos (inteiro) OU em reais (double).
     * Quando o valor é >= 100 e inteiro, provavelmente está em centavos.
     */
    private double normalizar(double valor) {
        if (valor >= 100 && valor == Math.floor(valor)) {
            return valor / 100.0;
        }
        return valor;
    }

    // -----------------------------------------------------------------------
    //  Helpers
    // -----------------------------------------------------------------------

    private JsonNode safe(JsonNode node, String... caminhos) {
        if (node == null) return null;
        JsonNode atual = node;
        for (String c : caminhos) {
            if (atual == null || atual.isMissingNode() || atual.isNull()) return null;
            atual = atual.path(c);
        }
        return (atual == null || atual.isMissingNode() || atual.isNull()) ? null : atual;
    }

    private String texto(JsonNode node, String campo) {
        if (node == null) return null;
        JsonNode n = node.path(campo);
        return (!n.isMissingNode() && !n.isNull() && n.isTextual() && !n.asText().isBlank())
            ? n.asText().trim() : null;
    }

    private String firstNonNullTexto(JsonNode node, String... campos) {
        for (String c : campos) {
            String v = texto(node, c);
            if (v != null) return v;
        }
        return null;
    }

    private Double primeiroPreco(JsonNode node, String... campos) {
        for (String c : campos) {
            JsonNode n = node.path(c);
            if (!n.isMissingNode() && !n.isNull() && n.isNumber() && n.asDouble() > 0) {
                return n.asDouble();
            }
        }
        return null;
    }

    @SafeVarargs
    private <T> T firstNonNull(T... vals) {
        for (T v : vals) if (v != null) return v;
        return null;
    }
}
