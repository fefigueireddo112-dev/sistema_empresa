package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Comissao;
import br.com.sistemaempresa.model.Contrato;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.Meta;
import br.com.sistemaempresa.model.Perfil;
import br.com.sistemaempresa.model.RankingItem;
import br.com.sistemaempresa.model.StatusContrato;
import br.com.sistemaempresa.model.TipoComissao;
import br.com.sistemaempresa.model.TipoMeta;
import br.com.sistemaempresa.model.TipoPlano;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

public class CommercialService {
    private final DatabaseService database;

    public CommercialService(DatabaseService database) {
        this.database = database;
    }

    public BigDecimal totalRevenue() {
        return activeContracts().stream().map(Contrato::getValorComercialTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal monthlyRevenue(YearMonth month) {
        return activeContracts().stream()
                .map(contrato -> revenueRecognizedInMonth(contrato, month))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public long activeClients() {
        return database.clientes().stream().filter(Cliente::isAtivo).count();
    }

    public long totalContracts() {
        return database.contratos().size();
    }

    public BigDecimal revenueByEmployee(int funcionarioId) {
        return activeContracts().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionarioId)
                .map(Contrato::getValorComercialTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal revenueByEmployeeInPeriod(int funcionarioId, LocalDate start, LocalDate end) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionarioId)
                .filter(contrato -> !contrato.getDataInicio().isBefore(start) && !contrato.getDataInicio().isAfter(end))
                .map(Contrato::getValorComercialTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public long contractsByEmployee(int funcionarioId) {
        return activeContracts().stream().filter(contrato -> contrato.getFuncionarioId() == funcionarioId).count();
    }

    public long contractsByEmployeeInPeriod(int funcionarioId, LocalDate start, LocalDate end) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionarioId)
                .filter(contrato -> !contrato.getDataInicio().isBefore(start) && !contrato.getDataInicio().isAfter(end))
                .count();
    }

    public Optional<Funcionario> topRevenueEmployee() {
        return database.funcionarios().stream()
                .filter(Funcionario::isAtivo)
                .max(Comparator.comparing(funcionario -> revenueByEmployee(funcionario.getId())));
    }

    public Optional<Funcionario> topContractsEmployee() {
        return database.funcionarios().stream()
                .filter(Funcionario::isAtivo)
                .max(Comparator.comparingLong(funcionario -> contractsByEmployee(funcionario.getId())));
    }

    public Optional<Meta> currentGoal(int funcionarioId) {
        LocalDate today = LocalDate.now();
        return database.metas().stream()
                .filter(meta -> meta.getFuncionarioId() == funcionarioId)
                .filter(meta -> !today.isBefore(meta.getDataInicio()) && !today.isAfter(meta.getDataFim()))
                .max(Comparator.comparing(Meta::getDataInicio));
    }

    public double goalPercent(int funcionarioId) {
        Optional<Meta> goal = currentGoal(funcionarioId);
        if (goal.isEmpty()) {
            return 0;
        }
        BigDecimal realized = goal.get().getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS
                ? BigDecimal.valueOf(contractsByEmployeeInPeriod(funcionarioId, goal.get().getDataInicio(), goal.get().getDataFim()))
                : revenueByEmployeeInPeriod(funcionarioId, goal.get().getDataInicio(), goal.get().getDataFim());
        if (goal.get().getValorMeta().compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        return realized.divide(goal.get().getValorMeta(), 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue();
    }

    public BigDecimal commissionForContract(Contrato contrato) {
        return activeCommission(contrato.getFuncionarioId(), contrato.getDataInicio())
                .map(comissao -> {
                    if (comissao.getTipoComissao() == TipoComissao.PERCENTUAL) {
                        return contrato.getValorComercialTotal()
                                .multiply(comissao.getValor())
                                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    }
                    return comissao.getValor();
                })
                .orElse(BigDecimal.ZERO);
    }

    public BigDecimal monthlyCommission(int funcionarioId, YearMonth month) {
        return contractsInMonth(month).stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionarioId)
                .map(this::commissionForContract)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal accumulatedCommission(int funcionarioId) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionarioId)
                .map(this::commissionForContract)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal annualCommission(int funcionarioId, Year year) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionarioId)
                .filter(contrato -> Year.from(contrato.getDataInicio()).equals(year))
                .map(this::commissionForContract)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalCommissionsPayable() {
        return database.contratos().stream().map(this::commissionForContract).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<RankingItem> ranking() {
        Map<Integer, BigDecimal> revenues = new HashMap<>();
        Map<Integer, Long> contractCounts = new HashMap<>();
        for (Contrato contrato : activeContracts()) {
            revenues.merge(contrato.getFuncionarioId(), contrato.getValorComercialTotal(), BigDecimal::add);
            contractCounts.merge(contrato.getFuncionarioId(), 1L, Long::sum);
        }
        Map<Integer, Double> goalPercents = new HashMap<>();
        database.funcionarios().stream()
                .filter(funcionario -> funcionario.isAtivo() && funcionario.getPerfil() == Perfil.FUNCIONARIO)
                .forEach(funcionario -> goalPercents.put(funcionario.getId(), goalPercent(funcionario.getId())));

        List<Funcionario> ordered = database.funcionarios().stream()
                .filter(funcionario -> funcionario.isAtivo() && funcionario.getPerfil() == Perfil.FUNCIONARIO)
                .sorted(Comparator
                        .comparing((Funcionario funcionario) -> revenues.getOrDefault(funcionario.getId(), BigDecimal.ZERO)).reversed()
                        .thenComparing(Comparator.comparingLong((Funcionario funcionario) -> contractCounts.getOrDefault(funcionario.getId(), 0L)).reversed())
                        .thenComparing(Comparator.comparingDouble((Funcionario funcionario) -> goalPercents.getOrDefault(funcionario.getId(), 0.0)).reversed()))
                .toList();

        return IntStream.range(0, ordered.size())
                .mapToObj(index -> new RankingItem(
                        index + 1,
                        ordered.get(index),
                        revenues.getOrDefault(ordered.get(index).getId(), BigDecimal.ZERO),
                        contractCounts.getOrDefault(ordered.get(index).getId(), 0L),
                        goalPercents.getOrDefault(ordered.get(index).getId(), 0.0)))
                .toList();
    }

    public Map<YearMonth, BigDecimal> monthlyRevenueSeries() {
        YearMonth current = YearMonth.now();
        return IntStream.rangeClosed(0, 11)
                .mapToObj(offset -> current.minusMonths(11 - offset))
                .collect(toMap(month -> month, this::monthlyRevenue, (a, b) -> a, java.util.LinkedHashMap::new));
    }

    public Map<Funcionario, BigDecimal> revenueByEmployeeMap() {
        return database.funcionarios().stream()
                .filter(funcionario -> funcionario.getPerfil() == Perfil.FUNCIONARIO)
                .collect(toMap(funcionario -> funcionario, funcionario -> revenueByEmployee(funcionario.getId()),
                        (a, b) -> a, java.util.LinkedHashMap::new));
    }

    public Map<TipoPlano, Long> planDistribution() {
        return activeContracts().stream().collect(groupingBy(Contrato::getPlano, counting()));
    }

    public List<Contrato> expiringContracts() {
        LocalDate today = LocalDate.now();
        return database.contratos().stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO)
                .filter(contrato -> {
                    long days = java.time.temporal.ChronoUnit.DAYS.between(today, contrato.getDataFim());
                    return days >= 0 && days <= 30;
                })
                .sorted(Comparator.comparing(Contrato::getDataFim))
                .toList();
    }

    public List<Contrato> activeContracts() {
        return database.contratos().stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO || contrato.getStatus() == StatusContrato.RENOVADO)
                .toList();
    }

    public List<Contrato> contractsInMonth(YearMonth month) {
        return database.contratos().stream()
                .filter(contrato -> YearMonth.from(contrato.getDataInicio()).equals(month))
                .toList();
    }

    private BigDecimal revenueRecognizedInMonth(Contrato contrato, YearMonth month) {
        BigDecimal revenue = BigDecimal.ZERO;
        YearMonth start = YearMonth.from(contrato.getDataInicio());
        YearMonth end = YearMonth.from(contrato.getDataFim());
        if (!month.isBefore(start) && !month.isAfter(end)) {
            revenue = revenue.add(contrato.getValorMensal());
        }
        if (start.equals(month)) {
            revenue = revenue.add(contrato.getValorUnico());
        }
        return revenue;
    }

    private Optional<Comissao> activeCommission(int funcionarioId, LocalDate date) {
        return database.comissoes().stream()
                .filter(comissao -> comissao.getFuncionarioId() == funcionarioId)
                .filter(comissao -> !date.isBefore(comissao.getDataInicio()))
                .filter(comissao -> comissao.getDataTermino() == null || !date.isAfter(comissao.getDataTermino()))
                .max(Comparator.comparing(Comissao::getDataInicio));
    }
}
