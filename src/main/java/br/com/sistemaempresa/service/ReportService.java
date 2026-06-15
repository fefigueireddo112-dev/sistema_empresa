package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Contrato;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.RankingItem;
import br.com.sistemaempresa.model.StatusContrato;
import br.com.sistemaempresa.model.TipoPlano;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class ReportService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DatabaseService database;
    private final CommercialService commercialService;

    public ReportService(DatabaseService database, CommercialService commercialService) {
        this.database = database;
        this.commercialService = commercialService;
    }

    public String employeeReport(Funcionario funcionario, LocalDate start, LocalDate end) {
        long clientes = database.clientes().stream().filter(cliente -> cliente.getFuncionarioId() == funcionario.getId()).count();
        List<Contrato> contratos = filteredContracts(start, end, Optional.of(funcionario), Optional.empty(), Optional.empty(), Optional.empty());
        BigDecimal valor = contratos.stream().map(Contrato::getValorComercialTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal comissao = contratos.stream().map(commercialService::commissionForContract).reduce(BigDecimal.ZERO, BigDecimal::add);

        return """
                RELATORIO DE FUNCIONARIO
                Funcionario: %s
                Periodo: %s ate %s
                Clientes cadastrados: %d
                Contratos fechados: %d
                Valor vendido: %s
                Comissao gerada: %s
                Meta atingida: %.1f%%
                """.formatted(
                funcionario.getNome(),
                DATE.format(start),
                DATE.format(end),
                clientes,
                contratos.size(),
                Formatters.currency(valor),
                Formatters.currency(comissao),
                commercialService.goalPercent(funcionario.getId()));
    }

    public String generalReport(LocalDate start, LocalDate end, Optional<Funcionario> funcionario,
                                Optional<TipoPlano> plano, Optional<BigDecimal> minValue, Optional<BigDecimal> maxValue) {
        List<Contrato> contratos = filteredContracts(start, end, funcionario, plano, minValue, maxValue);
        BigDecimal faturamento = contratos.stream().map(Contrato::getValorComercialTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        long ativos = contratos.stream().filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO).count();
        long vencidos = contratos.stream().filter(contrato -> contrato.getStatus() == StatusContrato.VENCIDO).count();
        long renovados = contratos.stream().filter(contrato -> contrato.getStatus() == StatusContrato.RENOVADO).count();

        StringBuilder builder = new StringBuilder();
        builder.append("RELATORIO GERAL\n");
        builder.append("Periodo: ").append(DATE.format(start)).append(" ate ").append(DATE.format(end)).append("\n");
        builder.append("Faturamento da empresa: ").append(Formatters.currency(faturamento)).append("\n");
        builder.append("Contratos ativos: ").append(ativos).append("\n");
        builder.append("Contratos vencidos: ").append(vencidos).append("\n");
        builder.append("Contratos renovados: ").append(renovados).append("\n\n");
        builder.append("RANKING DE VENDEDORES\n");
        for (RankingItem item : commercialService.ranking()) {
            builder.append("%d. %s - %s - %d contratos - %.1f%% da meta\n".formatted(
                    item.posicao(),
                    item.funcionario().getNome(),
                    Formatters.currency(item.valorVendido()),
                    item.contratosFechados(),
                    item.percentualMeta()));
        }
        return builder.toString();
    }

    public List<Contrato> filteredContracts(LocalDate start, LocalDate end, Optional<Funcionario> funcionario,
                                            Optional<TipoPlano> plano, Optional<BigDecimal> minValue, Optional<BigDecimal> maxValue) {
        if (start == null || end == null || end.isBefore(start)) {
            throw new IllegalArgumentException("Periodo do relatorio invalido.");
        }
        return database.contratos().stream()
                .filter(contrato -> !contrato.getDataInicio().isBefore(start) && !contrato.getDataInicio().isAfter(end))
                .filter(contrato -> funcionario.map(value -> contrato.getFuncionarioId() == value.getId()).orElse(true))
                .filter(contrato -> plano.map(value -> contrato.getPlano() == value).orElse(true))
                .filter(contrato -> minValue.map(value -> contrato.getValorComercialTotal().compareTo(value) >= 0).orElse(true))
                .filter(contrato -> maxValue.map(value -> contrato.getValorComercialTotal().compareTo(value) <= 0).orElse(true))
                .toList();
    }

    public Path exportCsv(String reportName, String content) throws IOException {
        Files.createDirectories(Path.of("exports"));
        Path file = Path.of("exports", reportName + "-" + System.currentTimeMillis() + ".csv");
        Files.writeString(file, content.replace("\n", System.lineSeparator()), StandardCharsets.UTF_8);
        return file;
    }

    public Path exportPdf(String reportName, String content) throws IOException {
        Files.createDirectories(Path.of("exports"));
        Path file = Path.of("exports", reportName + "-" + System.currentTimeMillis() + ".pdf");
        SimplePdfWriter.write(file, content);
        return file;
    }
}
