package org.example.crawler_coleta.dto;

/**
 * DTO com os dados coletados de um produto do iFood.
 * Usa builder pattern manual para não depender de annotation processing do Lombok.
 */
public class ProdutoDto {

    private String       urlOriginal;
    private String       merchantId;
    private String       itemId;
    private String       nomeProduto;
    private String       descricao;
    private String       imageUrl;
    private Double       precoNormal;
    private Double       precoPromocional;
    private String       nomeLoja;
    private String       cidadeEstado;
    private StatusColeta status;
    private String       mensagemErro;
    private String       dataHoraColeta;
    private long         tempoColetaMs;

    // -----------------------------------------------------------------------
    //  Getters / Setters
    // -----------------------------------------------------------------------

    public String       getUrlOriginal()        { return urlOriginal; }
    public void         setUrlOriginal(String v) { this.urlOriginal = v; }

    public String       getMerchantId()          { return merchantId; }
    public void         setMerchantId(String v)  { this.merchantId = v; }

    public String       getItemId()              { return itemId; }
    public void         setItemId(String v)      { this.itemId = v; }

    public String       getNomeProduto()          { return nomeProduto; }
    public void         setNomeProduto(String v)  { this.nomeProduto = v; }

    public String       getDescricao()            { return descricao; }
    public void         setDescricao(String v)    { this.descricao = v; }

    public String       getImageUrl()             { return imageUrl; }
    public void         setImageUrl(String v)     { this.imageUrl = v; }

    public Double       getPrecoNormal()          { return precoNormal; }
    public void         setPrecoNormal(Double v)  { this.precoNormal = v; }

    public Double       getPrecoPromocional()         { return precoPromocional; }
    public void         setPrecoPromocional(Double v) { this.precoPromocional = v; }

    public String       getNomeLoja()             { return nomeLoja; }
    public void         setNomeLoja(String v)     { this.nomeLoja = v; }

    public String       getCidadeEstado()         { return cidadeEstado; }
    public void         setCidadeEstado(String v) { this.cidadeEstado = v; }

    public StatusColeta getStatus()               { return status; }
    public void         setStatus(StatusColeta v) { this.status = v; }

    public String       getMensagemErro()         { return mensagemErro; }
    public void         setMensagemErro(String v) { this.mensagemErro = v; }

    public String       getDataHoraColeta()          { return dataHoraColeta; }
    public void         setDataHoraColeta(String v)  { this.dataHoraColeta = v; }

    public long         getTempoColetaMs()         { return tempoColetaMs; }
    public void         setTempoColetaMs(long v)   { this.tempoColetaMs = v; }

    // -----------------------------------------------------------------------
    //  Builder
    // -----------------------------------------------------------------------

    public static Builder builder() { return new Builder(); }

    /** Cria um builder inicializado com os valores deste objeto (equivalente ao @Builder toBuilder). */
    public Builder toBuilder() {
        Builder b = new Builder();
        b.urlOriginal      = this.urlOriginal;
        b.merchantId       = this.merchantId;
        b.itemId           = this.itemId;
        b.nomeProduto      = this.nomeProduto;
        b.descricao        = this.descricao;
        b.imageUrl         = this.imageUrl;
        b.precoNormal      = this.precoNormal;
        b.precoPromocional = this.precoPromocional;
        b.nomeLoja         = this.nomeLoja;
        b.cidadeEstado     = this.cidadeEstado;
        b.status           = this.status;
        b.mensagemErro     = this.mensagemErro;
        b.dataHoraColeta   = this.dataHoraColeta;
        b.tempoColetaMs    = this.tempoColetaMs;
        return b;
    }

    public static final class Builder {
        private String       urlOriginal;
        private String       merchantId;
        private String       itemId;
        private String       nomeProduto;
        private String       descricao;
        private String       imageUrl;
        private Double       precoNormal;
        private Double       precoPromocional;
        private String       nomeLoja;
        private String       cidadeEstado;
        private StatusColeta status;
        private String       mensagemErro;
        private String       dataHoraColeta;
        private long         tempoColetaMs;

        public Builder urlOriginal(String v)       { this.urlOriginal = v;      return this; }
        public Builder merchantId(String v)        { this.merchantId = v;       return this; }
        public Builder itemId(String v)            { this.itemId = v;           return this; }
        public Builder nomeProduto(String v)       { this.nomeProduto = v;      return this; }
        public Builder descricao(String v)         { this.descricao = v;        return this; }
        public Builder imageUrl(String v)          { this.imageUrl = v;         return this; }
        public Builder precoNormal(Double v)       { this.precoNormal = v;      return this; }
        public Builder precoPromocional(Double v)  { this.precoPromocional = v; return this; }
        public Builder nomeLoja(String v)          { this.nomeLoja = v;         return this; }
        public Builder cidadeEstado(String v)      { this.cidadeEstado = v;     return this; }
        public Builder status(StatusColeta v)      { this.status = v;           return this; }
        public Builder mensagemErro(String v)      { this.mensagemErro = v;     return this; }
        public Builder dataHoraColeta(String v)    { this.dataHoraColeta = v;   return this; }
        public Builder tempoColetaMs(long v)       { this.tempoColetaMs = v;    return this; }

        public ProdutoDto build() {
            ProdutoDto p       = new ProdutoDto();
            p.urlOriginal      = this.urlOriginal;
            p.merchantId       = this.merchantId;
            p.itemId           = this.itemId;
            p.nomeProduto      = this.nomeProduto;
            p.descricao        = this.descricao;
            p.imageUrl         = this.imageUrl;
            p.precoNormal      = this.precoNormal;
            p.precoPromocional = this.precoPromocional;
            p.nomeLoja         = this.nomeLoja;
            p.cidadeEstado     = this.cidadeEstado;
            p.status           = this.status;
            p.mensagemErro     = this.mensagemErro;
            p.dataHoraColeta   = this.dataHoraColeta;
            p.tempoColetaMs    = this.tempoColetaMs;
            return p;
        }
    }
}
