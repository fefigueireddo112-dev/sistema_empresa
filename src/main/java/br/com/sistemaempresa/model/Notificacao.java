package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Notificacao implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int usuarioId;
    private String mensagem;
    private boolean lida;
    private LocalDateTime dataCriacao;

    public Notificacao(int id, int usuarioId, String mensagem, boolean lida, LocalDateTime dataCriacao) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.mensagem = mensagem;
        this.lida = lida;
        this.dataCriacao = dataCriacao;
    }

    public int getId() {
        return id;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public String getMensagem() {
        return mensagem;
    }

    public boolean isLida() {
        return lida;
    }

    public void setLida(boolean lida) {
        this.lida = lida;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }
}
