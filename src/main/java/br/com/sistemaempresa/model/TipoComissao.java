package br.com.sistemaempresa.model;

public enum TipoComissao {
    PERCENTUAL("Percentual"),
    FIXA("Fixa");

    private final String descricao;

    TipoComissao(String descricao) {
        this.descricao = descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
