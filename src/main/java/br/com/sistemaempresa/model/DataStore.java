package br.com.sistemaempresa.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class DataStore implements Serializable {
    private static final long serialVersionUID = 1L;

    private int nextId = 1;
    private ArrayList<Funcionario> funcionarios = new ArrayList<>();
    private ArrayList<Cliente> clientes = new ArrayList<>();
    private ArrayList<Contrato> contratos = new ArrayList<>();
    private ArrayList<Meta> metas = new ArrayList<>();
    private ArrayList<MetaPessoal> metasPessoais = new ArrayList<>();
    private ArrayList<Comissao> comissoes = new ArrayList<>();
    private ArrayList<Historico> historicos = new ArrayList<>();
    private ArrayList<Notificacao> notificacoes = new ArrayList<>();
    private ArrayList<Reuniao> reunioes = new ArrayList<>();

    public int nextId() {
        return nextId++;
    }

    public void ensureNextIdAtLeast(int value) {
        if (nextId < value) {
            nextId = value;
        }
    }

    public List<Funcionario> getFuncionarios() {
        if (funcionarios == null) {
            funcionarios = new ArrayList<>();
        }
        return funcionarios;
    }

    public List<Cliente> getClientes() {
        if (clientes == null) {
            clientes = new ArrayList<>();
        }
        return clientes;
    }

    public List<Contrato> getContratos() {
        if (contratos == null) {
            contratos = new ArrayList<>();
        }
        return contratos;
    }

    public List<Meta> getMetas() {
        if (metas == null) {
            metas = new ArrayList<>();
        }
        return metas;
    }

    public List<MetaPessoal> getMetasPessoais() {
        if (metasPessoais == null) {
            metasPessoais = new ArrayList<>();
        }
        return metasPessoais;
    }

    public List<Comissao> getComissoes() {
        if (comissoes == null) {
            comissoes = new ArrayList<>();
        }
        return comissoes;
    }

    public List<Historico> getHistoricos() {
        if (historicos == null) {
            historicos = new ArrayList<>();
        }
        return historicos;
    }

    public List<Notificacao> getNotificacoes() {
        if (notificacoes == null) {
            notificacoes = new ArrayList<>();
        }
        return notificacoes;
    }

    public List<Reuniao> getReunioes() {
        if (reunioes == null) {
            reunioes = new ArrayList<>();
        }
        return reunioes;
    }
}
