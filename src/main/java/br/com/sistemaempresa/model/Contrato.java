package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

public class Contrato implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int clienteId;
    private int funcionarioId;
    private TipoPlano plano;
    private BigDecimal valor;
    private BigDecimal valorMensal;
    private BigDecimal valorUnico;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private String observacoes;
    private StatusContrato status;

    public Contrato(int id, int clienteId, int funcionarioId, TipoPlano plano, BigDecimal valor,
                    LocalDate dataInicio, LocalDate dataFim, StatusContrato status) {
        this(id, clienteId, funcionarioId, plano, valor, dataInicio, dataFim, "", status);
    }

    public Contrato(int id, int clienteId, int funcionarioId, TipoPlano plano, BigDecimal valor,
                    LocalDate dataInicio, LocalDate dataFim, String observacoes, StatusContrato status) {
        this.id = id;
        this.clienteId = clienteId;
        this.funcionarioId = funcionarioId;
        this.plano = plano;
        this.valor = valor;
        this.valorMensal = BigDecimal.ZERO;
        this.valorUnico = valor == null ? BigDecimal.ZERO : valor;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.observacoes = observacoes;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public int getClienteId() {
        return clienteId;
    }

    public int getFuncionarioId() {
        return funcionarioId;
    }

    public TipoPlano getPlano() {
        return plano;
    }

    public void setPlano(TipoPlano plano) {
        this.plano = plano;
    }

    public BigDecimal getValor() {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public BigDecimal getValorMensal() {
        return valorMensal == null ? BigDecimal.ZERO : valorMensal;
    }

    public void setValorMensal(BigDecimal valorMensal) {
        this.valorMensal = valorMensal;
        recalculateValor();
    }

    public BigDecimal getValorUnico() {
        return valorUnico == null ? BigDecimal.ZERO : valorUnico;
    }

    public void setValorUnico(BigDecimal valorUnico) {
        this.valorUnico = valorUnico;
        recalculateValor();
    }

    public boolean hasMonthlyValue() {
        return getValorMensal().compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean hasOneTimeValue() {
        return getValorUnico().compareTo(BigDecimal.ZERO) > 0;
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
        recalculateValor();
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public StatusContrato getStatus() {
        return status;
    }

    public void setStatus(StatusContrato status) {
        this.status = status;
    }

    public int getContractMonths() {
        if (dataInicio == null || dataFim == null || dataFim.isBefore(dataInicio)) {
            return 0;
        }
        long months = java.time.temporal.ChronoUnit.MONTHS.between(
                dataInicio.withDayOfMonth(1),
                dataFim.withDayOfMonth(1));
        return (int) Math.max(1, months + 1);
    }

    public BigDecimal getValorComercialTotal() {
        return getValorUnico().add(getValorMensal().multiply(BigDecimal.valueOf(getContractMonths())));
    }

    public String getTipoCobrancaResumo() {
        if (hasMonthlyValue() && hasOneTimeValue()) {
            return "Mensal + unico";
        }
        if (hasMonthlyValue()) {
            return "Mensal";
        }
        if (hasOneTimeValue()) {
            return "Unico";
        }
        return "Nao informado";
    }

    public void recalculateValor() {
        this.valor = getValorComercialTotal();
    }
}
