package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public class Reuniao implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final BigDecimal VALOR_FIXO = new BigDecimal("35.00");

    private int id;
    private int funcionarioId;
    private String nomePessoa;
    private String empresa;
    private String assunto;
    private String localOuLink;
    private LocalDate data;
    private LocalTime hora;
    private BigDecimal valorDono;
    private BigDecimal valorFuncionario;
    private boolean realizada;
    private boolean alertaCincoMinutosEnviado;

    public Reuniao(int id, int funcionarioId, String nomePessoa, String empresa, LocalDate data, LocalTime hora) {
        this.id = id;
        this.funcionarioId = funcionarioId;
        this.nomePessoa = nomePessoa;
        this.empresa = empresa;
        this.data = data;
        this.hora = hora;
        this.valorDono = VALOR_FIXO;
        this.valorFuncionario = VALOR_FIXO;
    }

    public int getId() {
        return id;
    }

    public int getFuncionarioId() {
        return funcionarioId;
    }

    public void setFuncionarioId(int funcionarioId) {
        this.funcionarioId = funcionarioId;
    }

    public String getNomePessoa() {
        return nomePessoa;
    }

    public void setNomePessoa(String nomePessoa) {
        this.nomePessoa = nomePessoa;
    }

    public String getEmpresa() {
        return empresa;
    }

    public void setEmpresa(String empresa) {
        this.empresa = empresa;
    }

    public String getAssunto() {
        if (assunto == null || assunto.isBlank()) {
            return "Reuniao comercial";
        }
        return assunto;
    }

    public void setAssunto(String assunto) {
        this.assunto = assunto;
    }

    public String getLocalOuLink() {
        if (localOuLink == null || localOuLink.isBlank()) {
            return "Nao informado";
        }
        return localOuLink;
    }

    public void setLocalOuLink(String localOuLink) {
        this.localOuLink = localOuLink;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public LocalTime getHora() {
        return hora;
    }

    public void setHora(LocalTime hora) {
        this.hora = hora;
    }

    public BigDecimal getValorDono() {
        return valorDono == null ? VALOR_FIXO : valorDono;
    }

    public void setValorDono(BigDecimal valorDono) {
        this.valorDono = valorDono;
    }

    public BigDecimal getValorFuncionario() {
        return valorFuncionario == null ? VALOR_FIXO : valorFuncionario;
    }

    public void setValorFuncionario(BigDecimal valorFuncionario) {
        this.valorFuncionario = valorFuncionario;
    }

    public boolean isRealizada() {
        return realizada;
    }

    public void setRealizada(boolean realizada) {
        this.realizada = realizada;
    }

    public boolean isAlertaCincoMinutosEnviado() {
        return alertaCincoMinutosEnviado;
    }

    public void setAlertaCincoMinutosEnviado(boolean alertaCincoMinutosEnviado) {
        this.alertaCincoMinutosEnviado = alertaCincoMinutosEnviado;
    }
}
