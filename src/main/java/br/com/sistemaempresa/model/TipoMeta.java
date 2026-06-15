package br.com.sistemaempresa.model;

public enum TipoMeta {
    FATURAMENTO_MENSAL("Meta mensal de faturamento"),
    FATURAMENTO_TRIMESTRAL("Meta trimestral de faturamento"),
    FATURAMENTO_ANUAL("Meta anual de faturamento"),
    CONTRATOS_FECHADOS("Meta por quantidade de contratos fechados");

    private final String descricao;

    TipoMeta(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
