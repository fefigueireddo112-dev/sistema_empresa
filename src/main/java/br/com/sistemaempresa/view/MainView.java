package br.com.sistemaempresa.view;

import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Comissao;
import br.com.sistemaempresa.model.Contrato;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.Historico;
import br.com.sistemaempresa.model.Meta;
import br.com.sistemaempresa.model.MetaPessoal;
import br.com.sistemaempresa.model.Perfil;
import br.com.sistemaempresa.model.RankingItem;
import br.com.sistemaempresa.model.Reuniao;
import br.com.sistemaempresa.model.StatusContrato;
import br.com.sistemaempresa.model.TipoComissao;
import br.com.sistemaempresa.model.TipoMeta;
import br.com.sistemaempresa.model.TipoPlano;
import br.com.sistemaempresa.service.BackupService;
import br.com.sistemaempresa.service.ClienteService;
import br.com.sistemaempresa.service.CommercialService;
import br.com.sistemaempresa.service.ContratoService;
import br.com.sistemaempresa.service.DashboardService;
import br.com.sistemaempresa.service.DatabaseService;
import br.com.sistemaempresa.service.Formatters;
import br.com.sistemaempresa.service.FuncionarioService;
import br.com.sistemaempresa.service.PermissionService;
import br.com.sistemaempresa.service.ReportService;
import br.com.sistemaempresa.service.ReuniaoService;
import br.com.sistemaempresa.service.SystemLogService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@SuppressWarnings("unchecked")
public class MainView {
    private final DatabaseService database;
    private final CommercialService commercial;
    private final ReportService reports;
    private final BackupService backup;
    private final Funcionario loggedUser;
    private final Runnable onLogout;
    private final PermissionService permissions = new PermissionService();
    private final ClienteService clienteService;
    private final ContratoService contratoService;
    private final ReuniaoService reuniaoService;
    private final DashboardService dashboardService;
    private final FuncionarioService funcionarioService;
    private final BorderPane root = new BorderPane();
    private final VBox menu = new VBox(8);
    private final Label status = new Label("Pronto");

    private Scene scene;
    private TextField clienteSearch;
    private TableView<Cliente> clienteTable;
    private TableView<Contrato> contratoTable;
    private TableView<Funcionario> funcionarioTable;
    private TableView<Meta> metaTable;
    private TableView<Comissao> comissaoTable;
    private TableView<Reuniao> reuniaoTable;
    private final Set<Integer> meetingAlertsShownThisSession = new HashSet<>();
    private Timeline meetingAlertTimeline;

    public MainView(DatabaseService database, CommercialService commercial, ReportService reports, BackupService backup,
                    Funcionario loggedUser, Runnable onLogout) {
        this.database = database;
        this.commercial = commercial;
        this.reports = reports;
        this.backup = backup;
        this.loggedUser = loggedUser;
        this.onLogout = onLogout;
        this.clienteService = new ClienteService(database, permissions);
        this.contratoService = new ContratoService(database, permissions);
        this.reuniaoService = new ReuniaoService(database);
        this.dashboardService = new DashboardService(database, commercial, clienteService, contratoService);
        this.funcionarioService = new FuncionarioService(database, permissions);
        build();
    }

    public Parent getRoot() {
        return root;
    }

    public void setScene(Scene scene) {
        this.scene = scene;
    }

    private void build() {
        root.getStyleClass().add("app-root");
        root.setTop(header());
        root.setLeft(sidebar());
        root.setBottom(footer());
        showDashboard();
        startMeetingAlertMonitor();
        Platform.runLater(this::forcePasswordChangeIfRequired);
    }

    private HBox header() {
        Label title = new Label(loggedUser.getPerfil() == Perfil.ADMINISTRADOR ? "ORION CRM - Administrador" : "ORION CRM - Performance Comercial");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("Logado como " + loggedUser.getNome() + " (" + displayPerfil(loggedUser.getPerfil()) + ")");
        subtitle.getStyleClass().add("app-subtitle");
        VBox titleBox = new VBox(2, title, subtitle);

        CheckBox themeSwitch = new CheckBox("Tema escuro");
        themeSwitch.selectedProperty().addListener((obs, old, selected) -> switchTheme(selected));

        Button password = UiFactory.secondaryButton("Minha senha");
        password.setOnAction(event -> changePassword());

        Button backupButton = UiFactory.secondaryButton("Backup");
        backupButton.setVisible(loggedUser.getPerfil() == Perfil.ADMINISTRADOR);
        backupButton.setManaged(loggedUser.getPerfil() == Perfil.ADMINISTRADOR);
        backupButton.setOnAction(event -> {
            var file = backup.createBackup("manual");
            status.setText("Backup criado em " + file);
            alert("Backup", "Backup criado com sucesso.");
        });

        Button logout = UiFactory.secondaryButton("Sair");
        logout.setOnAction(event -> {
            stopMeetingAlertMonitor();
            onLogout.run();
        });

        HBox actions = new HBox(10, themeSwitch, password, backupButton, logout);
        actions.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(titleBox, Priority.ALWAYS);
        HBox header = new HBox(18, UiFactory.brandLockup(true), titleBox, actions);
        header.getStyleClass().add("app-header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private VBox sidebar() {
        menu.getStyleClass().add("sidebar");
        menu.setPadding(new Insets(16));
        menu.setPrefWidth(220);
        menu.getChildren().add(UiFactory.brandLockup(false));
        addMenuButton("Painel", this::showDashboard);
        addMenuButton("Clientes", this::showClientes);
        addMenuButton("Contratos", this::showContratos);
        addMenuButton("Reunioes", this::showReunioes);
        if (loggedUser.getPerfil() == Perfil.ADMINISTRADOR) {
            addMenuButton("Funcionarios", this::showFuncionarios);
            addMenuButton("Metas e Comissoes", this::showMetasComissoes);
            addMenuButton("Ranking", this::showRanking);
            addMenuButton("Relatorios", this::showRelatorios);
            addMenuButton("Historico", this::showHistorico);
        } else {
            addMenuButton("Minha Performance", this::showPerformanceFuncionario);
        }
        return menu;
    }

    private void addMenuButton(String text, Runnable action) {
        Button button = UiFactory.secondaryButton(text);
        button.getStyleClass().add("sidebar-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> action.run());
        menu.getChildren().add(button);
    }

    private void setContent(String title, Parent content) {
        Label label = new Label(title);
        label.getStyleClass().add("page-title");
        label.setWrapText(true);
        VBox wrapper = new VBox(14, label, content);
        wrapper.setPadding(new Insets(18));
        wrapper.setFillWidth(true);
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        root.setCenter(scroll);
    }

    private void showDashboard() {
        database.refreshContractStatuses();
        if (loggedUser.getPerfil() == Perfil.ADMINISTRADOR) {
            setContent("Painel Executivo", adminDashboard());
        } else {
            setContent("Painel do Funcionario", employeeDashboard());
        }
    }

    private VBox adminDashboard() {
        return adminDashboard(defaultDashboardRange());
    }

    private VBox adminDashboard(DashboardRange range) {
        List<Contrato> periodContracts = contractsInPeriod(range.start(), range.end());
        DashboardRange previous = previousRange(range);

        Label headline = new Label("Visao executiva da operacao comercial");
        headline.getStyleClass().add("dashboard-headline");
        Label caption = new Label("Indicadores, metas, alertas e contratos atualizados pelo periodo selecionado.");
        caption.getStyleClass().add("app-subtitle");

        ComboBox<DashboardRange> rangeFilter = new ComboBox<>(FXCollections.observableArrayList(dashboardRanges()));
        rangeFilter.getSelectionModel().select(range);
        rangeFilter.setOnAction(event -> {
            DashboardRange selected = rangeFilter.getValue();
            if (selected != null) {
                setContent("Painel Executivo", adminDashboard(selected));
            }
        });

        DatePicker start = new DatePicker(range.start());
        DatePicker end = new DatePicker(range.end());
        Button applyCustom = UiFactory.secondaryButton("Aplicar periodo");
        applyCustom.setOnAction(event -> {
            if (start.getValue() == null || end.getValue() == null || end.getValue().isBefore(start.getValue())) {
                alert("Painel", "Informe um periodo valido.");
                return;
            }
            setContent("Painel Executivo", adminDashboard(new DashboardRange("Personalizado", start.getValue(), end.getValue())));
        });

        HBox filters = UiFactory.toolbar(new Label("Filtro global"), rangeFilter, new Label("De"), start, new Label("Ate"), end, applyCustom);
        filters.getStyleClass().add("dashboard-filter-bar");

        TilePane kpis = new TilePane(12, 12);
        kpis.getStyleClass().add("kpi-grid");
        kpis.setPrefColumns(4);
        kpis.getChildren().addAll(
                executiveMetric("[F]", "Total de funcionarios", String.valueOf(dashboardService.totalFuncionarios()),
                        percentLabel(dashboardService.totalFuncionarios(), activeEmployeesInPeriod(previous)), dashboardService.totalFuncionarios() >= activeEmployeesInPeriod(previous)),
                executiveMetric("[C]", "Total de clientes", String.valueOf(dashboardService.totalClientes()),
                        percentLabel(activeClientsInPeriod(range), activeClientsInPeriod(previous)), activeClientsInPeriod(range) >= activeClientsInPeriod(previous)),
                executiveMetric("[A]", "Contratos ativos", String.valueOf(statusCount(StatusContrato.ATIVO)),
                        percentLabel(statusCount(StatusContrato.ATIVO), statusCountInPeriod(previous, StatusContrato.ATIVO)), statusCount(StatusContrato.ATIVO) >= statusCountInPeriod(previous, StatusContrato.ATIVO)),
                executiveMetric("[V]", "Contratos vencidos", String.valueOf(statusCount(StatusContrato.VENCIDO)),
                        percentLabel(statusCount(StatusContrato.VENCIDO), statusCountInPeriod(previous, StatusContrato.VENCIDO)), statusCount(StatusContrato.VENCIDO) <= statusCountInPeriod(previous, StatusContrato.VENCIDO)),
                executiveMetric("[M]", "Faturamento do mes", Formatters.currency(commercial.monthlyRevenue(YearMonth.now())),
                        percentLabel(commercial.monthlyRevenue(YearMonth.now()), commercial.monthlyRevenue(YearMonth.now().minusMonths(1))), commercial.monthlyRevenue(YearMonth.now()).compareTo(commercial.monthlyRevenue(YearMonth.now().minusMonths(1))) >= 0),
                executiveMetric("[Y]", "Faturamento do ano", Formatters.currency(dashboardService.faturamentoAnual()),
                        percentLabel(revenueInYear(LocalDate.now().getYear()), revenueInYear(LocalDate.now().getYear() - 1)), revenueInYear(LocalDate.now().getYear()).compareTo(revenueInYear(LocalDate.now().getYear() - 1)) >= 0),
                executiveMetric("[R]", "Faturamento do periodo", Formatters.currency(revenue(periodContracts)),
                        percentLabel(revenue(periodContracts), revenue(contractsInPeriod(previous.start(), previous.end()))), revenue(periodContracts).compareTo(revenue(contractsInPeriod(previous.start(), previous.end()))) >= 0),
                executiveMetric("[P]", "Comissoes do mes", Formatters.currency(totalMonthlyCommission(YearMonth.now())),
                        percentLabel(totalMonthlyCommission(YearMonth.now()), totalMonthlyCommission(YearMonth.now().minusMonths(1))), totalMonthlyCommission(YearMonth.now()).compareTo(totalMonthlyCommission(YearMonth.now().minusMonths(1))) >= 0)
        );

        HBox rowA = chartRow(
                UiFactory.section("Faturamento mensal: ano atual x ano anterior", revenueLineChart()),
                UiFactory.section("Distribuicao de planos", planDistributionChart(periodContracts)),
                UiFactory.section("Contratos por status", statusDistributionChart(periodContracts)));

        HBox rowB = chartRow(
                UiFactory.section("Ranking de funcionarios", rankingBarChart()),
                UiFactory.section("Meta x resultado", goalVsResultChart(range)),
                UiFactory.section("Evolucao de clientes", clientsEvolutionChart()));

        return new VBox(16,
                new VBox(4, headline, caption),
                filters,
                kpis,
                rowA,
                rowB,
                UiFactory.section("Central de alertas", alertCenter(range)),
                smartContractsSection(range));
    }

    private record DashboardRange(String label, LocalDate start, LocalDate end) {
        @Override
        public String toString() {
            return label;
        }
    }

    private DashboardRange defaultDashboardRange() {
        LocalDate today = LocalDate.now();
        return new DashboardRange("Ano atual", today.withDayOfYear(1), today);
    }

    private List<DashboardRange> dashboardRanges() {
        LocalDate today = LocalDate.now();
        return List.of(
                new DashboardRange("Hoje", today, today),
                new DashboardRange("Ultimos 7 dias", today.minusDays(6), today),
                new DashboardRange("Ultimos 30 dias", today.minusDays(29), today),
                new DashboardRange("Ultimos 90 dias", today.minusDays(89), today),
                new DashboardRange("Ano atual", today.withDayOfYear(1), today)
        );
    }

    private DashboardRange previousRange(DashboardRange range) {
        long days = ChronoUnit.DAYS.between(range.start(), range.end()) + 1;
        LocalDate previousEnd = range.start().minusDays(1);
        return new DashboardRange("Periodo anterior", previousEnd.minusDays(days - 1), previousEnd);
    }

    private List<Contrato> contractsInPeriod(LocalDate start, LocalDate end) {
        return database.contratos().stream()
                .filter(contrato -> !contrato.getDataInicio().isBefore(start) && !contrato.getDataInicio().isAfter(end))
                .sorted(Comparator.comparing(Contrato::getDataInicio).reversed())
                .toList();
    }

    private BigDecimal revenue(List<Contrato> contracts) {
        return contracts.stream().map(Contrato::getValorComercialTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal revenueInYear(int year) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getDataInicio().getYear() == year)
                .map(Contrato::getValorComercialTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal employeeRevenueInPeriod(int funcionarioId, DashboardRange range) {
        return contractsInPeriod(range.start(), range.end()).stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionarioId)
                .map(Contrato::getValorComercialTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalMonthlyCommission(YearMonth month) {
        return database.funcionarios().stream()
                .filter(funcionario -> funcionario.getPerfil() == Perfil.FUNCIONARIO)
                .map(funcionario -> commercial.monthlyCommission(funcionario.getId(), month))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long statusCount(StatusContrato statusContrato) {
        return database.contratos().stream().filter(contrato -> contrato.getStatus() == statusContrato).count();
    }

    private long statusCountInPeriod(DashboardRange range, StatusContrato statusContrato) {
        return contractsInPeriod(range.start(), range.end()).stream().filter(contrato -> contrato.getStatus() == statusContrato).count();
    }

    private long activeEmployeesInPeriod(DashboardRange range) {
        return database.funcionarios().stream().filter(Funcionario::isAtivo).count();
    }

    private long activeClientsInPeriod(DashboardRange range) {
        return database.clientes().stream()
                .filter(Cliente::isAtivo)
                .filter(cliente -> !cliente.getDataCadastro().isBefore(range.start()) && !cliente.getDataCadastro().isAfter(range.end()))
                .count();
    }

    private VBox executiveMetric(String icon, String title, String value, String comparison, boolean positive) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("kpi-icon");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-title");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");
        Label comparisonLabel = new Label(comparison);
        comparisonLabel.getStyleClass().add(positive ? "trend-positive" : "trend-negative");
        VBox text = new VBox(4, titleLabel, valueLabel, comparisonLabel);
        HBox header = new HBox(10, iconLabel, text);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(header);
        card.getStyleClass().add("executive-card");
        card.setMinWidth(230);
        return card;
    }

    private String percentLabel(long current, long previous) {
        return percentLabel(BigDecimal.valueOf(current), BigDecimal.valueOf(previous));
    }

    private String percentLabel(BigDecimal current, BigDecimal previous) {
        if (previous.compareTo(BigDecimal.ZERO) == 0) {
            return current.compareTo(BigDecimal.ZERO) == 0 ? "0,0% estavel" : "+100,0% vs anterior";
        }
        BigDecimal change = current.subtract(previous)
                .divide(previous.abs(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
        String prefix = change.compareTo(BigDecimal.ZERO) >= 0 ? "+" : "";
        return prefix + "%.1f%% vs anterior".formatted(change.doubleValue()).replace('.', ',');
    }

    private HBox chartRow(VBox... sections) {
        HBox row = new HBox(14, sections);
        for (VBox section : sections) {
            HBox.setHgrow(section, Priority.ALWAYS);
            section.setMinWidth(320);
        }
        return row;
    }

    private LineChart<String, Number> revenueLineChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setAnimated(false);
        chart.setLegendVisible(true);
        chart.setCreateSymbols(true);
        chart.setMinHeight(280);

        XYChart.Series<String, Number> current = new XYChart.Series<>();
        current.setName(String.valueOf(LocalDate.now().getYear()));
        XYChart.Series<String, Number> previous = new XYChart.Series<>();
        previous.setName(String.valueOf(LocalDate.now().getYear() - 1));

        for (int month = 1; month <= 12; month++) {
            String label = monthLabel(month);
            current.getData().add(new XYChart.Data<>(label, commercial.monthlyRevenue(YearMonth.of(LocalDate.now().getYear(), month))));
            previous.getData().add(new XYChart.Data<>(label, commercial.monthlyRevenue(YearMonth.of(LocalDate.now().getYear() - 1, month))));
        }
        chart.getData().setAll(current, previous);
        return chart;
    }

    private BarChart<Number, String> rankingBarChart() {
        NumberAxis x = new NumberAxis();
        CategoryAxis y = new CategoryAxis();
        BarChart<Number, String> chart = new BarChart<>(x, y);
        chart.setAnimated(false);
        chart.setLegendVisible(true);
        chart.setMinHeight(280);

        XYChart.Series<Number, String> revenue = new XYChart.Series<>();
        revenue.setName("Valor vendido");
        XYChart.Series<Number, String> commission = new XYChart.Series<>();
        commission.setName("Comissao gerada");
        for (RankingItem item : commercial.ranking()) {
            String label = item.funcionario().getNome() + " | meta %.0f%%".formatted(item.percentualMeta());
            revenue.getData().add(new XYChart.Data<>(item.valorVendido(), label));
            commission.getData().add(new XYChart.Data<>(commercial.accumulatedCommission(item.funcionario().getId()), label));
        }
        chart.getData().setAll(revenue, commission);
        return chart;
    }

    private PieChart planDistributionChart(List<Contrato> contracts) {
        Map<TipoPlano, Long> counts = new LinkedHashMap<>();
        for (TipoPlano plano : TipoPlano.values()) {
            counts.put(plano, contracts.stream().filter(contrato -> contrato.getPlano() == plano).count());
        }
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        ObservableList<PieChart.Data> data = FXCollections.observableArrayList();
        counts.forEach((plano, count) -> data.add(new PieChart.Data(displayPlano(plano) + " - " + count + " (" + percentShare(count, total) + ")", count)));
        if (data.stream().allMatch(item -> item.getPieValue() == 0)) {
            data.setAll(new PieChart.Data("Sem dados", 1));
        }
        PieChart chart = new PieChart(data);
        chart.setLegendVisible(false);
        chart.setLabelsVisible(true);
        chart.setMinHeight(280);
        return chart;
    }

    private PieChart statusDistributionChart(List<Contrato> contracts) {
        LocalDate today = LocalDate.now();
        long expiring = contracts.stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO)
                .filter(contrato -> {
                    long days = ChronoUnit.DAYS.between(today, contrato.getDataFim());
                    return days >= 0 && days <= 30;
                })
                .count();
        long active = Math.max(0, contracts.stream().filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO).count() - expiring);
        long renewed = contracts.stream().filter(contrato -> contrato.getStatus() == StatusContrato.RENOVADO).count();
        long expired = contracts.stream().filter(contrato -> contrato.getStatus() == StatusContrato.VENCIDO).count();
        ObservableList<PieChart.Data> data = FXCollections.observableArrayList(
                new PieChart.Data("Ativos - " + active, active),
                new PieChart.Data("Proximos - " + expiring, expiring),
                new PieChart.Data("Renovados - " + renewed, renewed),
                new PieChart.Data("Vencidos - " + expired, expired));
        if (data.stream().allMatch(item -> item.getPieValue() == 0)) {
            data.setAll(new PieChart.Data("Sem dados", 1));
        }
        PieChart chart = new PieChart(data);
        chart.setLegendVisible(false);
        chart.setLabelsVisible(true);
        chart.setMinHeight(280);
        return chart;
    }

    private BarChart<String, Number> goalVsResultChart(DashboardRange range) {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setAnimated(false);
        chart.setMinHeight(280);
        XYChart.Series<String, Number> goal = new XYChart.Series<>();
        goal.setName("Meta definida");
        XYChart.Series<String, Number> realized = new XYChart.Series<>();
        realized.setName("Valor realizado");

        database.funcionarios().stream()
                .filter(funcionario -> funcionario.getPerfil() == Perfil.FUNCIONARIO && funcionario.isAtivo())
                .forEach(funcionario -> {
                    Optional<Meta> meta = goalForRange(funcionario, range);
                    BigDecimal goalValue = meta.map(Meta::getValorMeta).orElse(BigDecimal.ZERO);
                    BigDecimal realizedValue = meta
                            .map(value -> value.getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS
                                    ? BigDecimal.valueOf(contractsInPeriod(range.start(), range.end()).stream()
                                    .filter(contrato -> contrato.getFuncionarioId() == funcionario.getId())
                                    .count())
                                    : employeeRevenueInPeriod(funcionario.getId(), range))
                            .orElse(employeeRevenueInPeriod(funcionario.getId(), range));
                    goal.getData().add(new XYChart.Data<>(funcionario.getNome(), goalValue));
                    realized.getData().add(new XYChart.Data<>(funcionario.getNome(), realizedValue));
                });
        chart.getData().setAll(goal, realized);
        return chart;
    }

    private LineChart<String, Number> clientsEvolutionChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setMinHeight(280);
        XYChart.Series<String, Number> monthly = new XYChart.Series<>();
        monthly.setName("Clientes cadastrados");
        XYChart.Series<String, Number> base = new XYChart.Series<>();
        base.setName("Base acumulada");

        int year = LocalDate.now().getYear();
        for (int month = 1; month <= 12; month++) {
            YearMonth yearMonth = YearMonth.of(year, month);
            String label = monthLabel(month);
            monthly.getData().add(new XYChart.Data<>(label, clientsRegisteredInMonth(yearMonth)));
            base.getData().add(new XYChart.Data<>(label, clientBaseUntil(yearMonth.atEndOfMonth())));
        }
        chart.getData().setAll(monthly, base);
        return chart;
    }

    private Optional<Meta> goalForRange(Funcionario funcionario, DashboardRange range) {
        return database.metas().stream()
                .filter(meta -> meta.getFuncionarioId() == funcionario.getId())
                .filter(meta -> !meta.getDataFim().isBefore(range.start()) && !meta.getDataInicio().isAfter(range.end()))
                .max(Comparator.comparing(Meta::getDataInicio));
    }

    private long clientsRegisteredInMonth(YearMonth month) {
        return database.clientes().stream()
                .filter(cliente -> YearMonth.from(cliente.getDataCadastro()).equals(month))
                .count();
    }

    private long clientBaseUntil(LocalDate date) {
        return database.clientes().stream()
                .filter(Cliente::isAtivo)
                .filter(cliente -> !cliente.getDataCadastro().isAfter(date))
                .count();
    }

    private String monthLabel(int month) {
        return switch (Month.of(month)) {
            case JANUARY -> "Jan";
            case FEBRUARY -> "Fev";
            case MARCH -> "Mar";
            case APRIL -> "Abr";
            case MAY -> "Mai";
            case JUNE -> "Jun";
            case JULY -> "Jul";
            case AUGUST -> "Ago";
            case SEPTEMBER -> "Set";
            case OCTOBER -> "Out";
            case NOVEMBER -> "Nov";
            case DECEMBER -> "Dez";
        };
    }

    private String dayName(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case MONDAY -> "Segunda-feira";
            case TUESDAY -> "Terca-feira";
            case WEDNESDAY -> "Quarta-feira";
            case THURSDAY -> "Quinta-feira";
            case FRIDAY -> "Sexta-feira";
            case SATURDAY -> "Sabado";
            case SUNDAY -> "Domingo";
        };
    }

    private String percentShare(long value, long total) {
        if (total == 0) {
            return "0,0%";
        }
        return "%.1f%%".formatted(value * 100.0 / total).replace('.', ',');
    }

    private VBox alertCenter(DashboardRange range) {
        VBox alerts = new VBox(8);
        alerts.getStyleClass().add("alert-list");
        LocalDate today = LocalDate.now();

        for (Contrato contrato : database.contratos().stream().filter(item -> item.getStatus() == StatusContrato.ATIVO).toList()) {
            long days = ChronoUnit.DAYS.between(today, contrato.getDataFim());
            if (days == 30 || days == 15 || days == 7 || (days >= 0 && days <= 7)) {
                alerts.getChildren().add(alertItem("Contrato vencendo", clientName(contrato) + " vence em " + days + " dias"));
            }
        }

        database.funcionarios().stream()
                .filter(funcionario -> funcionario.getPerfil() == Perfil.FUNCIONARIO && funcionario.isAtivo())
                .filter(funcionario -> commercial.goalPercent(funcionario.getId()) < 80)
                .forEach(funcionario -> alerts.getChildren().add(alertItem("Meta abaixo do esperado",
                        funcionario.getNome() + " esta com %.1f%% da meta".formatted(commercial.goalPercent(funcionario.getId())))));

        database.clientes().stream()
                .filter(cliente -> !cliente.getDataCadastro().isBefore(range.start()) && !cliente.getDataCadastro().isAfter(range.end()))
                .sorted(Comparator.comparing(Cliente::getDataCadastro).reversed())
                .limit(5)
                .forEach(cliente -> alerts.getChildren().add(alertItem("Novo cliente", cliente.getNome() + " cadastrado em " + Formatters.date(cliente.getDataCadastro()))));

        if (alerts.getChildren().isEmpty()) {
            alerts.getChildren().add(alertItem("Operacao saudavel", "Nenhum alerta critico para o periodo selecionado."));
        }
        return alerts;
    }

    private HBox alertItem(String title, String message) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("alert-title");
        Label messageLabel = new Label(message);
        messageLabel.getStyleClass().add("alert-message");
        VBox text = new VBox(2, titleLabel, messageLabel);
        HBox item = new HBox(10, new Label("!"), text);
        item.getStyleClass().add("alert-item");
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private VBox smartContractsSection(DashboardRange range) {
        ObservableList<Contrato> source = FXCollections.observableArrayList(contractsInPeriod(range.start(), range.end()));
        FilteredList<Contrato> filtered = new FilteredList<>(source, contrato -> true);

        ComboBox<Funcionario> funcionario = employeeComboWithAll();
        ComboBox<String> plano = new ComboBox<>(FXCollections.observableArrayList("Todos", "Plus", "Pro", "Premium"));
        plano.getSelectionModel().selectFirst();
        ComboBox<String> statusContrato = new ComboBox<>(FXCollections.observableArrayList("Todos", "Ativo", "Renovado", "Vencido"));
        statusContrato.getSelectionModel().selectFirst();
        TextField search = UiFactory.searchField("Pesquisar cliente, funcionario ou plano");
        Button excel = UiFactory.secondaryButton("Exportar Excel");
        Button pdf = UiFactory.secondaryButton("Exportar PDF");
        Pagination pagination = new Pagination();
        pagination.getStyleClass().add("dashboard-pagination");

        Runnable refresh = () -> {
            filtered.setPredicate(contrato -> dashboardContractMatches(contrato, funcionario.getValue(), plano.getValue(), statusContrato.getValue(), search.getText()));
            updateContractsPagination(pagination, filtered);
        };
        funcionario.setOnAction(event -> refresh.run());
        plano.setOnAction(event -> refresh.run());
        statusContrato.setOnAction(event -> refresh.run());
        search.textProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        excel.setOnAction(event -> exportDashboardContracts(filtered, false));
        pdf.setOnAction(event -> exportDashboardContracts(filtered, true));
        refresh.run();

        HBox filters = UiFactory.toolbar(new Label("Funcionario"), funcionario, new Label("Plano"), plano,
                new Label("Status"), statusContrato, search, excel, pdf);
        return UiFactory.section("Tabela inteligente de contratos", filters, pagination);
    }

    private boolean dashboardContractMatches(Contrato contrato, Funcionario funcionario, String plano, String statusContrato, String search) {
        boolean employeeMatches = funcionario == null || contrato.getFuncionarioId() == funcionario.getId();
        boolean planMatches = plano == null || plano.equals("Todos") || displayPlano(contrato.getPlano()).equals(plano);
        boolean statusMatches = statusContrato == null || statusContrato.equals("Todos") || displayStatus(contrato.getStatus()).equals(statusContrato);
        String query = search == null ? "" : search.trim().toLowerCase();
        boolean textMatches = query.isBlank()
                || clientName(contrato).toLowerCase().contains(query)
                || employeeName(contrato.getFuncionarioId()).toLowerCase().contains(query)
                || displayPlano(contrato.getPlano()).toLowerCase().contains(query)
                || displayStatus(contrato.getStatus()).toLowerCase().contains(query);
        return employeeMatches && planMatches && statusMatches && textMatches;
    }

    private void updateContractsPagination(Pagination pagination, List<Contrato> contracts) {
        int pageSize = 8;
        int pageCount = Math.max(1, (int) Math.ceil(contracts.size() / (double) pageSize));
        pagination.setPageCount(pageCount);
        pagination.setMaxPageIndicatorCount(Math.min(8, pageCount));
        pagination.setCurrentPageIndex(0);
        pagination.setPageFactory(pageIndex -> {
            int from = Math.min(pageIndex * pageSize, contracts.size());
            int to = Math.min(from + pageSize, contracts.size());
            TableView<Contrato> table = contractsTable(contracts.subList(from, to));
            table.setMinHeight(360);
            return table;
        });
    }

    private void exportDashboardContracts(List<Contrato> contracts, boolean pdf) {
        try {
            StringBuilder content = new StringBuilder();
            content.append("DASHBOARD EXECUTIVO - CONTRATOS\n");
            content.append("Cliente;Funcionario;Plano;Status;Inicio;Vencimento;Total\n");
            for (Contrato contrato : contracts) {
                content.append(clientName(contrato)).append(';')
                        .append(employeeName(contrato.getFuncionarioId())).append(';')
                        .append(displayPlano(contrato.getPlano())).append(';')
                        .append(displayStatus(contrato.getStatus())).append(';')
                        .append(Formatters.date(contrato.getDataInicio())).append(';')
                        .append(Formatters.date(contrato.getDataFim())).append(';')
                        .append(Formatters.currency(contrato.getValorComercialTotal())).append('\n');
            }
            var file = pdf ? reports.exportPdf("dashboard-contratos", content.toString()) : reports.exportCsv("dashboard-contratos", content.toString());
            status.setText("Painel exportado em " + file);
        } catch (IOException exception) {
            alert("Painel", "Nao foi possivel exportar os dados.");
        }
    }

    private String clientName(Contrato contrato) {
        return database.findCliente(contrato.getClienteId()).map(Cliente::getNome).orElse("-");
    }

    private String employeeName(int funcionarioId) {
        return database.findFuncionario(funcionarioId).map(Funcionario::getNome).orElse("-");
    }

    private String displayPlano(TipoPlano plano) {
        return switch (plano) {
            case PLUS -> "Plus";
            case PRO -> "Pro";
            case PREMIUM -> "Premium";
        };
    }

    private String displayStatus(StatusContrato statusContrato) {
        return switch (statusContrato) {
            case ATIVO -> "Ativo";
            case RENOVADO -> "Renovado";
            case VENCIDO -> "Vencido";
        };
    }

    private String displayPerfil(Perfil perfil) {
        return switch (perfil) {
            case ADMINISTRADOR -> "Administrador";
            case FUNCIONARIO -> "Funcionário";
        };
    }

    private VBox employeeDashboard() {
        BigDecimal reached = dashboardService.valorAlcancadoMeta(loggedUser);
        BigDecimal remaining = dashboardService.valorRestanteMeta(loggedUser);
        double percent = commercial.goalPercent(loggedUser.getId());
        Optional<Meta> meta = commercial.currentGoal(loggedUser.getId());

        List<Reuniao> todayMeetings = meetingsOn(LocalDate.now());
        List<Reuniao> nextMeetings = reuniaoService.visibleMeetings(loggedUser).stream()
                .filter(reuniao -> reuniao.getData().isAfter(LocalDate.now()) && !reuniao.getData().isAfter(LocalDate.now().plusDays(7)))
                .limit(8)
                .toList();

        VBox todayPanel = new VBox(10);
        todayPanel.getStyleClass().add("workday-panel");
        Label todayTitle = new Label("Reuniões de hoje");
        todayTitle.getStyleClass().add("workday-title");
        Label todaySubtitle = new Label(Formatters.date(LocalDate.now()) + " | " + todayMeetings.size() + " reunião(ões) na agenda");
        todaySubtitle.getStyleClass().add("app-subtitle");
        todayPanel.getChildren().addAll(todayTitle, todaySubtitle);
        if (todayMeetings.isEmpty()) {
            todayPanel.getChildren().add(emptyState("Nenhuma reunião agendada para hoje."));
        } else {
            todayMeetings.forEach(reuniao -> todayPanel.getChildren().add(meetingAgendaCard(reuniao, true)));
        }

        VBox nextPanel = new VBox(10);
        nextPanel.getStyleClass().add("section");
        Label nextTitle = new Label("Próximas reuniões - 7 dias");
        nextTitle.getStyleClass().add("section-title");
        nextPanel.getChildren().add(nextTitle);
        if (nextMeetings.isEmpty()) {
            nextPanel.getChildren().add(emptyState("Nenhuma reunião nos próximos 7 dias."));
        } else {
            nextMeetings.forEach(reuniao -> nextPanel.getChildren().add(meetingAgendaCard(reuniao, false)));
        }

        HBox row1 = responsiveMetricRow(
                UiFactory.metric("Clientes cadastrados", String.valueOf(dashboardService.clientesDoFuncionario(loggedUser))),
                UiFactory.metric("Contratos ativos", String.valueOf(dashboardService.contratosAtivosDoFuncionario(loggedUser))),
                UiFactory.metric("Contratos vencidos", String.valueOf(dashboardService.contratosVencidosDoFuncionario(loggedUser))),
                UiFactory.metric("Valor vendido no mes", Formatters.currency(employeeMonthlyRevenue(loggedUser, YearMonth.now()))));
        HBox row2 = responsiveMetricRow(
                UiFactory.metric("Comissao no mes", Formatters.currency(dashboardService.comissaoMes(loggedUser))),
                UiFactory.metric("Comissao no ano", Formatters.currency(dashboardService.comissaoAno(loggedUser))),
                UiFactory.metric("Previsto para pagamento", Formatters.currency(dashboardService.comissaoPrevista(loggedUser))),
                UiFactory.metric("Contratos renovados", String.valueOf(dashboardService.contratosRenovadosDoFuncionario(loggedUser))));

        ProgressBar progress = new ProgressBar(Math.min(percent / 100, 1));
        progress.setMaxWidth(Double.MAX_VALUE);
        Label goal = new Label(meta.map(value -> value.getTipoMeta() + " - " + value.getValorMeta()).orElse("Nenhuma meta vigente"));
        goal.setWrapText(true);
        Label detail = new Label("Alcancado: " + Formatters.currency(reached) + " | Restante: " + Formatters.currency(remaining) + " | " + "%.1f%%".formatted(percent));
        detail.setWrapText(true);

        return new VBox(16, todayPanel, nextPanel, row1, row2,
                UiFactory.section("Meta atual", new VBox(8, goal, progress, detail)),
                UiFactory.section("Contratos proximos ao vencimento", contractsTable(contratoService.expiringContracts(loggedUser))));
    }

    private HBox responsiveMetricRow(VBox... cards) {
        HBox row = new HBox(12, cards);
        for (VBox card : cards) {
            HBox.setHgrow(card, Priority.ALWAYS);
            card.setMaxWidth(Double.MAX_VALUE);
        }
        return row;
    }

    private List<Reuniao> meetingsOn(LocalDate date) {
        return reuniaoService.visibleMeetings(loggedUser).stream()
                .filter(reuniao -> reuniao.getData().equals(date))
                .sorted(Comparator.comparing(Reuniao::getHora))
                .toList();
    }

    private BigDecimal employeeMonthlyRevenue(Funcionario funcionario, YearMonth month) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionario.getId())
                .filter(contrato -> YearMonth.from(contrato.getDataInicio()).equals(month))
                .map(Contrato::getValorComercialTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private VBox employeePerformanceDashboard() {
        return employeePerformanceDashboard(defaultDashboardRange());
    }

    private VBox employeePerformanceDashboard(DashboardRange range) {
        DashboardRange previous = previousRange(range);
        List<Contrato> periodContracts = employeeContractsInPeriod(loggedUser, range);
        List<Contrato> previousContracts = employeeContractsInPeriod(loggedUser, previous);

        Label headline = new Label("Minha Performance Comercial");
        headline.getStyleClass().add("dashboard-headline");
        Label caption = new Label("Indicadores individuais, metas e evolucao comercial do funcionario logado.");
        caption.getStyleClass().add("app-subtitle");

        ComboBox<DashboardRange> rangeFilter = new ComboBox<>(FXCollections.observableArrayList(performanceRanges()));
        rangeFilter.getSelectionModel().select(range);
        DatePicker start = new DatePicker(range.start());
        DatePicker end = new DatePicker(range.end());
        Button apply = UiFactory.secondaryButton("Aplicar periodo");
        Runnable reload = () -> {
            DashboardRange selected = rangeFilter.getValue();
            if (selected != null) {
                setContent("Minha Performance", employeePerformanceDashboard(selected));
            }
        };
        rangeFilter.setOnAction(event -> reload.run());
        apply.setOnAction(event -> {
            if (start.getValue() == null || end.getValue() == null || end.getValue().isBefore(start.getValue())) {
                alert("Minha Performance", "Informe um periodo valido.");
                return;
            }
            setContent("Minha Performance", employeePerformanceDashboard(new DashboardRange("Personalizado", start.getValue(), end.getValue())));
        });
        HBox filters = UiFactory.toolbar(new Label("Filtro"), rangeFilter, new Label("De"), start, new Label("Até"), end, apply);
        filters.getStyleClass().add("dashboard-filter-bar");

        TilePane cards = new TilePane(12, 12);
        cards.setPrefColumns(3);
        cards.getStyleClass().add("kpi-grid");
        cards.getChildren().addAll(
                executiveMetric("[C]", "Clientes no mes", String.valueOf(employeeClientsInMonth(loggedUser, YearMonth.now())),
                        percentLabel(employeeClientsInMonth(loggedUser, YearMonth.now()), employeeClientsInMonth(loggedUser, YearMonth.now().minusMonths(1))), employeeClientsInMonth(loggedUser, YearMonth.now()) >= employeeClientsInMonth(loggedUser, YearMonth.now().minusMonths(1))),
                executiveMetric("[A]", "Clientes no ano", String.valueOf(employeeClientsInYear(loggedUser, LocalDate.now().getYear())),
                        percentLabel(employeeClientsInYear(loggedUser, LocalDate.now().getYear()), employeeClientsInYear(loggedUser, LocalDate.now().getYear() - 1)), employeeClientsInYear(loggedUser, LocalDate.now().getYear()) >= employeeClientsInYear(loggedUser, LocalDate.now().getYear() - 1)),
                executiveMetric("[ON]", "Contratos ativos", String.valueOf(employeeStatusCount(StatusContrato.ATIVO)),
                        percentLabel(employeeStatusCount(StatusContrato.ATIVO), employeeStatusCountInPeriod(previous, StatusContrato.ATIVO)), true),
                executiveMetric("[M]", "Contratos no mes", String.valueOf(employeeContractsInMonth(loggedUser, YearMonth.now()).size()),
                        percentLabel(employeeContractsInMonth(loggedUser, YearMonth.now()).size(), employeeContractsInMonth(loggedUser, YearMonth.now().minusMonths(1)).size()), employeeContractsInMonth(loggedUser, YearMonth.now()).size() >= employeeContractsInMonth(loggedUser, YearMonth.now().minusMonths(1)).size()),
                executiveMetric("[Y]", "Contratos no ano", String.valueOf(employeeContractsInYear(loggedUser, LocalDate.now().getYear()).size()),
                        percentLabel(employeeContractsInYear(loggedUser, LocalDate.now().getYear()).size(), employeeContractsInYear(loggedUser, LocalDate.now().getYear() - 1).size()), employeeContractsInYear(loggedUser, LocalDate.now().getYear()).size() >= employeeContractsInYear(loggedUser, LocalDate.now().getYear() - 1).size()),
                executiveMetric("[R$]", "Vendido no mes", Formatters.currency(employeeMonthlyRevenue(loggedUser, YearMonth.now())),
                        percentLabel(employeeMonthlyRevenue(loggedUser, YearMonth.now()), employeeMonthlyRevenue(loggedUser, YearMonth.now().minusMonths(1))), employeeMonthlyRevenue(loggedUser, YearMonth.now()).compareTo(employeeMonthlyRevenue(loggedUser, YearMonth.now().minusMonths(1))) >= 0),
                executiveMetric("[R$]", "Vendido no ano", Formatters.currency(employeeRevenueInYear(loggedUser, LocalDate.now().getYear())),
                        percentLabel(employeeRevenueInYear(loggedUser, LocalDate.now().getYear()), employeeRevenueInYear(loggedUser, LocalDate.now().getYear() - 1)), employeeRevenueInYear(loggedUser, LocalDate.now().getYear()).compareTo(employeeRevenueInYear(loggedUser, LocalDate.now().getYear() - 1)) >= 0),
                executiveMetric("[P]", "Comissao no mes", Formatters.currency(commercial.monthlyCommission(loggedUser.getId(), YearMonth.now())),
                        percentLabel(commercial.monthlyCommission(loggedUser.getId(), YearMonth.now()), commercial.monthlyCommission(loggedUser.getId(), YearMonth.now().minusMonths(1))), commercial.monthlyCommission(loggedUser.getId(), YearMonth.now()).compareTo(commercial.monthlyCommission(loggedUser.getId(), YearMonth.now().minusMonths(1))) >= 0),
                executiveMetric("[P]", "Comissao no ano", Formatters.currency(commercial.annualCommission(loggedUser.getId(), java.time.Year.now())),
                        percentLabel(commercial.annualCommission(loggedUser.getId(), java.time.Year.now()), commercial.annualCommission(loggedUser.getId(), java.time.Year.of(LocalDate.now().getYear() - 1))), commercial.annualCommission(loggedUser.getId(), java.time.Year.now()).compareTo(commercial.annualCommission(loggedUser.getId(), java.time.Year.of(LocalDate.now().getYear() - 1))) >= 0)
        );

        HBox rowA = chartRow(
                UiFactory.section("Evolucao de vendas", employeeSalesEvolutionChart()),
                UiFactory.section("Clientes cadastrados por mes", employeeClientsBarChart()),
                UiFactory.section("Distribuicao de planos", employeePlanDistributionChart(periodContracts))
        );
        HBox rowB = chartRow(
                UiFactory.section("Contratos por status", employeeContractsStatusChart(periodContracts)),
                UiFactory.section("Comparativo de metas", employeeGoalsComparisonChart()),
                UiFactory.section("Central de conquistas", employeeAchievements(periodContracts))
        );

        return new VBox(16,
                new VBox(4, headline, caption),
                filters,
                cards,
                UiFactory.section("Meta oficial", officialGoalPanel()),
                UiFactory.section("Meta pessoal", personalGoalPanel()),
                rowA,
                rowB);
    }

    private List<DashboardRange> performanceRanges() {
        LocalDate today = LocalDate.now();
        LocalDate quarterStart = today.withMonth(((today.getMonthValue() - 1) / 3) * 3 + 1).withDayOfMonth(1);
        return List.of(
                new DashboardRange("Hoje", today, today),
                new DashboardRange("Ultimos 7 dias", today.minusDays(6), today),
                new DashboardRange("Ultimos 30 dias", today.minusDays(29), today),
                new DashboardRange("Mês atual", today.withDayOfMonth(1), today),
                new DashboardRange("Trimestre atual", quarterStart, today),
                new DashboardRange("Ano atual", today.withDayOfYear(1), today)
        );
    }

    private List<Contrato> employeeContractsInPeriod(Funcionario funcionario, DashboardRange range) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionario.getId())
                .filter(contrato -> !contrato.getDataInicio().isBefore(range.start()) && !contrato.getDataInicio().isAfter(range.end()))
                .toList();
    }

    private List<Contrato> employeeContractsInMonth(Funcionario funcionario, YearMonth month) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionario.getId())
                .filter(contrato -> YearMonth.from(contrato.getDataInicio()).equals(month))
                .toList();
    }

    private List<Contrato> employeeContractsInYear(Funcionario funcionario, int year) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == funcionario.getId())
                .filter(contrato -> contrato.getDataInicio().getYear() == year)
                .toList();
    }

    private long employeeClientsInMonth(Funcionario funcionario, YearMonth month) {
        return database.clientes().stream()
                .filter(cliente -> cliente.getFuncionarioId() == funcionario.getId())
                .filter(cliente -> YearMonth.from(cliente.getDataCadastro()).equals(month))
                .count();
    }

    private long employeeClientsInYear(Funcionario funcionario, int year) {
        return database.clientes().stream()
                .filter(cliente -> cliente.getFuncionarioId() == funcionario.getId())
                .filter(cliente -> cliente.getDataCadastro().getYear() == year)
                .count();
    }

    private long employeeStatusCount(StatusContrato statusContrato) {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == loggedUser.getId())
                .filter(contrato -> contrato.getStatus() == statusContrato)
                .count();
    }

    private long employeeStatusCountInPeriod(DashboardRange range, StatusContrato statusContrato) {
        return employeeContractsInPeriod(loggedUser, range).stream()
                .filter(contrato -> contrato.getStatus() == statusContrato)
                .count();
    }

    private BigDecimal employeeRevenueInYear(Funcionario funcionario, int year) {
        return employeeContractsInYear(funcionario, year).stream()
                .map(Contrato::getValorComercialTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LineChart<String, Number> employeeSalesEvolutionChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setMinHeight(280);
        XYChart.Series<String, Number> current = new XYChart.Series<>();
        current.setName(String.valueOf(LocalDate.now().getYear()));
        XYChart.Series<String, Number> previous = new XYChart.Series<>();
        previous.setName(String.valueOf(LocalDate.now().getYear() - 1));
        for (int month = 1; month <= 12; month++) {
            current.getData().add(new XYChart.Data<>(monthLabel(month), employeeMonthlyRevenue(loggedUser, YearMonth.of(LocalDate.now().getYear(), month))));
            previous.getData().add(new XYChart.Data<>(monthLabel(month), employeeMonthlyRevenue(loggedUser, YearMonth.of(LocalDate.now().getYear() - 1, month))));
        }
        chart.getData().setAll(current, previous);
        return chart;
    }

    private BarChart<String, Number> employeeClientsBarChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setMinHeight(280);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        int year = LocalDate.now().getYear();
        for (int month = 1; month <= 12; month++) {
            series.getData().add(new XYChart.Data<>(monthLabel(month), employeeClientsInMonth(loggedUser, YearMonth.of(year, month))));
        }
        chart.getData().setAll(series);
        return chart;
    }

    private BarChart<String, Number> employeeContractsStatusChart(List<Contrato> contracts) {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setMinHeight(280);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.getData().add(new XYChart.Data<>("Ativos", contracts.stream().filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO).count()));
        series.getData().add(new XYChart.Data<>("Renovados", contracts.stream().filter(contrato -> contrato.getStatus() == StatusContrato.RENOVADO).count()));
        series.getData().add(new XYChart.Data<>("Vencidos", contracts.stream().filter(contrato -> contrato.getStatus() == StatusContrato.VENCIDO).count()));
        series.getData().add(new XYChart.Data<>("Encerrados", 0));
        chart.getData().setAll(series);
        return chart;
    }

    private PieChart employeePlanDistributionChart(List<Contrato> contracts) {
        ObservableList<PieChart.Data> data = FXCollections.observableArrayList();
        long total = contracts.size();
        for (TipoPlano plano : TipoPlano.values()) {
            long count = contracts.stream().filter(contrato -> contrato.getPlano() == plano).count();
            data.add(new PieChart.Data(displayPlano(plano) + " - " + count + " (" + percentShare(count, total) + ")", count));
        }
        if (data.stream().allMatch(item -> item.getPieValue() == 0)) {
            data.setAll(new PieChart.Data("Sem dados", 1));
        }
        PieChart chart = new PieChart(data);
        chart.setLabelsVisible(true);
        chart.setLegendVisible(false);
        chart.setMinHeight(280);
        return chart;
    }

    private VBox officialGoalPanel() {
        Optional<Meta> meta = commercial.currentGoal(loggedUser.getId());
        BigDecimal reached = dashboardService.valorAlcancadoMeta(loggedUser);
        BigDecimal goal = meta.map(Meta::getValorMeta).orElse(BigDecimal.ZERO);
        BigDecimal remaining = goal.subtract(reached).max(BigDecimal.ZERO);
        double percent = goal.compareTo(BigDecimal.ZERO) == 0 ? 0 : reached.divide(goal, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue();
        BigDecimal projection = projectedMonthlyRevenue(reached);
        ProgressBar progress = new ProgressBar(Math.min(percent / 100, 1));
        progress.setMaxWidth(Double.MAX_VALUE);
        Label title = new Label(meta.map(value -> value.getTipoMeta() + " | " + Formatters.currency(value.getValorMeta())).orElse("Nenhuma meta oficial vigente"));
        title.setWrapText(true);
        Label detail = new Label("Alcancado: " + Formatters.currency(reached)
                + " | Atingido: %.1f%%".formatted(percent)
                + " | Restante: " + Formatters.currency(remaining)
                + " | Projecao: " + Formatters.currency(projection));
        detail.setWrapText(true);
        return new VBox(10, title, progress, detail);
    }

    private VBox personalGoalPanel() {
        YearMonth currentMonth = YearMonth.now();
        Optional<MetaPessoal> meta = personalGoal(currentMonth);
        BigDecimal reached = employeeMonthlyRevenue(loggedUser, currentMonth);
        BigDecimal goal = meta.map(MetaPessoal::getValorMeta).orElse(BigDecimal.ZERO);
        BigDecimal diff = goal.subtract(reached);
        double percent = goal.compareTo(BigDecimal.ZERO) == 0 ? 0 : reached.divide(goal, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue();
        ProgressBar progress = new ProgressBar(Math.min(percent / 100, 1));
        progress.setMaxWidth(Double.MAX_VALUE);
        Label title = new Label(meta.map(value -> "Meta pessoal do mes: " + Formatters.currency(value.getValorMeta())).orElse("Nenhuma meta pessoal definida para este mes"));
        title.setWrapText(true);
        Label detail = new Label("Resultado atual: " + Formatters.currency(reached)
                + " | Atingido: %.1f%%".formatted(percent)
                + " | Diferenca: " + Formatters.currency(diff.abs()));
        detail.setWrapText(true);

        Button save = UiFactory.primaryButton(meta.isPresent() ? "Editar meta pessoal" : "Criar meta pessoal");
        Button remove = UiFactory.secondaryButton("Excluir meta pessoal");
        remove.setDisable(meta.isEmpty());
        save.setOnAction(event -> openPersonalGoalDialog(meta.orElse(null)));
        remove.setOnAction(event -> {
            meta.ifPresent(value -> {
                database.removeMetaPessoal(value, loggedUser.getId());
                setContent("Minha Performance", employeePerformanceDashboard());
            });
        });
        return new VBox(10, title, progress, detail, UiFactory.toolbar(save, remove));
    }

    private Optional<MetaPessoal> personalGoal(YearMonth month) {
        return database.metasPessoais().stream()
                .filter(meta -> meta.getFuncionarioId() == loggedUser.getId())
                .filter(meta -> meta.getMes().equals(month))
                .findFirst();
    }

    private void openPersonalGoalDialog(MetaPessoal meta) {
        boolean editing = meta != null;
        DatePicker month = new DatePicker(editing ? meta.getMes().atDay(1) : YearMonth.now().atDay(1));
        TextField value = MoneyInput.field(editing ? meta.getValorMeta() : BigDecimal.ZERO);
        GridPane form = grid();
        form.addRow(0, new Label("Mes da meta"), month);
        form.addRow(1, new Label("Valor da meta pessoal"), value);
        Dialog<Boolean> dialog = dialog(editing ? "Editar meta pessoal" : "Criar meta pessoal", form);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                YearMonth selectedMonth = YearMonth.from(month.getValue());
                BigDecimal parsedValue = MoneyInput.parse(value.getText());
                if (editing) {
                    meta.setMes(selectedMonth);
                    meta.setValorMeta(parsedValue);
                    database.updateMetaPessoal(meta, loggedUser.getId());
                } else {
                    database.addMetaPessoal(new MetaPessoal(database.nextId(), loggedUser.getId(), selectedMonth, parsedValue), loggedUser.getId());
                }
                setContent("Minha Performance", employeePerformanceDashboard());
                return true;
            } catch (RuntimeException exception) {
                alert("Meta pessoal", "Informe mes e valor corretamente.");
                return false;
            }
        });
        dialog.showAndWait();
    }

    private BarChart<String, Number> employeeGoalsComparisonChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setMinHeight(280);
        BigDecimal official = commercial.currentGoal(loggedUser.getId()).map(Meta::getValorMeta).orElse(BigDecimal.ZERO);
        BigDecimal personal = personalGoal(YearMonth.now()).map(MetaPessoal::getValorMeta).orElse(BigDecimal.ZERO);
        BigDecimal result = employeeMonthlyRevenue(loggedUser, YearMonth.now());
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.getData().add(new XYChart.Data<>("Meta oficial", official));
        series.getData().add(new XYChart.Data<>("Meta pessoal", personal));
        series.getData().add(new XYChart.Data<>("Resultado", result));
        chart.getData().setAll(series);
        return chart;
    }

    private VBox employeeAchievements(List<Contrato> periodContracts) {
        VBox box = new VBox(8);
        box.getStyleClass().add("alert-list");
        YearMonth bestMonth = bestSalesMonth();
        Contrato biggest = database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == loggedUser.getId())
                .max(Comparator.comparing(Contrato::getValorComercialTotal))
                .orElse(null);
        box.getChildren().add(alertItem("Melhor mes de vendas", bestMonth == null ? "Ainda sem vendas registradas" : monthLabel(bestMonth.getMonthValue()) + "/" + bestMonth.getYear() + " com " + Formatters.currency(employeeMonthlyRevenue(loggedUser, bestMonth))));
        box.getChildren().add(alertItem("Maior contrato fechado", biggest == null ? "Ainda sem contratos" : clientName(biggest) + " | " + Formatters.currency(biggest.getValorComercialTotal())));
        box.getChildren().add(alertItem("Total de clientes", String.valueOf(dashboardService.clientesDoFuncionario(loggedUser))));
        box.getChildren().add(alertItem("Total de contratos", String.valueOf(database.contratos().stream().filter(contrato -> contrato.getFuncionarioId() == loggedUser.getId()).count())));
        box.getChildren().add(alertItem("Recorde do periodo", periodContracts.isEmpty() ? "Sem contratos no filtro atual" : periodContracts.size() + " contrato(s) no periodo selecionado"));
        return box;
    }

    private YearMonth bestSalesMonth() {
        return database.contratos().stream()
                .filter(contrato -> contrato.getFuncionarioId() == loggedUser.getId())
                .map(contrato -> YearMonth.from(contrato.getDataInicio()))
                .distinct()
                .max(Comparator.comparing(month -> employeeMonthlyRevenue(loggedUser, month)))
                .orElse(null);
    }

    private BigDecimal projectedMonthlyRevenue(BigDecimal reached) {
        LocalDate today = LocalDate.now();
        int elapsed = Math.max(1, today.getDayOfMonth());
        int monthLength = today.lengthOfMonth();
        return reached.multiply(BigDecimal.valueOf(monthLength)).divide(BigDecimal.valueOf(elapsed), 2, RoundingMode.HALF_UP);
    }

    private HBox meetingAgendaCard(Reuniao reuniao, boolean featured) {
        Label time = new Label(reuniao.getHora().format(DateTimeFormatter.ofPattern("HH:mm")));
        time.getStyleClass().add(featured ? "meeting-time-featured" : "meeting-time");
        Label title = new Label(reuniao.getAssunto());
        title.getStyleClass().add("meeting-title");
        title.setWrapText(true);
        Label detail = new Label(reuniao.getNomePessoa() + " | " + reuniao.getEmpresa() + " | " + reuniao.getLocalOuLink());
        detail.getStyleClass().add("meeting-detail");
        detail.setWrapText(true);
        Label statusLabel = new Label(meetingStatus(reuniao));
        statusLabel.getStyleClass().add("meeting-status");

        VBox text = new VBox(4, title, detail, statusLabel);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox card = new HBox(12, time, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add(featured ? "meeting-card-featured" : "meeting-card");
        card.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openMeetingDialog(reuniao);
            }
        });
        return card;
    }

    private String meetingStatus(Reuniao reuniao) {
        if (reuniao.isRealizada()) {
            return "Finalizada";
        }
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        if (reuniao.getData().equals(today)
                && !now.isBefore(reuniao.getHora())
                && now.isBefore(reuniao.getHora().plusHours(1))) {
            return "Em andamento";
        }
        return "Agendada";
    }

    private boolean meetingUrgent(Reuniao reuniao) {
        if (reuniao.isRealizada() || !reuniao.getData().equals(LocalDate.now())) {
            return false;
        }
        long minutes = ChronoUnit.MINUTES.between(LocalTime.now(), reuniao.getHora());
        return minutes >= 0 && minutes <= 60;
    }

    private Label emptyState(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("empty-state");
        label.setWrapText(true);
        return label;
    }

    private void showPerformanceFuncionario() {
        setContent("Minha Performance", employeePerformanceDashboard());
    }

    private void showClientes() {
        clienteSearch = UiFactory.searchField("Pesquisar por nome, CPF, telefone, e-mail ou empresa");
        clienteTable = clientesTable(clienteService.visibleClients(loggedUser));
        clienteSearch.textProperty().addListener((obs, old, value) -> refreshClientes());

        Button novo = UiFactory.primaryButton("Novo cliente");
        novo.setOnAction(event -> openClientDialog(null));
        Button editar = UiFactory.secondaryButton("Editar cliente");
        editar.setOnAction(event -> {
            Cliente selected = clienteTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                alert("Clientes", "Selecione um cliente.");
                return;
            }
            openClientDialog(selected);
        });

        setContent("Clientes", new VBox(12, UiFactory.toolbar(clienteSearch, novo, editar), UiFactory.section("Clientes cadastrados", clienteTable)));
    }

    private TableView<Cliente> clientesTable(List<Cliente> clients) {
        TableView<Cliente> table = new TableView<>(FXCollections.observableArrayList(clients));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Nome", Cliente::getNome),
                column("CPF", Cliente::getCpf),
                column("Telefone", Cliente::getTelefone),
                column("E-mail", Cliente::getEmail),
                column("Empresa", Cliente::getEmpresa),
                column("Funcionario", item -> database.findFuncionario(item.getFuncionarioId()).map(Funcionario::getNome).orElse("-")));
        table.setMinHeight(520);
        return table;
    }

    private void refreshClientes() {
        if (clienteTable != null) {
            clienteTable.setItems(FXCollections.observableArrayList(clienteService.search(loggedUser, clienteSearch.getText())));
        }
    }

    private void openClientDialog(Cliente cliente) {
        boolean editing = cliente != null;
        TextField nome = new TextField(editing ? cliente.getNome() : "");
        TextField cpf = new TextField(editing ? cliente.getCpf() : "");
        TextField telefone = new TextField(editing ? cliente.getTelefone() : "");
        TextField email = new TextField(editing ? cliente.getEmail() : "");
        TextField empresa = new TextField(editing ? cliente.getEmpresa() : "");

        GridPane form = grid();
        form.addRow(0, new Label("Nome completo"), nome, new Label("CPF"), cpf);
        form.addRow(1, new Label("Telefone"), telefone, new Label("E-mail"), email);
        form.addRow(2, new Label("Empresa"), empresa);

        Dialog<Boolean> dialog = dialog(editing ? "Editar cliente" : "Novo cliente", form);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                if (editing) {
                    clienteService.updateClient(loggedUser, cliente, nome.getText(), cpf.getText(), telefone.getText(), email.getText(), empresa.getText());
                } else {
                    clienteService.createClient(loggedUser, nome.getText(), cpf.getText(), telefone.getText(), email.getText(), empresa.getText());
                }
                refreshClientes();
                status.setText(editing ? "Cliente editado" : "Cliente cadastrado");
                return true;
            } catch (RuntimeException exception) {
                alert("Cliente", exception.getMessage());
                return false;
            }
        });
        dialog.showAndWait();
    }

    private void showContratos() {
        contratoTable = contractsTable(contratoService.visibleContracts(loggedUser));
        Button novo = UiFactory.primaryButton("Novo contrato");
        novo.setOnAction(event -> openContractDialog(null));
        Button editar = UiFactory.secondaryButton("Editar contrato");
        editar.setOnAction(event -> {
            Contrato selected = contratoTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                alert("Contratos", "Selecione um contrato.");
                return;
            }
            openContractDialog(selected);
        });
        Button renovar = UiFactory.secondaryButton("Renovar");
        renovar.setOnAction(event -> renewSelectedContract());
        setContent("Contratos", new VBox(12, UiFactory.toolbar(novo, editar, renovar), UiFactory.section("Contratos", contratoTable)));
    }

    private void showReunioes() {
        LocalDate[] anchor = {LocalDate.now()};
        ComboBox<Funcionario> funcionarioFilter = employeeComboWithAll();
        if (loggedUser.getPerfil() == Perfil.FUNCIONARIO) {
            funcionarioFilter.setItems(FXCollections.observableArrayList(loggedUser));
            funcionarioFilter.getSelectionModel().select(loggedUser);
            funcionarioFilter.setDisable(true);
        }
        TextField search = UiFactory.searchField("Filtrar por pessoa, empresa, assunto ou local");
        TabPane calendarTabs = new TabPane();
        calendarTabs.getStyleClass().add("calendar-tabs");

        Button nova = UiFactory.primaryButton("Nova reunião");
        nova.setOnAction(event -> openMeetingDialog(null, anchor[0], LocalTime.of(9, 0)));
        Button editar = UiFactory.secondaryButton("Editar reunião");
        editar.setOnAction(event -> {
            Reuniao selected = reuniaoTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                alert("Reuniões", "Selecione uma reunião.");
                return;
            }
            openMeetingDialog(selected);
        });
        Button remover = UiFactory.secondaryButton("Remover reunião");
        remover.setOnAction(event -> {
            Reuniao selected = reuniaoTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                alert("Reuniões", "Selecione uma reunião.");
                return;
            }
            reuniaoService.delete(loggedUser, selected);
            refreshReunioes();
            showReunioes();
            status.setText("Reunião removida");
        });
        Button hoje = UiFactory.secondaryButton("Hoje");
        Button anterior = UiFactory.secondaryButton("<");
        Button proximo = UiFactory.secondaryButton(">");

        Runnable refreshCalendar = () -> {
            List<Reuniao> filteredMeetings = filteredMeetings(funcionarioFilter.getValue(), search.getText());
            reuniaoTable = reunioesTable(filteredMeetings);
            calendarTabs.getTabs().setAll(
                    new Tab("Mês", monthCalendar(anchor[0], filteredMeetings)),
                    new Tab("Semana", weekCalendar(anchor[0], filteredMeetings)),
                    new Tab("Dia", dayCalendar(anchor[0], filteredMeetings))
            );
            calendarTabs.getTabs().forEach(tab -> tab.setClosable(false));
        };

        hoje.setOnAction(event -> {
            anchor[0] = LocalDate.now();
            refreshCalendar.run();
        });
        anterior.setOnAction(event -> {
            anchor[0] = switch (calendarTabs.getSelectionModel().getSelectedIndex()) {
                case 1 -> anchor[0].minusWeeks(1);
                case 2 -> anchor[0].minusDays(1);
                default -> anchor[0].minusMonths(1);
            };
            refreshCalendar.run();
        });
        proximo.setOnAction(event -> {
            anchor[0] = switch (calendarTabs.getSelectionModel().getSelectedIndex()) {
                case 1 -> anchor[0].plusWeeks(1);
                case 2 -> anchor[0].plusDays(1);
                default -> anchor[0].plusMonths(1);
            };
            refreshCalendar.run();
        });
        funcionarioFilter.setOnAction(event -> refreshCalendar.run());
        search.textProperty().addListener((obs, oldValue, newValue) -> refreshCalendar.run());

        Label note = new Label("Cada reunião custa R$ 35,00 para o dono da empresa e o funcionário responsável recebe R$ 35,00. Horários tratados pelo horário de Brasília.");
        note.getStyleClass().add("app-subtitle");
        note.setWrapText(true);
        refreshCalendar.run();
        HBox filters = UiFactory.toolbar(anterior, hoje, proximo, new Separator(), new Label("Funcionário"), funcionarioFilter, search, nova, editar, remover);
        filters.getStyleClass().add("dashboard-filter-bar");
        setContent("Reuniões", new VBox(12, note, filters, calendarTabs, UiFactory.section("Lista de apoio", reuniaoTable)));
    }

    private TableView<Reuniao> reunioesTable() {
        return reunioesTable(reuniaoService.visibleMeetings(loggedUser));
    }

    private TableView<Reuniao> reunioesTable(List<Reuniao> meetings) {
        TableView<Reuniao> table = new TableView<>(FXCollections.observableArrayList(meetings));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setEditable(true);

        TableColumn<Reuniao, Boolean> realizada = new TableColumn<>("Realizada");
        realizada.setCellValueFactory(cell -> {
            Reuniao reuniao = cell.getValue();
            SimpleBooleanProperty property = new SimpleBooleanProperty(reuniao.isRealizada());
            property.addListener((obs, oldValue, newValue) -> updateMeetingStatus(reuniao, newValue));
            return property;
        });
        realizada.setCellFactory(CheckBoxTableCell.forTableColumn(realizada));
        realizada.setEditable(true);

        table.getColumns().setAll(
                column("Pessoa", Reuniao::getNomePessoa),
                column("Empresa", Reuniao::getEmpresa),
                column("Assunto", Reuniao::getAssunto),
                column("Local/link", Reuniao::getLocalOuLink),
                column("Dia", item -> Formatters.date(item.getData())),
                column("Hora", item -> item.getHora().format(DateTimeFormatter.ofPattern("HH:mm"))),
                realizada,
                column("Status", this::meetingStatus),
                column("Funcionário", item -> database.findFuncionario(item.getFuncionarioId()).map(Funcionario::getNome).orElse("-")),
                column("Custo dono", item -> Formatters.currency(item.getValorDono())),
                column("Recebe funcionario", item -> Formatters.currency(item.getValorFuncionario())));
        table.setMinHeight(320);
        return table;
    }

    private List<Reuniao> filteredMeetings(Funcionario funcionario, String search) {
        String query = search == null ? "" : search.trim().toLowerCase();
        return reuniaoService.visibleMeetings(loggedUser).stream()
                .filter(reuniao -> funcionario == null || reuniao.getFuncionarioId() == funcionario.getId())
                .filter(reuniao -> query.isBlank()
                        || reuniao.getNomePessoa().toLowerCase().contains(query)
                        || reuniao.getEmpresa().toLowerCase().contains(query)
                        || reuniao.getAssunto().toLowerCase().contains(query)
                        || reuniao.getLocalOuLink().toLowerCase().contains(query))
                .toList();
    }

    private GridPane monthCalendar(LocalDate anchor, List<Reuniao> meetings) {
        YearMonth month = YearMonth.from(anchor);
        GridPane grid = calendarGrid();
        String[] days = {"Seg", "Ter", "Qua", "Qui", "Sex", "Sab", "Dom"};
        for (int col = 0; col < days.length; col++) {
            Label label = new Label(days[col]);
            label.getStyleClass().add("calendar-header");
            grid.add(label, col, 0);
        }

        LocalDate first = month.atDay(1);
        int firstColumn = first.getDayOfWeek().getValue() - 1;
        int row = 1;
        int col = firstColumn;
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            VBox cell = calendarDayCell(date, meetings.stream().filter(reuniao -> reuniao.getData().equals(date)).toList());
            grid.add(cell, col, row);
            col++;
            if (col == 7) {
                col = 0;
                row++;
            }
        }
        return grid;
    }

    private VBox calendarDayCell(LocalDate date, List<Reuniao> meetings) {
        Label day = new Label(String.valueOf(date.getDayOfMonth()));
        day.getStyleClass().add(date.equals(LocalDate.now()) ? "calendar-day-number-today" : "calendar-day-number");
        Label count = new Label(meetings.size() + " reuniao(oes)");
        count.getStyleClass().add("calendar-count");
        VBox cell = new VBox(6, day, count);
        cell.getStyleClass().add("calendar-day-cell");
        cell.setMinHeight(120);
        cell.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openMeetingDialog(null, date, LocalTime.of(9, 0));
            }
        });
        setupMeetingDrop(cell, date, null);
        meetings.stream().limit(4).forEach(reuniao -> cell.getChildren().add(calendarMeetingChip(reuniao)));
        if (meetings.size() > 4) {
            Label more = new Label("+" + (meetings.size() - 4) + " outras");
            more.getStyleClass().add("calendar-more");
            cell.getChildren().add(more);
        }
        return cell;
    }

    private GridPane weekCalendar(LocalDate anchor, List<Reuniao> meetings) {
        LocalDate start = anchor.minusDays(anchor.getDayOfWeek().getValue() - 1);
        GridPane grid = calendarGrid();
        grid.add(new Label("Hora"), 0, 0);
        for (int day = 0; day < 7; day++) {
            LocalDate date = start.plusDays(day);
            Label label = new Label(dayName(date) + "\n" + Formatters.date(date));
            label.getStyleClass().add("calendar-header");
            label.setWrapText(true);
            grid.add(label, day + 1, 0);
        }
        for (int hour = 8; hour <= 19; hour++) {
            int currentHour = hour;
            Label hourLabel = new Label("%02d:00".formatted(hour));
            hourLabel.getStyleClass().add("calendar-hour");
            grid.add(hourLabel, 0, hour - 7);
            for (int day = 0; day < 7; day++) {
                LocalDate date = start.plusDays(day);
                LocalTime time = LocalTime.of(hour, 0);
                VBox slot = calendarSlot(date, time, meetings.stream()
                        .filter(reuniao -> reuniao.getData().equals(date) && reuniao.getHora().getHour() == currentHour)
                        .toList());
                grid.add(slot, day + 1, hour - 7);
            }
        }
        return grid;
    }

    private VBox dayCalendar(LocalDate anchor, List<Reuniao> meetings) {
        VBox day = new VBox(8);
        day.getStyleClass().add("day-calendar");
        Label title = new Label("Agenda de " + Formatters.date(anchor));
        title.getStyleClass().add("section-title");
        day.getChildren().add(title);
        for (int hour = 8; hour <= 19; hour++) {
            int currentHour = hour;
            LocalTime time = LocalTime.of(hour, 0);
            HBox row = new HBox(10);
            row.getStyleClass().add("day-slot-row");
            Label hourLabel = new Label("%02d:00".formatted(hour));
            hourLabel.getStyleClass().add("calendar-hour");
            VBox slot = calendarSlot(anchor, time, meetings.stream()
                    .filter(reuniao -> reuniao.getData().equals(anchor) && reuniao.getHora().getHour() == currentHour)
                    .toList());
            HBox.setHgrow(slot, Priority.ALWAYS);
            row.getChildren().addAll(hourLabel, slot);
            day.getChildren().add(row);
        }
        return day;
    }

    private VBox calendarSlot(LocalDate date, LocalTime time, List<Reuniao> meetings) {
        VBox slot = new VBox(6);
        slot.getStyleClass().add(meetings.size() > 1 ? "calendar-slot-conflict" : "calendar-slot");
        slot.setMinHeight(70);
        slot.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openMeetingDialog(null, date, time);
            }
        });
        setupMeetingDrop(slot, date, time);
        if (meetings.isEmpty()) {
            Label available = new Label("Disponivel");
            available.getStyleClass().add("calendar-available");
            slot.getChildren().add(available);
        } else {
            meetings.forEach(reuniao -> slot.getChildren().add(calendarMeetingChip(reuniao)));
        }
        return slot;
    }

    private Label calendarMeetingChip(Reuniao reuniao) {
        Label chip = new Label(reuniao.getHora().format(DateTimeFormatter.ofPattern("HH:mm")) + " - " + reuniao.getAssunto() + " | " + reuniao.getNomePessoa());
        chip.getStyleClass().add(reuniao.isRealizada() ? "meeting-chip-done" : meetingUrgent(reuniao) ? "meeting-chip-urgent" : "meeting-chip");
        chip.setWrapText(true);
        chip.setMaxWidth(Double.MAX_VALUE);
        chip.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openMeetingDialog(reuniao);
            }
            event.consume();
        });
        chip.setOnDragDetected(event -> {
            Dragboard dragboard = chip.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(String.valueOf(reuniao.getId()));
            dragboard.setContent(content);
            event.consume();
        });
        return chip;
    }

    private void setupMeetingDrop(Parent target, LocalDate date, LocalTime time) {
        target.setOnDragOver(event -> {
            if (event.getDragboard().hasString()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        target.setOnDragDropped(event -> {
            Dragboard dragboard = event.getDragboard();
            boolean success = false;
            if (dragboard.hasString()) {
                try {
                    int meetingId = Integer.parseInt(dragboard.getString());
                    Optional<Reuniao> meeting = reuniaoService.visibleMeetings(loggedUser).stream()
                            .filter(reuniao -> reuniao.getId() == meetingId)
                            .findFirst();
                    if (meeting.isPresent()) {
                        reuniaoService.reschedule(loggedUser, meeting.get(), date, time == null ? meeting.get().getHora() : time);
                        status.setText("Reuniao remarcada para " + Formatters.date(date));
                        showReunioes();
                        success = true;
                    }
                } catch (RuntimeException exception) {
                    alert("Reunioes", exception.getMessage());
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }

    private GridPane calendarGrid() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("calendar-grid");
        grid.setHgap(8);
        grid.setVgap(8);
        for (int index = 0; index < 8; index++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(index == 0 ? 8 : 13.14);
            column.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(column);
        }
        for (int index = 0; index < 14; index++) {
            RowConstraints row = new RowConstraints();
            row.setVgrow(Priority.ALWAYS);
            grid.getRowConstraints().add(row);
        }
        return grid;
    }

    private void openMeetingDialog(Reuniao reuniao) {
        openMeetingDialog(reuniao, LocalDate.now(), LocalTime.of(9, 0));
    }

    private void openMeetingDialog(Reuniao reuniao, LocalDate defaultDate, LocalTime defaultTime) {
        boolean editing = reuniao != null;
        ComboBox<Funcionario> responsavel = employeeCombo();
        if (loggedUser.getPerfil() == Perfil.FUNCIONARIO) {
            responsavel.setItems(FXCollections.observableArrayList(loggedUser));
            responsavel.getSelectionModel().select(loggedUser);
            responsavel.setDisable(true);
        } else if (editing) {
            database.findFuncionario(reuniao.getFuncionarioId()).ifPresent(value -> responsavel.getSelectionModel().select(value));
        }

        TextField pessoa = new TextField(editing ? reuniao.getNomePessoa() : "");
        pessoa.setPromptText("Nome da pessoa");
        TextField empresa = new TextField(editing ? reuniao.getEmpresa() : "");
        empresa.setPromptText("Empresa");
        TextField assunto = new TextField(editing ? reuniao.getAssunto() : "Reuniao comercial");
        assunto.setPromptText("Assunto da reuniao");
        TextField localOuLink = new TextField(editing ? reuniao.getLocalOuLink() : "");
        localOuLink.setPromptText("Local ou link da reuniao");
        DatePicker data = new DatePicker(editing ? reuniao.getData() : defaultDate);
        TextField hora = new TextField(editing ? reuniao.getHora().format(DateTimeFormatter.ofPattern("HH:mm")) : defaultTime.format(DateTimeFormatter.ofPattern("HH:mm")));
        hora.setPromptText("HH:mm");

        Label value = new Label("Valor fixo: " + Formatters.currency(Reuniao.VALOR_FIXO));
        value.getStyleClass().add("app-subtitle");

        GridPane form = grid();
        form.addRow(0, new Label("Funcionario"), responsavel);
        form.addRow(1, new Label("Pessoa"), pessoa, new Label("Empresa"), empresa);
        form.addRow(2, new Label("Assunto"), assunto, new Label("Local/link"), localOuLink);
        form.addRow(3, new Label("Dia"), data, new Label("Hora"), hora);
        form.addRow(4, value);

        Dialog<Boolean> dialog = dialog(editing ? "Editar reuniao" : "Nova reuniao", form);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                LocalTime parsedTime = parseTime(hora.getText());
                if (editing) {
                    reuniaoService.update(loggedUser, reuniao, responsavel.getValue(), pessoa.getText(), empresa.getText(), assunto.getText(), localOuLink.getText(), data.getValue(), parsedTime);
                } else {
                    reuniaoService.schedule(loggedUser, responsavel.getValue(), pessoa.getText(), empresa.getText(), assunto.getText(), localOuLink.getText(), data.getValue(), parsedTime);
                }
                refreshReunioes();
                status.setText((editing ? "Reuniao editada" : "Reuniao agendada") + " para "
                        + data.getValue().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " as "
                        + parsedTime.format(DateTimeFormatter.ofPattern("HH:mm")) + " (horario de Brasilia)");
                Platform.runLater(this::checkMeetingAlerts);
                return true;
            } catch (RuntimeException exception) {
                alert("Reunioes", exception.getMessage());
                return false;
            }
        });
        dialog.showAndWait();
    }

    private void refreshReunioes() {
        if (reuniaoTable != null) {
            reuniaoTable.setItems(FXCollections.observableArrayList(reuniaoService.visibleMeetings(loggedUser)));
        }
    }

    private void updateMeetingStatus(Reuniao reuniao, boolean realizada) {
        try {
            reuniaoService.markRealizada(loggedUser, reuniao, realizada);
            status.setText(realizada ? "Reuniao marcada como realizada" : "Reuniao marcada como nao realizada");
            refreshReunioes();
        } catch (RuntimeException exception) {
            alert("Reunioes", exception.getMessage());
            refreshReunioes();
        }
    }

    private void startMeetingAlertMonitor() {
        if (meetingAlertTimeline != null) {
            return;
        }
        Platform.runLater(this::checkMeetingAlerts);
        meetingAlertTimeline = new Timeline(new KeyFrame(Duration.seconds(15), event -> checkMeetingAlerts()));
        meetingAlertTimeline.setCycleCount(Timeline.INDEFINITE);
        meetingAlertTimeline.play();
    }

    private void stopMeetingAlertMonitor() {
        if (meetingAlertTimeline != null) {
            meetingAlertTimeline.stop();
            meetingAlertTimeline = null;
        }
    }

    private void checkMeetingAlerts() {
        List<Reuniao> alerts = reuniaoService.upcomingFiveMinuteAlerts(loggedUser);
        for (Reuniao reuniao : alerts) {
            if (meetingAlertsShownThisSession.contains(reuniao.getId())) {
                continue;
            }
            try {
                showMeetingAlert(reuniao);
                meetingAlertsShownThisSession.add(reuniao.getId());
                reuniaoService.markFiveMinuteAlertSent(loggedUser, reuniao);
                status.setText("Alerta de reuniao exibido para " + reuniao.getNomePessoa());
            } catch (RuntimeException exception) {
                SystemLogService.error("Falha ao exibir alerta de reuniao", exception);
                status.setText("Nao foi possivel exibir alerta de reuniao: " + exception.getMessage());
            }
        }
        if (!alerts.isEmpty()) {
            refreshReunioes();
        }
    }

    private void showMeetingAlert(Reuniao reuniao) {
        String horario = reuniao.getHora().format(DateTimeFormatter.ofPattern("HH:mm"));
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Reuniao em 5 minutos");
        alert.setHeaderText("Reuniao em 5 minutos");
        alert.setContentText("A reuniao com " + reuniao.getNomePessoa() + " (" + reuniao.getEmpresa() + ") comeca as "
                + horario + " no horario de Brasilia.");
        if (scene != null && scene.getWindow() != null) {
            alert.initOwner(scene.getWindow());
        }
        alert.show();
    }

    private TableView<Contrato> contractsTable(List<Contrato> contracts) {
        TableView<Contrato> table = new TableView<>(FXCollections.observableArrayList(contracts));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Cliente", item -> database.findCliente(item.getClienteId()).map(Cliente::getNome).orElse("-")),
                column("Plano", item -> displayPlano(item.getPlano())),
                column("Cobranca", Contrato::getTipoCobrancaResumo),
                column("Mensal", item -> Formatters.currency(item.getValorMensal())),
                column("Unico", item -> Formatters.currency(item.getValorUnico())),
                column("Total comercial", item -> Formatters.currency(item.getValorComercialTotal())),
                column("Inicio", item -> Formatters.date(item.getDataInicio())),
                column("Vencimento", item -> Formatters.date(item.getDataFim())),
                column("Status", item -> displayStatus(item.getStatus())),
                column("Funcionario", item -> database.findFuncionario(item.getFuncionarioId()).map(Funcionario::getNome).orElse("-")));
        table.setMinHeight(520);
        return table;
    }

    private void openContractDialog(Contrato contrato) {
        boolean editing = contrato != null;
        List<Cliente> visibleClients = clienteService.visibleClients(loggedUser);
        if (!editing && visibleClients.isEmpty()) {
            alert("Contratos", "Cadastre um cliente antes de criar um contrato.");
            return;
        }
        ComboBox<Cliente> cliente = new ComboBox<>(FXCollections.observableArrayList(visibleClients));
        if (editing) {
            database.findCliente(contrato.getClienteId()).ifPresent(value -> cliente.getSelectionModel().select(value));
            cliente.setDisable(true);
        } else {
            cliente.getSelectionModel().selectFirst();
        }
        ComboBox<TipoPlano> plano = new ComboBox<>(FXCollections.observableArrayList(TipoPlano.values()));
        plano.getSelectionModel().select(editing ? contrato.getPlano() : TipoPlano.PLUS);
        TextField valorMensal = MoneyInput.field(editing ? contrato.getValorMensal() : BigDecimal.ZERO);
        TextField valorUnico = MoneyInput.field(editing ? contrato.getValorUnico() : BigDecimal.ZERO);
        DatePicker inicio = new DatePicker(editing ? contrato.getDataInicio() : LocalDate.now());
        DatePicker vencimento = new DatePicker(editing ? contrato.getDataFim() : LocalDate.now().plusYears(1));
        TextArea observacoes = new TextArea(editing ? contrato.getObservacoes() : "");
        observacoes.setPrefRowCount(3);

        GridPane form = grid();
        Label hint = new Label("Selecione um cliente cadastrado e vincule o plano contratado.");
        hint.getStyleClass().add("app-subtitle");
        form.addRow(0, new Label("Cliente"), cliente);
        form.addRow(1, new Label("Plano"), plano);
        form.addRow(2, new Label("Valor mensal"), valorMensal, new Label("Valor unico"), valorUnico);
        form.addRow(3, new Label("Inicio"), inicio, new Label("Vencimento"), vencimento);
        form.addRow(4, new Label("Observacoes"), observacoes);

        Dialog<Boolean> dialog = dialog(editing ? "Editar contrato" : "Novo contrato", new VBox(10, hint, form));
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                if (editing) {
                    contratoService.updateContract(loggedUser, contrato, plano.getValue(), MoneyInput.optionalValue(valorMensal.getText()), MoneyInput.optionalValue(valorUnico.getText()), inicio.getValue(), vencimento.getValue(), observacoes.getText());
                } else {
                    contratoService.createContract(loggedUser, cliente.getValue(), plano.getValue(), MoneyInput.optionalValue(valorMensal.getText()), MoneyInput.optionalValue(valorUnico.getText()), inicio.getValue(), vencimento.getValue(), observacoes.getText());
                }
                refreshContratos();
                status.setText(editing ? "Contrato editado" : "Contrato cadastrado");
                return true;
            } catch (RuntimeException exception) {
                alert("Contrato", exception.getMessage());
                return false;
            }
        });
        dialog.showAndWait();
    }

    private void refreshContratos() {
        if (contratoTable != null) {
            contratoTable.setItems(FXCollections.observableArrayList(contratoService.visibleContracts(loggedUser)));
        }
    }

    private void renewSelectedContract() {
        Contrato selected = contratoTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            alert("Contratos", "Selecione um contrato.");
            return;
        }
        try {
            contratoService.renewContract(loggedUser, selected);
            refreshContratos();
            status.setText("Contrato renovado");
        } catch (RuntimeException exception) {
            alert("Contratos", exception.getMessage());
        }
    }

    private void showFuncionarios() {
        if (!permissions.canManageEmployees(loggedUser.getPerfil())) {
            deny();
            return;
        }
        funcionarioTable = funcionariosTable();
        Button novo = UiFactory.primaryButton("Novo funcionario");
        novo.setOnAction(event -> openEmployeeDialog(null));
        Button editar = UiFactory.secondaryButton("Editar");
        editar.setOnAction(event -> {
            Funcionario selected = funcionarioTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                alert("Funcionarios", "Selecione um funcionario.");
                return;
            }
            openEmployeeDialog(selected);
        });
        Button excluir = UiFactory.secondaryButton("Desativar");
        excluir.setOnAction(event -> deactivateEmployee());
        setContent("Funcionarios", new VBox(12, UiFactory.toolbar(novo, editar, excluir), UiFactory.section("Equipe", funcionarioTable)));
    }

    private TableView<Funcionario> funcionariosTable() {
        TableView<Funcionario> table = new TableView<>(FXCollections.observableArrayList(database.funcionarios()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Nome", Funcionario::getNome),
                column("Usuario", Funcionario::getUsuario),
                column("Perfil", item -> displayPerfil(item.getPerfil())),
                column("Ativo", item -> item.isAtivo() ? "Sim" : "Nao"));
        table.setMinHeight(520);
        return table;
    }

    private void openEmployeeDialog(Funcionario funcionario) {
        boolean editing = funcionario != null;
        TextField nome = new TextField(editing ? funcionario.getNome() : "");
        TextField usuario = new TextField(editing ? funcionario.getUsuario() : "");
        PasswordField senha = new PasswordField();
        senha.setPromptText(editing ? "Deixe em branco para manter" : "Senha inicial");
        ComboBox<Perfil> perfil = new ComboBox<>(FXCollections.observableArrayList(Perfil.values()));
        perfil.getSelectionModel().select(editing ? funcionario.getPerfil() : Perfil.FUNCIONARIO);
        CheckBox ativo = new CheckBox("Ativo");
        ativo.setSelected(!editing || funcionario.isAtivo());

        GridPane form = grid();
        form.addRow(0, new Label("Nome"), nome, new Label("Usuario"), usuario);
        form.addRow(1, new Label("Senha"), senha, new Label("Perfil"), perfil);
        form.addRow(2, ativo);

        Dialog<Boolean> dialog = dialog(editing ? "Editar funcionario" : "Novo funcionario", form);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                saveEmployee(funcionario, nome.getText(), usuario.getText(), senha.getText(), perfil.getValue(), ativo.isSelected());
                refreshFuncionarios();
                return true;
            } catch (RuntimeException exception) {
                alert("Funcionarios", exception.getMessage());
                return false;
            }
        });
        dialog.showAndWait();
    }

    private void saveEmployee(Funcionario funcionario, String nome, String usuario, String senha, Perfil perfil, boolean ativo) {
        funcionarioService.save(loggedUser, funcionario, nome, usuario, senha, perfil, ativo);
        status.setText("Funcionario salvo");
    }

    private void deactivateEmployee() {
        Funcionario selected = funcionarioTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            alert("Funcionarios", "Selecione um funcionario.");
            return;
        }
        try {
            funcionarioService.deactivate(loggedUser, selected);
        } catch (RuntimeException exception) {
            alert("Funcionarios", exception.getMessage());
            return;
        }
        refreshFuncionarios();
    }

    private void refreshFuncionarios() {
        if (funcionarioTable != null) {
            funcionarioTable.setItems(FXCollections.observableArrayList(database.funcionarios()));
        }
    }

    private void showMetasComissoes() {
        if (!permissions.canManageCommercialRules(loggedUser.getPerfil())) {
            deny();
            return;
        }
        ComboBox<Funcionario> funcionario = employeeCombo();
        ComboBox<TipoMeta> tipoMeta = new ComboBox<>(FXCollections.observableArrayList(TipoMeta.values()));
        tipoMeta.getSelectionModel().selectFirst();
        TextField valorMeta = MoneyInput.field(BigDecimal.ZERO);
        DatePicker inicioMeta = new DatePicker(LocalDate.now().withDayOfMonth(1));
        DatePicker fimMeta = new DatePicker(LocalDate.now().withDayOfMonth(1).plusMonths(1).minusDays(1));
        Button salvarMeta = UiFactory.primaryButton("Salvar Meta");
        salvarMeta.setOnAction(event -> {
            try {
                database.addMeta(new Meta(database.nextId(), funcionario.getValue().getId(), tipoMeta.getValue(), MoneyInput.parse(valorMeta.getText()), inicioMeta.getValue(), fimMeta.getValue()), loggedUser.getId());
                showMetasComissoes();
            } catch (RuntimeException exception) {
                alert("Metas", "Preencha a meta corretamente.");
            }
        });

        ComboBox<TipoComissao> tipoComissao = new ComboBox<>(FXCollections.observableArrayList(TipoComissao.values()));
        tipoComissao.getSelectionModel().selectFirst();
        TextField valorComissao = new TextField();
        valorComissao.setPromptText("Ex.: 5 para percentual ou 100 para fixa");
        DatePicker inicioComissao = new DatePicker(LocalDate.now());
        DatePicker fimComissao = new DatePicker();
        Button salvarComissao = UiFactory.primaryButton("Salvar Comissão");
        salvarComissao.setOnAction(event -> {
            try {
                database.addComissao(new Comissao(database.nextId(), funcionario.getValue().getId(), tipoComissao.getValue(), MoneyInput.parse(valorComissao.getText()), inicioComissao.getValue(), fimComissao.getValue()), loggedUser.getId());
                showMetasComissoes();
            } catch (RuntimeException exception) {
                alert("Comissoes", "Preencha a comissao corretamente.");
            }
        });

        GridPane metaForm = grid();
        metaForm.addRow(0, new Label("Funcionário"), funcionario);
        metaForm.addRow(1, new Label("Tipo de meta"), tipoMeta, new Label("Valor da meta"), valorMeta);
        metaForm.addRow(2, new Label("Data inicio"), inicioMeta, new Label("Data fim"), fimMeta, salvarMeta);

        ComboBox<Funcionario> funcionarioComissao = employeeCombo();
        GridPane commissionForm = grid();
        commissionForm.addRow(0, new Label("Funcionário"), funcionarioComissao);
        commissionForm.addRow(1, new Label("Tipo de comissão"), tipoComissao, new Label("Valor"), valorComissao);
        commissionForm.addRow(2, new Label("Data inicio"), inicioComissao, new Label("Data fim"), fimComissao, salvarComissao);
        salvarComissao.setOnAction(event -> {
            try {
                database.addComissao(new Comissao(database.nextId(), funcionarioComissao.getValue().getId(), tipoComissao.getValue(), MoneyInput.parse(valorComissao.getText()), inicioComissao.getValue(), fimComissao.getValue()), loggedUser.getId());
                showMetasComissoes();
            } catch (RuntimeException exception) {
                alert("Comissoes", "Preencha a comissao corretamente.");
            }
        });

        metaTable = metasTable();
        comissaoTable = comissoesTable();
        Button removerMeta = UiFactory.secondaryButton("Remover meta selecionada");
        removerMeta.setOnAction(event -> {
            Meta selected = metaTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                database.removeMeta(selected, loggedUser.getId());
                showMetasComissoes();
            }
        });
        Button removerComissao = UiFactory.secondaryButton("Remover comissao selecionada");
        removerComissao.setOnAction(event -> {
            Comissao selected = comissaoTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                database.removeComissao(selected, loggedUser.getId());
                showMetasComissoes();
            }
        });

        setContent("Metas e Comissoes", new VBox(14,
                chartRow(
                UiFactory.section("Definição de Meta", metaForm),
                UiFactory.section("Definição de Comissão", commissionForm)),
                UiFactory.section("Alertas inteligentes", goalAlertsPanel()),
                UiFactory.section("Acompanhamento de metas por funcionário", goalTrackingPanel()),
                UiFactory.toolbar(removerMeta, removerComissao),
                chartRow(UiFactory.section("Histórico de metas", metaTable), UiFactory.section("Histórico de comissões", comissaoTable)),
                UiFactory.section("Auditoria de alterações de metas", metaAuditTable())));
    }

    private TilePane goalTrackingPanel() {
        TilePane pane = new TilePane(14, 14);
        pane.setPrefColumns(3);
        pane.getStyleClass().add("kpi-grid");
        database.funcionarios().stream()
                .filter(funcionario -> funcionario.isAtivo() && funcionario.getPerfil() == Perfil.FUNCIONARIO)
                .forEach(funcionario -> pane.getChildren().add(goalEmployeeCard(funcionario)));
        return pane;
    }

    private VBox goalEmployeeCard(Funcionario funcionario) {
        Optional<Meta> meta = commercial.currentGoal(funcionario.getId());
        BigDecimal sold = meta
                .map(value -> value.getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS
                        ? BigDecimal.valueOf(commercial.contractsByEmployeeInPeriod(funcionario.getId(), value.getDataInicio(), value.getDataFim()))
                        : commercial.revenueByEmployeeInPeriod(funcionario.getId(), value.getDataInicio(), value.getDataFim()))
                .orElse(commercial.revenueByEmployee(funcionario.getId()));
        BigDecimal goal = meta.map(Meta::getValorMeta).orElse(BigDecimal.ZERO);
        BigDecimal remaining = goal.subtract(sold).max(BigDecimal.ZERO);
        double percent = goal.compareTo(BigDecimal.ZERO) == 0 ? 0 : sold.divide(goal, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue();
        ProgressBar progress = new ProgressBar(Math.min(percent / 100, 1));
        progress.setMaxWidth(Double.MAX_VALUE);

        Label name = new Label(funcionario.getNome());
        name.getStyleClass().add("meeting-title");
        name.setWrapText(true);
        Label metaLabel = new Label("Meta: " + (meta.isPresent()
                ? meta.get().getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS ? meta.get().getValorMeta().toPlainString() + " contratos" : Formatters.currency(goal)
                : "Nao definida"));
        metaLabel.setWrapText(true);
        Label detail = new Label("Vendido: " + Formatters.currency(sold)
                + " | Restante: " + Formatters.currency(remaining)
                + " | %.1f%% concluido".formatted(percent)
                + " | Comissao: " + Formatters.currency(commercial.accumulatedCommission(funcionario.getId())));
        detail.setWrapText(true);
        Button increase = UiFactory.secondaryButton("Aumentar Meta");
        increase.setVisible(meta.isPresent() && percent >= 100);
        increase.setManaged(meta.isPresent() && percent >= 100);
        increase.setOnAction(event -> meta.ifPresent(value -> openIncreaseGoalDialog(value)));

        VBox card = new VBox(10, name, metaLabel, progress, detail, increase);
        card.getStyleClass().add("executive-card");
        card.setMinWidth(300);
        return card;
    }

    private VBox goalAlertsPanel() {
        VBox alerts = new VBox(8);
        alerts.getStyleClass().add("alert-list");
        database.funcionarios().stream()
                .filter(funcionario -> funcionario.isAtivo() && funcionario.getPerfil() == Perfil.FUNCIONARIO)
                .forEach(funcionario -> {
                    double percent = commercial.goalPercent(funcionario.getId());
                    if (percent >= 100) {
                        alerts.getChildren().add(alertItem("Meta ultrapassada", funcionario.getNome() + " esta com %.1f%% da meta".formatted(percent)));
                    } else if (percent >= 85) {
                        alerts.getChildren().add(alertItem("Proximo da meta", funcionario.getNome() + " esta com %.1f%% da meta".formatted(percent)));
                    } else if (percent < 50) {
                        alerts.getChildren().add(alertItem("Abaixo de 50%", funcionario.getNome() + " esta com %.1f%% da meta".formatted(percent)));
                    }
                });
        if (alerts.getChildren().isEmpty()) {
            alerts.getChildren().add(alertItem("Sem alertas criticos", "Acompanhamento comercial dentro do esperado."));
        }
        return alerts;
    }

    private void openIncreaseGoalDialog(Meta meta) {
        BigDecimal oldValue = meta.getValorMeta();
        TextField newValue = MoneyInput.field(oldValue);
        GridPane form = grid();
        form.addRow(0, new Label("Meta atual"), new Label(meta.getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS ? oldValue.toPlainString() : Formatters.currency(oldValue)));
        form.addRow(1, new Label("Nova meta"), newValue);
        Dialog<Boolean> dialog = dialog("Aumentar Meta", form);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                BigDecimal parsed = MoneyInput.parse(newValue.getText());
                if (parsed.compareTo(oldValue) <= 0) {
                    throw new IllegalArgumentException("A nova meta precisa ser maior que a atual.");
                }
                meta.setValorMeta(parsed);
                database.updateMeta(meta, oldValue, loggedUser.getId());
                showMetasComissoes();
                return true;
            } catch (RuntimeException exception) {
                alert("Metas", exception.getMessage());
                return false;
            }
        });
        dialog.showAndWait();
    }

    private TableView<Meta> metasTable() {
        TableView<Meta> table = new TableView<>(FXCollections.observableArrayList(database.metas()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Funcionário", item -> database.findFuncionario(item.getFuncionarioId()).map(Funcionario::getNome).orElse("-")),
                column("Tipo", item -> item.getTipoMeta().toString()),
                column("Valor", item -> item.getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS ? item.getValorMeta().toPlainString() : Formatters.currency(item.getValorMeta())),
                column("Inicio", item -> Formatters.date(item.getDataInicio())),
                column("Fim", item -> Formatters.date(item.getDataFim())));
        table.setMinHeight(240);
        return table;
    }

    private TableView<Historico> metaAuditTable() {
        TableView<Historico> table = new TableView<>(FXCollections.observableArrayList(database.historicos().stream()
                .filter(item -> item.getDescricao().toLowerCase().contains("meta"))
                .sorted(Comparator.comparing(Historico::getDataHora).reversed())
                .toList()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Data e hora", item -> item.getDataHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))),
                column("Usuário", item -> database.findFuncionario(item.getUsuarioId()).map(Funcionario::getNome).orElse("-")),
                column("Operação", Historico::getDescricao));
        table.setMinHeight(220);
        return table;
    }

    private TableView<Comissao> comissoesTable() {
        TableView<Comissao> table = new TableView<>(FXCollections.observableArrayList(database.comissoes()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Funcionario", item -> database.findFuncionario(item.getFuncionarioId()).map(Funcionario::getNome).orElse("-")),
                column("Tipo", item -> item.getTipoComissao().toString()),
                column("Valor", item -> item.getTipoComissao() == TipoComissao.PERCENTUAL ? item.getValor() + "%" : Formatters.currency(item.getValor())),
                column("Inicio", item -> Formatters.date(item.getDataInicio())),
                column("Termino", item -> item.getDataTermino() == null ? "Indeterminado" : Formatters.date(item.getDataTermino())));
        table.setMinHeight(240);
        return table;
    }

    private void showRanking() {
        setContent("Ranking Comercial", rankingDashboard(defaultDashboardRange()));
    }

    private VBox rankingDashboard(DashboardRange range) {
        List<RankingPerformance> ranking = rankingPerformance(range);
        RankingPerformance leader = ranking.isEmpty() ? null : ranking.get(0);
        DashboardRange previous = previousRange(range);

        ComboBox<DashboardRange> filter = new ComboBox<>(FXCollections.observableArrayList(performanceRanges()));
        filter.getSelectionModel().select(range);
        DatePicker start = new DatePicker(range.start());
        DatePicker end = new DatePicker(range.end());
        Button apply = UiFactory.secondaryButton("Aplicar periodo");
        filter.setOnAction(event -> {
            if (filter.getValue() != null) {
                setContent("Ranking Comercial", rankingDashboard(filter.getValue()));
            }
        });
        apply.setOnAction(event -> {
            if (start.getValue() == null || end.getValue() == null || end.getValue().isBefore(start.getValue())) {
                alert("Ranking", "Informe um periodo valido.");
                return;
            }
            setContent("Ranking Comercial", rankingDashboard(new DashboardRange("Personalizado", start.getValue(), end.getValue())));
        });

        HBox filters = UiFactory.toolbar(new Label("Período"), filter, new Label("De"), start, new Label("Até"), end, apply);
        filters.getStyleClass().add("dashboard-filter-bar");

        BigDecimal total = ranking.stream().map(RankingPerformance::valorVendido).reduce(BigDecimal.ZERO, BigDecimal::add);
        long contracts = ranking.stream().mapToLong(RankingPerformance::contratos).sum();
        RankingPerformance topContracts = ranking.stream().max(Comparator.comparingLong(RankingPerformance::contratos)).orElse(null);
        RankingPerformance topGoal = ranking.stream().max(Comparator.comparingDouble(RankingPerformance::percentualMeta)).orElse(null);

        TilePane cards = new TilePane(12, 12);
        cards.setPrefColumns(4);
        cards.getStyleClass().add("kpi-grid");
        cards.getChildren().addAll(
                executiveMetric("[1]", "Melhor vendedor", leader == null ? "-" : leader.funcionario().getNome(),
                        leader == null ? "Sem dados no periodo" : Formatters.currency(leader.valorVendido()), true),
                executiveMetric("[R$]", "Maior faturamento", leader == null ? Formatters.currency(BigDecimal.ZERO) : Formatters.currency(leader.valorVendido()),
                        percentLabel(total, rankingPerformance(previous).stream().map(RankingPerformance::valorVendido).reduce(BigDecimal.ZERO, BigDecimal::add)), true),
                executiveMetric("[C]", "Mais contratos", topContracts == null ? "0" : String.valueOf(topContracts.contratos()),
                        topContracts == null ? "Sem contratos" : topContracts.funcionario().getNome(), true),
                executiveMetric("[%]", "Maior meta atingida", topGoal == null ? "0,0%" : "%.1f%%".formatted(topGoal.percentualMeta()),
                        topGoal == null ? "Sem meta" : topGoal.funcionario().getNome(), true)
        );

        HBox charts = chartRow(
                UiFactory.section("Ranking visual por desempenho", rankingPerformanceBarChart(ranking)),
                UiFactory.section("Participação no faturamento", revenueParticipationChart(ranking)),
                UiFactory.section("Evolução dos Top 5", topFiveEvolutionChart(ranking))
        );

        Label summary = new Label("Faturamento do período: " + Formatters.currency(total) + " | Contratos fechados: " + contracts);
        summary.getStyleClass().add("app-subtitle");
        summary.setWrapText(true);

        return new VBox(16, filters, cards, summary, charts, UiFactory.section("Lista de apoio", rankingSupportTable(ranking)));
    }

    private record RankingPerformance(Funcionario funcionario, BigDecimal valorVendido, long contratos, double percentualMeta, BigDecimal comissao) {
    }

    private List<RankingPerformance> rankingPerformance(DashboardRange range) {
        return database.funcionarios().stream()
                .filter(funcionario -> funcionario.isAtivo() && funcionario.getPerfil() == Perfil.FUNCIONARIO)
                .map(funcionario -> {
                    List<Contrato> contracts = employeeContractsInPeriod(funcionario, range);
                    BigDecimal sold = contracts.stream().map(Contrato::getValorComercialTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal commission = contracts.stream().map(commercial::commissionForContract).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new RankingPerformance(funcionario, sold, contracts.size(), goalPercentInRange(funcionario, range), commission);
                })
                .sorted(Comparator.comparing(RankingPerformance::valorVendido).reversed()
                        .thenComparing(Comparator.comparingLong(RankingPerformance::contratos).reversed())
                        .thenComparing(Comparator.comparingDouble(RankingPerformance::percentualMeta).reversed()))
                .toList();
    }

    private double goalPercentInRange(Funcionario funcionario, DashboardRange range) {
        Optional<Meta> goal = goalForRange(funcionario, range);
        if (goal.isEmpty() || goal.get().getValorMeta().compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        BigDecimal realized = goal.get().getTipoMeta() == TipoMeta.CONTRATOS_FECHADOS
                ? BigDecimal.valueOf(employeeContractsInPeriod(funcionario, range).size())
                : employeeContractsInPeriod(funcionario, range).stream().map(Contrato::getValorComercialTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return realized.divide(goal.get().getValorMeta(), 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue();
    }

    private BarChart<Number, String> rankingPerformanceBarChart(List<RankingPerformance> ranking) {
        NumberAxis x = new NumberAxis();
        CategoryAxis y = new CategoryAxis();
        BarChart<Number, String> chart = new BarChart<>(x, y);
        chart.setAnimated(false);
        chart.setMinHeight(320);
        XYChart.Series<Number, String> sold = new XYChart.Series<>();
        sold.setName("Valor vendido");
        XYChart.Series<Number, String> contracts = new XYChart.Series<>();
        contracts.setName("Contratos");
        XYChart.Series<Number, String> goals = new XYChart.Series<>();
        goals.setName("Meta (%)");
        ranking.forEach(item -> {
            String name = item.funcionario().getNome();
            sold.getData().add(new XYChart.Data<>(item.valorVendido(), name));
            contracts.getData().add(new XYChart.Data<>(item.contratos(), name));
            goals.getData().add(new XYChart.Data<>(item.percentualMeta(), name));
        });
        chart.getData().setAll(sold, contracts, goals);
        return chart;
    }

    private PieChart revenueParticipationChart(List<RankingPerformance> ranking) {
        BigDecimal total = ranking.stream().map(RankingPerformance::valorVendido).reduce(BigDecimal.ZERO, BigDecimal::add);
        ObservableList<PieChart.Data> data = FXCollections.observableArrayList();
        ranking.stream()
                .filter(item -> item.valorVendido().compareTo(BigDecimal.ZERO) > 0)
                .forEach(item -> data.add(new PieChart.Data(item.funcionario().getNome() + " - " + moneyShare(item.valorVendido(), total), item.valorVendido().doubleValue())));
        if (data.isEmpty()) {
            data.add(new PieChart.Data("Sem faturamento", 1));
        }
        PieChart chart = new PieChart(data);
        chart.setLegendVisible(false);
        chart.setLabelsVisible(true);
        chart.setMinHeight(320);
        return chart;
    }

    private LineChart<String, Number> topFiveEvolutionChart(List<RankingPerformance> ranking) {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setMinHeight(320);
        int year = LocalDate.now().getYear();
        ranking.stream().limit(5).forEach(item -> {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName(item.funcionario().getNome());
            for (int month = 1; month <= 12; month++) {
                series.getData().add(new XYChart.Data<>(monthLabel(month), employeeMonthlyRevenue(item.funcionario(), YearMonth.of(year, month))));
            }
            chart.getData().add(series);
        });
        return chart;
    }

    private TableView<RankingPerformance> rankingSupportTable(List<RankingPerformance> ranking) {
        TableView<RankingPerformance> table = new TableView<>(FXCollections.observableArrayList(ranking));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Funcionário", item -> item.funcionario().getNome()),
                column("Valor vendido", item -> Formatters.currency(item.valorVendido())),
                column("Contratos", item -> String.valueOf(item.contratos())),
                column("Meta atingida", item -> "%.1f%%".formatted(item.percentualMeta())),
                column("Comissao", item -> Formatters.currency(item.comissao())));
        table.setMinHeight(260);
        return table;
    }

    private String moneyShare(BigDecimal value, BigDecimal total) {
        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return "0,0%";
        }
        return "%.1f%%".formatted(value.multiply(BigDecimal.valueOf(100)).divide(total, 4, RoundingMode.HALF_UP).doubleValue()).replace('.', ',');
    }

    private void showRelatorios() {
        if (!permissions.canExportReports(loggedUser.getPerfil())) {
            deny();
            return;
        }
        DatePicker inicio = new DatePicker(LocalDate.now().minusYears(1));
        DatePicker fim = new DatePicker(LocalDate.now().plusDays(1));
        ComboBox<Funcionario> funcionario = employeeComboWithAll();
        ComboBox<TipoPlano> plano = new ComboBox<>(FXCollections.observableArrayList(TipoPlano.values()));
        plano.setPromptText("Todos");
        TextField minimo = new TextField();
        minimo.setPromptText("Valor minimo");
        TextField maximo = new TextField();
        maximo.setPromptText("Valor maximo");
        TextArea preview = new TextArea();
        preview.setWrapText(true);
        preview.setMinHeight(440);

        Button gerar = UiFactory.primaryButton("Gerar");
        gerar.setOnAction(event -> preview.setText(generalReport(inicio, fim, funcionario, plano, minimo, maximo)));
        Button pdf = UiFactory.secondaryButton("PDF");
        pdf.setOnAction(event -> exportReport(preview.getText(), true));
        Button excel = UiFactory.secondaryButton("Excel");
        excel.setOnAction(event -> exportReport(preview.getText(), false));
        preview.setText(generalReport(inicio, fim, funcionario, plano, minimo, maximo));

        GridPane filters = grid();
        filters.addRow(0, new Label("Inicio"), inicio, new Label("Fim"), fim, new Label("Funcionario"), funcionario);
        filters.addRow(1, new Label("Plano"), plano, new Label("Valor"), minimo, maximo);
        filters.addRow(2, gerar, pdf, excel);
        setContent("Relatorios", new VBox(14, UiFactory.section("Filtros", filters), UiFactory.section("Previa", preview)));
    }

    private String generalReport(DatePicker inicio, DatePicker fim, ComboBox<Funcionario> funcionario,
                                 ComboBox<TipoPlano> plano, TextField minimo, TextField maximo) {
        return reports.generalReport(inicio.getValue(), fim.getValue(), Optional.ofNullable(funcionario.getValue()),
                Optional.ofNullable(plano.getValue()), MoneyInput.optional(minimo.getText()), MoneyInput.optional(maximo.getText()));
    }

    private void exportReport(String content, boolean pdf) {
        try {
            var file = pdf ? reports.exportPdf("relatorio-comercial", content) : reports.exportCsv("relatorio-comercial", content);
            status.setText("Relatorio exportado em " + file);
        } catch (IOException exception) {
            alert("Relatorio", "Nao foi possivel exportar o relatorio.");
        }
    }

    private void showHistorico() {
        TableView<Historico> table = new TableView<>(FXCollections.observableArrayList(database.historicos()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().setAll(
                column("Data", item -> Formatters.dateTime(item.getDataHora())),
                column("Usuario", item -> database.findFuncionario(item.getUsuarioId()).map(Funcionario::getNome).orElse("-")),
                column("Operacao", Historico::getDescricao));
        table.setMinHeight(560);
        setContent("Historico", UiFactory.section("Auditoria do sistema", table));
    }

    private void changePassword() {
        openPasswordDialog(false);
    }

    private void forcePasswordChangeIfRequired() {
        if (!loggedUser.isTrocaSenhaObrigatoria()) {
            return;
        }
        alert("Senha obrigatoria", "Por seguranca, altere a senha inicial antes de continuar usando o sistema.");
        if (!openPasswordDialog(true)) {
            stopMeetingAlertMonitor();
            onLogout.run();
        }
    }

    private boolean openPasswordDialog(boolean required) {
        PasswordField current = new PasswordField();
        current.setPromptText("Senha atual");
        PasswordField next = new PasswordField();
        next.setPromptText("Nova senha");
        PasswordField confirm = new PasswordField();
        confirm.setPromptText("Confirmar nova senha");
        GridPane form = grid();
        form.addRow(0, new Label("Atual"), current);
        form.addRow(1, new Label("Nova"), next);
        form.addRow(2, new Label("Confirmar"), confirm);
        Dialog<Boolean> dialog = dialog(required ? "Troca obrigatoria de senha" : "Alterar senha", form);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                funcionarioService.changePassword(loggedUser, current.getText(), next.getText(), confirm.getText());
            } catch (RuntimeException exception) {
                alert("Senha", exception.getMessage());
                return false;
            }
            status.setText("Senha alterada");
            return true;
        });
        return dialog.showAndWait().orElse(false);
    }

    private HBox footer() {
        HBox footer = new HBox(status);
        footer.getStyleClass().add("app-footer");
        footer.setAlignment(Pos.CENTER_LEFT);
        return footer;
    }

    private ComboBox<Funcionario> employeeCombo() {
        ComboBox<Funcionario> combo = new ComboBox<>(FXCollections.observableArrayList(
                database.funcionarios().stream().filter(item -> item.getPerfil() == Perfil.FUNCIONARIO && item.isAtivo()).toList()));
        combo.getSelectionModel().selectFirst();
        return combo;
    }

    private ComboBox<Funcionario> employeeComboWithAll() {
        ComboBox<Funcionario> combo = employeeCombo();
        combo.setPromptText("Todos");
        combo.getSelectionModel().clearSelection();
        return combo;
    }

    private GridPane grid() {
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        return form;
    }

    private Dialog<Boolean> dialog(String title, Parent content) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Button cancel = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (cancel != null) {
            cancel.setText("Cancelar");
        }
        if (ok != null) {
            ok.setText("Salvar");
        }
        return dialog;
    }

    private LocalTime parseTime(String text) {
        if (text == null || text.trim().isBlank()) {
            throw new IllegalArgumentException("Informe a hora da reuniao.");
        }
        try {
            return LocalTime.parse(text.trim(), DateTimeFormatter.ofPattern("HH:mm"));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Informe a hora no formato HH:mm.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isBlank();
    }

    private <T> TableColumn<T, String> column(String title, java.util.function.Function<T, String> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        column.setMinWidth(Math.max(110, title.length() * 12));
        column.setPrefWidth(Math.max(140, title.length() * 14));
        return column;
    }

    private void switchTheme(boolean dark) {
        if (scene == null) {
            return;
        }
        URL stylesheet = getClass().getResource(dark ? "/styles/dark.css" : "/styles/light.css");
        if (stylesheet == null) {
            status.setText("Tema nao encontrado");
            return;
        }
        scene.getStylesheets().clear();
        scene.getStylesheets().add(stylesheet.toExternalForm());
    }

    private void deny() {
        alert("Permissao", "Voce nao possui permissao para acessar esta funcao.");
    }

    private void alert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
