package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Contrato;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.Meta;
import br.com.sistemaempresa.model.StatusContrato;
import br.com.sistemaempresa.model.TipoMeta;

import java.math.BigDecimal;
import java.time.Year;
import java.time.YearMonth;
import java.util.Optional;

public class DashboardService {
    private final DatabaseService database;
    private final CommercialService commercial;
    private final ClienteService clienteService;
    private final ContratoService contratoService;

    public DashboardService(DatabaseService database, CommercialService commercial,
                            ClienteService clienteService, ContratoService contratoService) {
        this.database = database;
        this.commercial = commercial;
        this.clienteService = clienteService;
        this.contratoService = contratoService;
    }

    public long totalFuncionarios() {
        return database.funcionarios().stream().filter(Funcionario::isAtivo).count();
    }

    public long totalClientes() {
        return database.clientes().stream().filter(Cliente::isAtivo).count();
    }

    public long totalContratosAtivos() {
        return database.contratos().stream().filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO).count();
    }

    public long totalContratosVencidos() {
        return database.contratos().stream().filter(contrato -> contrato.getStatus() == StatusContrato.VENCIDO).count();
    }

    public BigDecimal faturamentoAnual() {
        return database.contratos().stream()
                .filter(contrato -> Year.from(contrato.getDataInicio()).equals(Year.now()))
                .map(Contrato::getValorComercialTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public long clientesDoFuncionario(Funcionario funcionario) {
        return clienteService.visibleClients(funcionario).size();
    }

    public long contratosAtivosDoFuncionario(Funcionario funcionario) {
        return contratoService.visibleContracts(funcionario).stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO)
                .count();
    }

    public long contratosVencidosDoFuncionario(Funcionario funcionario) {
        return contratoService.visibleContracts(funcionario).stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.VENCIDO)
                .count();
    }

    public long contratosRenovadosDoFuncionario(Funcionario funcionario) {
        return contratoService.visibleContracts(funcionario).stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.RENOVADO)
                .count();
    }

    public BigDecimal valorVendido(Funcionario funcionario) {
        return commercial.revenueByEmployee(funcionario.getId());
    }

    public BigDecimal valorAlcancadoMeta(Funcionario funcionario) {
        Optional<Meta> meta = commercial.currentGoal(funcionario.getId());
        if (meta.isEmpty()) {
            return BigDecimal.ZERO;
        }
        if (meta.get().getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS) {
            return BigDecimal.valueOf(commercial.contractsByEmployeeInPeriod(
                    funcionario.getId(),
                    meta.get().getDataInicio(),
                    meta.get().getDataFim()));
        }
        return commercial.revenueByEmployeeInPeriod(funcionario.getId(), meta.get().getDataInicio(), meta.get().getDataFim());
    }

    public BigDecimal valorRestanteMeta(Funcionario funcionario) {
        Optional<Meta> meta = commercial.currentGoal(funcionario.getId());
        if (meta.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal remaining = meta.get().getValorMeta().subtract(valorAlcancadoMeta(funcionario));
        return remaining.max(BigDecimal.ZERO);
    }

    public BigDecimal comissaoMes(Funcionario funcionario) {
        return commercial.monthlyCommission(funcionario.getId(), YearMonth.now());
    }

    public BigDecimal comissaoAno(Funcionario funcionario) {
        return commercial.annualCommission(funcionario.getId(), Year.now());
    }

    public BigDecimal comissaoPrevista(Funcionario funcionario) {
        return commercial.accumulatedCommission(funcionario.getId());
    }
}
