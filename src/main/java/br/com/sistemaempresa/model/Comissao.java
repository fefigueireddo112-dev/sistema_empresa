package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

public class Comissao implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int funcionarioId;
    private TipoComissao tipoComissao;
    private BigDecimal valor;
    private LocalDate dataInicio;
    private LocalDate dataTermino;

    public Comissao(int id, int funcionarioId, TipoComissao tipoComissao, BigDecimal valor, LocalDate dataInicio, LocalDate dataTermino) {
        this.id = id;
        this.funcionarioId = funcionarioId;
        this.tipoComissao = tipoComissao;
        this.valor = valor;
        this.dataInicio = dataInicio;
        this.dataTermino = dataTermino;
    }

    public int getId() {
        return id;
    }

    public int getFuncionarioId() {
        return funcionarioId;
    }

    public TipoComissao getTipoComissao() {
        return tipoComissao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public LocalDate getDataTermino() {
        return dataTermino;
    }
}
