package br.com.sistemaempresa;

import br.com.sistemaempresa.service.CommercialService;
import br.com.sistemaempresa.service.AuthService;
import br.com.sistemaempresa.service.ClienteService;
import br.com.sistemaempresa.service.ContratoService;
import br.com.sistemaempresa.service.DataIntegrityService;
import br.com.sistemaempresa.service.DatabaseService;
import br.com.sistemaempresa.service.Formatters;
import br.com.sistemaempresa.service.PermissionService;
import br.com.sistemaempresa.service.ReportService;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.Perfil;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class Diagnostics {
    public static void main(String[] args) {
        DatabaseService database = new DatabaseService();
        database.load();

        CommercialService commercial = new CommercialService(database);
        AuthService auth = new AuthService(database);
        ReportService reports = new ReportService(database, commercial);
        List<String> integrityIssues = new DataIntegrityService(database).validate();
        validateAccessRules(database);
        if (!integrityIssues.isEmpty()) {
            throw new IllegalStateException("Integridade invalida: " + String.join("; ", integrityIssues));
        }

        String reportTitle = reports.generalReport(
                LocalDate.now().minusYears(1),
                LocalDate.now().plusDays(1),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty()).split("\\R")[0];

        System.out.println("Diagnostico OK");
        System.out.println("Persistencia: " + (database.isFileBacked() ? "Arquivo local" : "JDBC"));
        System.out.println("Integridade: " + (integrityIssues.isEmpty() ? "OK" : integrityIssues.size() + " problema(s)"));
        System.out.println("Funcionarios: " + database.funcionarios().size());
        System.out.println("Clientes: " + database.clientes().size());
        System.out.println("Contratos: " + database.contratos().size());
        System.out.println("Reunioes: " + database.reunioes().size());
        System.out.println("Reunioes realizadas: " + database.reunioes().stream().filter(reuniao -> reuniao.isRealizada()).count());
        System.out.println("Ranking: " + commercial.ranking().size());
        System.out.println("Faturamento: " + Formatters.currency(commercial.totalRevenue()));
        System.out.println("Comissoes: " + Formatters.currency(commercial.totalCommissionsPayable()));
        database.contratos().stream().findFirst().ifPresent(contrato ->
                System.out.println("Cobranca contrato exemplo: " + contrato.getTipoCobrancaResumo()
                        + " | mensal " + Formatters.currency(contrato.getValorMensal())
                        + " | unico " + Formatters.currency(contrato.getValorUnico())));
        System.out.println("Login admin: " + (auth.login("admin", "admin123").isPresent() ? "OK" : "FALHOU"));
        System.out.println("Relatorio: " + reportTitle);
    }

    private static void validateAccessRules(DatabaseService database) {
        Funcionario funcionario = database.funcionarios().stream()
                .filter(item -> item.getPerfil() == Perfil.FUNCIONARIO)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Nenhum funcionario para validar acesso."));

        PermissionService permissions = new PermissionService();
        ClienteService clienteService = new ClienteService(database, permissions);
        ContratoService contratoService = new ContratoService(database, permissions);

        boolean foreignClientVisible = clienteService.visibleClients(funcionario).stream()
                .anyMatch(cliente -> cliente.getFuncionarioId() != funcionario.getId());
        boolean foreignContractVisible = contratoService.visibleContracts(funcionario).stream()
                .anyMatch(contrato -> contrato.getFuncionarioId() != funcionario.getId());
        if (foreignClientVisible || foreignContractVisible) {
            throw new IllegalStateException("Regra de acesso do funcionario foi violada.");
        }
    }
}
