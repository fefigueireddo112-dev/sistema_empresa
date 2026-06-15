package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Contrato;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.StatusContrato;
import br.com.sistemaempresa.model.TipoPlano;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class ContratoService {
    private final DatabaseService database;
    private final PermissionService permissions;

    public ContratoService(DatabaseService database, PermissionService permissions) {
        this.database = database;
        this.permissions = permissions;
    }

    public List<Contrato> visibleContracts(Funcionario usuario) {
        if (usuario == null) {
            return List.of();
        }
        return database.contratos().stream()
                .filter(contrato -> permissions.canViewContract(usuario, contrato))
                .sorted(Comparator.comparing(Contrato::getDataFim))
                .toList();
    }

    public Contrato createContract(Funcionario usuario, Cliente cliente, TipoPlano plano, BigDecimal valorMensal, BigDecimal valorUnico,
                                   LocalDate inicio, LocalDate vencimento, String observacoes) {
        if (!permissions.canEditClient(usuario, cliente)) {
            throw new IllegalArgumentException("Usuario sem permissao para cadastrar contrato neste cliente.");
        }
        validateContract(plano, valorMensal, valorUnico, inicio, vencimento);
        Contrato contrato = new Contrato(database.nextId(), cliente.getId(), cliente.getFuncionarioId(), plano, BigDecimal.ZERO,
                inicio, vencimento, observacoes == null ? "" : observacoes.trim(), StatusContrato.ATIVO);
        contrato.setValorMensal(valueOrZero(valorMensal));
        contrato.setValorUnico(valueOrZero(valorUnico));
        database.addContrato(contrato, usuario.getId());
        return contrato;
    }

    public void updateContract(Funcionario usuario, Contrato contrato, TipoPlano plano, BigDecimal valorMensal, BigDecimal valorUnico,
                               LocalDate inicio, LocalDate vencimento, String observacoes) {
        if (!permissions.canEditContract(usuario, contrato)) {
            throw new IllegalArgumentException("Usuario sem permissao para editar este contrato.");
        }
        validateContract(plano, valorMensal, valorUnico, inicio, vencimento);
        contrato.setPlano(plano);
        contrato.setDataInicio(inicio);
        contrato.setDataFim(vencimento);
        contrato.setValorMensal(valueOrZero(valorMensal));
        contrato.setValorUnico(valueOrZero(valorUnico));
        contrato.setObservacoes(observacoes == null ? "" : observacoes.trim());
        database.addHistorico(usuario.getId(), "Contrato editado: #" + contrato.getId());
        database.save();
    }

    public void renewContract(Funcionario usuario, Contrato contrato) {
        if (!permissions.canEditContract(usuario, contrato)) {
            throw new IllegalArgumentException("Usuario sem permissao para renovar este contrato.");
        }
        database.renewContract(contrato, usuario.getId());
    }

    public List<Contrato> expiringContracts(Funcionario usuario) {
        LocalDate today = LocalDate.now();
        return visibleContracts(usuario).stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO)
                .filter(contrato -> {
                    long days = java.time.temporal.ChronoUnit.DAYS.between(today, contrato.getDataFim());
                    return days >= 0 && days <= 30;
                })
                .toList();
    }

    private void validateContract(TipoPlano plano, BigDecimal valorMensal, BigDecimal valorUnico, LocalDate inicio, LocalDate vencimento) {
        if (plano == null || inicio == null || vencimento == null) {
            throw new IllegalArgumentException("Plano, valor, inicio e vencimento sao obrigatorios.");
        }
        BigDecimal monthly = DomainValidator.requireNonNegative(valorMensal, "Valor mensal");
        BigDecimal oneTime = DomainValidator.requireNonNegative(valorUnico, "Valor unico");
        if (monthly.compareTo(BigDecimal.ZERO) == 0 && oneTime.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("Informe um valor mensal, um valor unico ou ambos.");
        }
        if (vencimento.isBefore(inicio)) {
            throw new IllegalArgumentException("Vencimento nao pode ser anterior ao inicio.");
        }
    }

    private BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
