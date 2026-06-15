package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

public class Meta implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int funcionarioId;
    private TipoMeta tipoMeta;
    private BigDecimal valorMeta;
    private LocalDate dataInicio;
    private LocalDate dataFim;

    public Meta(int id, int funcionarioId, TipoMeta tipoMeta, BigDecimal valorMeta, LocalDate dataInicio, LocalDate dataFim) {
        this.id = id;
        this.funcionarioId = funcionarioId;
        this.tipoMeta = tipoMeta;
        this.valorMeta = valorMeta;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
    }

    public int getId() {
        return id;
    }

    public int getFuncionarioId() {
        return funcionarioId;
    }

    public TipoMeta getTipoMeta() {
        return tipoMeta;
    }

    public void setTipoMeta(TipoMeta tipoMeta) {
        this.tipoMeta = tipoMeta;
    }

    public BigDecimal getValorMeta() {
        return valorMeta;
    }

    public void setValorMeta(BigDecimal valorMeta) {
        this.valorMeta = valorMeta;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }
}
