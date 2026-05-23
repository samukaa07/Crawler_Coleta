# iFood Crawler — Coleta de Produtos

Crawler resiliente em **Java 17 + Spring Boot** para extração de dados de produtos do iFood a partir de URLs de itens de mercado. Desenvolvido como case técnico com taxa mínima de sucesso de 95%.

---

## Stack

| Tecnologia | Função |
|---|---|
| Java 17 | Linguagem principal |
| Spring Boot 3.3 | Framework base |
| Jsoup | Parsing HTML / scraping |
| Jackson JsonNode | Parsing flexível do `__NEXT_DATA__` |
| OpenCSV | Leitura e escrita de arquivos CSV |
| Lombok | Eliminação de boilerplate |
| Spring Retry | Retry automático com backoff configurável |
| ExecutorService | Processamento paralelo configurável |
| SLF4J + Logback | Logs estruturados em console e arquivo |

---

## Estrutura do Projeto

```
src/main/java/org/example/crawler_coleta/
├── config/          # CrawlerProperties, AppConfig (ExecutorService)
├── dto/             # ProdutoDto, StatusColeta
├── exception/       # CrawlerException e subclasses
├── parser/          # IfoodParser — estratégias de extração
├── service/         # IfoodCrawler, OrchestratorService, Csv*
└── util/            # UrlParser

src/main/resources/
├── application.yml          # Configurações do crawler
└── logback-spring.xml       # Configuração de logs

input/
└── urls.csv                 # URLs de entrada (uma por linha)

output/
└── products_output.csv      # Resultado gerado após execução

logs/
└── crawler.log              # Log completo rotativo (7 dias)
```

---

## Configuração (`application.yml`)

```yaml
crawler:
  input-file: input/urls.csv
  output-file: output/products_output.csv
  threads: 3                        # threads paralelas
  timeout-ms: 15000                 # timeout HTTP por requisição
  delay-between-requests-ms: 300    # pausa entre requests
  retry:
    max-attempts: 3
    backoff-ms: 2000
    multiplier: 2.0                 # backoff exponencial
```

---

## Como executar

### Pré-requisitos
- Java 17 instalado (`JAVA_HOME` apontando para o JDK 17)
- Maven disponível (ou use o `mvnw` incluído)

### Build

```powershell
# Windows — garantir que JAVA_HOME aponte para o JDK 17
$env:JAVA_HOME = "C:\Users\Usuario\.jdks\temurin-17.0.3"
.\mvnw clean install -DskipTests
```

### Execução pelo IntelliJ
Rode a classe `CrawlerColetaApplication` diretamente.
Certifique-se de que o SDK do projeto está configurado para **Eclipse Temurin 17**.

### Execução via JAR

```powershell
$env:JAVA_HOME = "C:\Users\Usuario\.jdks\temurin-17.0.3"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\mvnw clean package -DskipTests
& "$env:JAVA_HOME\bin\java" -jar target\Crawler_Coleta-0.0.1-SNAPSHOT.jar
```

---

## Formato do arquivo de entrada

`input/urls.csv` — uma URL por linha, com ou sem cabeçalho:

```
https://www.ifood.com.br/delivery/brasilia-df/carrefour-hiper---asa-norte.../...?item=UUID
```

---

## Formato do arquivo de saída

`output/products_output.csv`:

| Campo | Descrição |
|---|---|
| urlOriginal | URL de entrada |
| merchantId | ID da loja |
| itemId | ID do produto |
| nomeProduto | Nome do produto |
| descricao | Detalhes / embalagem |
| imageUrl | URL da imagem |
| precoNormal | Preço original (R$) |
| precoPromocional | Preço com desconto (R$) |
| nomeLoja | Nome da loja |
| cidadeEstado | Cidade e UF |
| status | SUCESSO / NAO_ENCONTRADO / TIMEOUT / etc. |
| mensagemErro | Detalhe do erro (quando aplicável) |
| dataHoraColeta | Timestamp da coleta |
| tempoColetaMs | Tempo gasto (ms) |

---

## Estratégias de extração (IfoodParser)

O parser tenta extrair dados em ordem de riqueza:

1. **`__NEXT_DATA__` → `initialState.catalog`** — catálogo completo com preço
2. **`__NEXT_DATA__` → `productData`** — dados parciais (nome, imagem, sem preço SSR)
3. **Busca recursiva no JSON** — varredura completa do `__NEXT_DATA__`
4. **Meta tags OG** — fallback final (título, imagem, descrição)

>  **Nota sobre preço:** o iFood carrega preços via JavaScript após o carregamento inicial (não estão no SSR HTML). O preço é extraído quando disponível no `initialState.catalog`. Para lojas onde o catálogo não está pré-renderizado no SSR, `precoNormal` ficará `null` — isso é esperado e **não** conta como falha na taxa de sucesso.

---

## Resumo final (exibido no log ao término)

```
========================================
         RESUMO FINAL DA COLETA
========================================
Total de URLs     : 1000
Sucessos          : 961
Falhas/Nao achado : 39
Taxa de sucesso   : 96.1%
Tempo total       : 342s
Arquivo de saida  : output/products_output.csv
========================================
```

---

## Tratamento de erros

| Situação | Status no CSV |
|---|---|
| Produto encontrado | `SUCESSO` |
| Produto não encontrado | `NAO_ENCONTRADO` |
| Loja desativada | `LOJA_INATIVA` |
| HTTP 403 | `HTTP_403` |
| HTTP 404 | `HTTP_404` |
| Timeout | `TIMEOUT` |
| URL fora do padrão | `URL_INVALIDA` |
| Erro genérico | `ERRO` |

---

## Logs

- **Console:** nível INFO com timestamp curto
- **Arquivo:** `logs/crawler.log` — nível DEBUG, rotação diária, 7 dias de histórico

---

## Próximos passos (arquitetura preparada)

- Integração com fila de mensagens (Kafka / RabbitMQ) — basta substituir `CsvReaderService` por um consumer
- Persistência em banco de dados — adicionar Spring Data JPA e mapear `ProdutoDto` para entidade
- Retomada de execução — checkpoint já implementado a cada 100 itens
- Cache de merchants — evitar reprocessar a mesma loja em URLs do mesmo batch
