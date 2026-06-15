package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.YearMonth;

public class MetaPessoal implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int funcionarioId;
    private YearMonth mes;
    private BigDecimal valorMeta;

    public MetaPessoal(int id, int funcionarioId, YearMonth mes, BigDecimal valorMeta) {
        this.id = id;
        this.funcionarioId = funcionarioId;
        this.mes = mes;
        this.valorMeta = valorMeta;
    }

    public int getId() {
        return id;
    }

    public int getFuncionarioId() {
        return funcionarioId;
    }

    public YearMonth getMes() {
        return mes;
    }

    public void setMes(YearMonth mes) {
        this.mes = mes;
    }

    public BigDecimal getValorMeta() {
        return valorMeta == null ? BigDecimal.ZERO : valorMeta;
    }

    public void setValorMeta(BigDecimal valorMeta) {
        this.valorMeta = valorMeta;
    }
}
