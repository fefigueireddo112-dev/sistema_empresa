package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Historico implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int usuarioId;
    private String descricao;
    private LocalDateTime dataHora;

    public Historico(int id, int usuarioId, String descricao, LocalDateTime dataHora) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.descricao = descricao;
        this.dataHora = dataHora;
    }

    public int getId() {
        return id;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public String getDescricao() {
        return descricao;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }
}
