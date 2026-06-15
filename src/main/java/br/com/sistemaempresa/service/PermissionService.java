package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Perfil;
import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Contrato;
import br.com.sistemaempresa.model.Funcionario;

public class PermissionService {
    public boolean canManageCommercialRules(Perfil perfil) {
        return perfil == Perfil.ADMINISTRADOR;
    }

    public boolean canExportReports(Perfil perfil) {
        return perfil == Perfil.ADMINISTRADOR;
    }

    public boolean canRenewContracts(Perfil perfil) {
        return perfil == Perfil.ADMINISTRADOR || perfil == Perfil.FUNCIONARIO;
    }

    public boolean canManageEmployees(Perfil perfil) {
        return perfil == Perfil.ADMINISTRADOR;
    }

    public boolean canManageClients(Perfil perfil) {
        return perfil == Perfil.ADMINISTRADOR || perfil == Perfil.FUNCIONARIO;
    }

    public boolean canManageContracts(Perfil perfil) {
        return perfil == Perfil.ADMINISTRADOR || perfil == Perfil.FUNCIONARIO;
    }

    public boolean canManageMeetings(Perfil perfil) {
        return perfil == Perfil.ADMINISTRADOR || perfil == Perfil.FUNCIONARIO;
    }

    public boolean canViewClient(Funcionario usuario, Cliente cliente) {
        return usuario != null && cliente != null
                && (usuario.getPerfil() == Perfil.ADMINISTRADOR || cliente.getFuncionarioId() == usuario.getId());
    }

    public boolean canEditClient(Funcionario usuario, Cliente cliente) {
        return usuario != null && cliente != null
                && (usuario.getPerfil() == Perfil.ADMINISTRADOR || cliente.getFuncionarioId() == usuario.getId());
    }

    public boolean canViewContract(Funcionario usuario, Contrato contrato) {
        return usuario != null && contrato != null
                && (usuario.getPerfil() == Perfil.ADMINISTRADOR || contrato.getFuncionarioId() == usuario.getId());
    }

    public boolean canEditContract(Funcionario usuario, Contrato contrato) {
        return usuario != null && contrato != null
                && (usuario.getPerfil() == Perfil.ADMINISTRADOR || contrato.getFuncionarioId() == usuario.getId());
    }
}
