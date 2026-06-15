package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Comissao;
import br.com.sistemaempresa.model.Contrato;
import br.com.sistemaempresa.model.DataStore;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.Historico;
import br.com.sistemaempresa.model.Meta;
import br.com.sistemaempresa.model.MetaPessoal;
import br.com.sistemaempresa.model.Notificacao;
import br.com.sistemaempresa.model.Perfil;
import br.com.sistemaempresa.model.Reuniao;
import br.com.sistemaempresa.model.StatusContrato;
import br.com.sistemaempresa.model.TipoComissao;
import br.com.sistemaempresa.model.TipoMeta;
import br.com.sistemaempresa.model.TipoPlano;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class DatabaseService {
    private static final Path DATA_DIR = Path.of("data");

    private final DataStorePersistence persistence;
    private DataStore store = new DataStore();

    public DatabaseService() {
        this(PersistenceFactory.create(DATA_DIR, "sistema-empresa.db"));
    }

    DatabaseService(DataStorePersistence persistence) {
        this.persistence = persistence;
    }

    public void load() {
        try {
            Optional<DataStore> loaded = persistence.load();
            if (loaded.isPresent()) {
                store = loaded.get();
            } else {
                seed();
                save();
            }
            ensureLoginData();
            ensureClientContractData();
            refreshContractStatuses();
            createRenewalNotifications();
            validateIntegrity();
        } catch (IOException | ClassNotFoundException exception) {
            SystemLogService.error("Falha ao carregar banco local", exception);
            persistence.preserveFailedLoad();
            store = new DataStore();
            seed();
            save();
        }
    }

    public void save() {
        try {
            persistence.save(store);
        } catch (IOException exception) {
            SystemLogService.error("Falha ao salvar banco local", exception);
        }
    }

    public Path databaseFile() {
        return persistence.dataFile();
    }

    public boolean isFileBacked() {
        return persistence.isFileBacked();
    }

    public int nextId() {
        return store.nextId();
    }

    public List<Funcionario> funcionarios() {
        return store.getFuncionarios();
    }

    public List<Cliente> clientes() {
        return store.getClientes();
    }

    public List<Contrato> contratos() {
        return store.getContratos();
    }

    public List<Meta> metas() {
        return store.getMetas();
    }

    public List<MetaPessoal> metasPessoais() {
        return store.getMetasPessoais();
    }

    public List<Comissao> comissoes() {
        return store.getComissoes();
    }

    public List<Historico> historicos() {
        return store.getHistoricos();
    }

    public List<Notificacao> notificacoes() {
        return store.getNotificacoes();
    }

    public List<Reuniao> reunioes() {
        return store.getReunioes();
    }

    public Optional<Funcionario> findFuncionario(int id) {
        return funcionarios().stream().filter(funcionario -> funcionario.getId() == id).findFirst();
    }

    public Optional<Funcionario> findFuncionarioByUsuario(String usuario) {
        String normalized = usuario == null ? "" : usuario.trim().toLowerCase();
        return funcionarios().stream()
                .filter(funcionario -> funcionario.getUsuario() != null)
                .filter(funcionario -> funcionario.getUsuario().trim().equalsIgnoreCase(normalized))
                .findFirst();
    }

    public Optional<Cliente> findCliente(int id) {
        return clientes().stream().filter(cliente -> cliente.getId() == id).findFirst();
    }

    public void addFuncionario(Funcionario funcionario, int usuarioId) {
        funcionarios().add(funcionario);
        addHistorico(usuarioId, "Funcionario cadastrado: " + funcionario.getNome());
        save();
    }

    public void updateFuncionario(Funcionario funcionario, int usuarioId) {
        addHistorico(usuarioId, "Funcionario editado: " + funcionario.getNome());
        save();
    }

    public void deleteFuncionario(Funcionario funcionario, int usuarioId) {
        funcionario.setAtivo(false);
        addHistorico(usuarioId, "Funcionario desativado: " + funcionario.getNome());
        save();
    }

    public void addCliente(Cliente cliente, int usuarioId) {
        clientes().add(cliente);
        addHistorico(usuarioId, "Cliente criado: " + cliente.getNome());
        save();
    }

    public void updateCliente(Cliente cliente, int usuarioId) {
        addHistorico(usuarioId, "Cliente editado: " + cliente.getNome());
        save();
    }

    public void addContrato(Contrato contrato, int usuarioId) {
        contratos().add(contrato);
        addHistorico(usuarioId, "Contrato criado: #" + contrato.getId());
        save();
    }

    public void addReuniao(Reuniao reuniao, int usuarioId) {
        reunioes().add(reuniao);
        addHistorico(usuarioId, "Reuniao agendada com " + reuniao.getNomePessoa());
        save();
    }

    public void updateReuniao(Reuniao reuniao, int usuarioId) {
        addHistorico(usuarioId, "Reuniao editada com " + reuniao.getNomePessoa());
        save();
    }

    public void deleteReuniao(Reuniao reuniao, int usuarioId) {
        reunioes().remove(reuniao);
        addHistorico(usuarioId, "Reuniao removida com " + reuniao.getNomePessoa());
        save();
    }

    public void addMeta(Meta meta, int usuarioId) {
        metas().add(meta);
        addHistorico(usuarioId, "Meta criada para " + findFuncionario(meta.getFuncionarioId()).map(Funcionario::getNome).orElse("funcionario"));
        save();
    }

    public void updateMeta(Meta meta, BigDecimal valorAnterior, int usuarioId) {
        addHistorico(usuarioId, "Meta alterada para "
                + findFuncionario(meta.getFuncionarioId()).map(Funcionario::getNome).orElse("funcionario")
                + ": valor anterior " + Formatters.currency(valorAnterior)
                + ", novo valor " + Formatters.currency(meta.getValorMeta()));
        save();
    }

    public void removeMeta(Meta meta, int usuarioId) {
        metas().remove(meta);
        addHistorico(usuarioId, "Meta removida para " + findFuncionario(meta.getFuncionarioId()).map(Funcionario::getNome).orElse("funcionario"));
        save();
    }

    public void addMetaPessoal(MetaPessoal meta, int usuarioId) {
        metasPessoais().add(meta);
        addHistorico(usuarioId, "Meta pessoal criada");
        save();
    }

    public void updateMetaPessoal(MetaPessoal meta, int usuarioId) {
        addHistorico(usuarioId, "Meta pessoal editada");
        save();
    }

    public void removeMetaPessoal(MetaPessoal meta, int usuarioId) {
        metasPessoais().remove(meta);
        addHistorico(usuarioId, "Meta pessoal removida");
        save();
    }

    public void addComissao(Comissao comissao, int usuarioId) {
        comissoes().add(comissao);
        addHistorico(usuarioId, "Comissao alterada para " + findFuncionario(comissao.getFuncionarioId()).map(Funcionario::getNome).orElse("funcionario"));
        save();
    }

    public void removeComissao(Comissao comissao, int usuarioId) {
        comissoes().remove(comissao);
        addHistorico(usuarioId, "Comissao removida para " + findFuncionario(comissao.getFuncionarioId()).map(Funcionario::getNome).orElse("funcionario"));
        save();
    }

    public void addHistorico(int usuarioId, String descricao) {
        historicos().add(new Historico(nextId(), usuarioId, descricao, LocalDateTime.now()));
        SystemLogService.info(descricao);
    }

    public void addNotificacao(int usuarioId, String mensagem) {
        boolean exists = notificacoes().stream()
                .anyMatch(notificacao -> notificacao.getUsuarioId() == usuarioId && notificacao.getMensagem().equals(mensagem));
        if (!exists) {
            notificacoes().add(new Notificacao(nextId(), usuarioId, mensagem, false, LocalDateTime.now()));
        }
    }

    public void renewContract(Contrato contrato, int usuarioId) {
        contrato.setStatus(StatusContrato.RENOVADO);
        contrato.setDataFim(contrato.getDataFim().plusYears(1));
        addHistorico(usuarioId, "Contrato renovado: #" + contrato.getId());
        save();
    }

    public void refreshContractStatuses() {
        LocalDate today = LocalDate.now();
        contratos().forEach(contrato -> {
            if (contrato.getDataFim().isBefore(today) && contrato.getStatus() == StatusContrato.ATIVO) {
                contrato.setStatus(StatusContrato.VENCIDO);
            }
        });
    }

    public void createRenewalNotifications() {
        LocalDate today = LocalDate.now();
        int countBefore = notificacoes().size();
        contratos().stream()
                .filter(contrato -> contrato.getStatus() == StatusContrato.ATIVO)
                .forEach(contrato -> {
                    long days = java.time.temporal.ChronoUnit.DAYS.between(today, contrato.getDataFim());
                    if (days == 30 || days == 15 || days == 7 || (days >= 0 && days <= 7)) {
                        String cliente = findCliente(contrato.getClienteId()).map(Cliente::getNome).orElse("Cliente");
                        addNotificacao(contrato.getFuncionarioId(), "Contrato de " + cliente + " vence em " + days + " dias");
                    }
                });
        if (notificacoes().size() != countBefore) {
            save();
        }
    }

    private void seed() {
        AuthService auth = new AuthService(this);
        Funcionario admin = new Funcionario(nextId(), "Administrador", "admin", auth.hashPassword("admin123"), Perfil.ADMINISTRADOR, true);
        Funcionario ana = new Funcionario(nextId(), "Ana Souza", "ana", auth.hashPassword("Orion123"), Perfil.FUNCIONARIO, true);
        Funcionario bruno = new Funcionario(nextId(), "Bruno Lima", "bruno", auth.hashPassword("Orion123"), Perfil.FUNCIONARIO, true);
        Funcionario carla = new Funcionario(nextId(), "Carla Rocha", "carla", auth.hashPassword("Orion123"), Perfil.FUNCIONARIO, true);
        List.of(admin, ana, bruno, carla).forEach(funcionario -> funcionario.setTrocaSenhaObrigatoria(true));
        funcionarios().addAll(List.of(admin, ana, bruno, carla));

        Cliente c1 = new Cliente(nextId(), "Norte Fitness", ana.getId(), true, LocalDate.now().minusMonths(9));
        Cliente c2 = new Cliente(nextId(), "Alpha Tech", ana.getId(), true, LocalDate.now().minusMonths(5));
        Cliente c3 = new Cliente(nextId(), "Clinica Vida", bruno.getId(), true, LocalDate.now().minusMonths(8));
        Cliente c4 = new Cliente(nextId(), "Mercado Central", bruno.getId(), true, LocalDate.now().minusMonths(3));
        Cliente c5 = new Cliente(nextId(), "Studio Plus", carla.getId(), true, LocalDate.now().minusMonths(2));
        Cliente c6 = new Cliente(nextId(), "Premium Solar", carla.getId(), true, LocalDate.now().minusMonths(1));
        clientes().addAll(List.of(c1, c2, c3, c4, c5, c6));

        contratos().addAll(List.of(
                new Contrato(nextId(), c1.getId(), ana.getId(), TipoPlano.PREMIUM, money("12500"), LocalDate.now().minusMonths(8), LocalDate.now().plusDays(30), StatusContrato.ATIVO),
                new Contrato(nextId(), c2.getId(), ana.getId(), TipoPlano.PRO, money("7600"), LocalDate.now().minusMonths(5), LocalDate.now().plusDays(15), StatusContrato.ATIVO),
                new Contrato(nextId(), c3.getId(), bruno.getId(), TipoPlano.PLUS, money("4300"), LocalDate.now().minusMonths(7), LocalDate.now().plusDays(7), StatusContrato.ATIVO),
                new Contrato(nextId(), c4.getId(), bruno.getId(), TipoPlano.PRO, money("6900"), LocalDate.now().minusMonths(3), LocalDate.now().plusMonths(5), StatusContrato.ATIVO),
                new Contrato(nextId(), c5.getId(), carla.getId(), TipoPlano.PLUS, money("3900"), LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(8), StatusContrato.ATIVO),
                new Contrato(nextId(), c6.getId(), carla.getId(), TipoPlano.PREMIUM, money("14800"), LocalDate.now().minusDays(25), LocalDate.now().plusMonths(11), StatusContrato.ATIVO)
        ));

        LocalDate firstDay = LocalDate.now().withDayOfMonth(1);
        metas().addAll(List.of(
                new Meta(nextId(), ana.getId(), TipoMeta.FATURAMENTO_MENSAL, money("22000"), firstDay, firstDay.plusMonths(1).minusDays(1)),
                new Meta(nextId(), bruno.getId(), TipoMeta.FATURAMENTO_MENSAL, money("18000"), firstDay, firstDay.plusMonths(1).minusDays(1)),
                new Meta(nextId(), carla.getId(), TipoMeta.FATURAMENTO_MENSAL, money("20000"), firstDay, firstDay.plusMonths(1).minusDays(1)),
                new Meta(nextId(), ana.getId(), TipoMeta.CONTRATOS_FECHADOS, money("4"), firstDay, firstDay.plusMonths(1).minusDays(1))
        ));

        comissoes().addAll(List.of(
                new Comissao(nextId(), ana.getId(), TipoComissao.PERCENTUAL, money("5"), firstDay.minusMonths(6), null),
                new Comissao(nextId(), bruno.getId(), TipoComissao.FIXA, money("450"), firstDay.minusMonths(6), null),
                new Comissao(nextId(), carla.getId(), TipoComissao.PERCENTUAL, money("6"), firstDay.minusMonths(6), null)
        ));

        addHistorico(admin.getId(), "Banco inicial criado");
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private void ensureLoginData() {
        AuthService auth = new AuthService(this);
        boolean changed = false;
        for (Funcionario funcionario : funcionarios()) {
            if (funcionario.getUsuario() == null || funcionario.getUsuario().isBlank()) {
                funcionario.setUsuario(defaultUserFor(funcionario));
                changed = true;
            }
            if (funcionario.getSenhaHash() == null || funcionario.getSenhaHash().isBlank()) {
                String defaultPassword = funcionario.getPerfil() == Perfil.ADMINISTRADOR ? "admin123" : "Orion123";
                funcionario.setSenhaHash(auth.hashPassword(defaultPassword));
                funcionario.setTrocaSenhaObrigatoria(true);
                changed = true;
            }
        }
        if (changed) {
            addHistorico(funcionarios().isEmpty() ? 0 : funcionarios().get(0).getId(), "Credenciais iniciais atualizadas");
            save();
        }
    }

    private String defaultUserFor(Funcionario funcionario) {
        if (funcionario.getPerfil() == Perfil.ADMINISTRADOR) {
            return "admin";
        }
        String[] parts = funcionario.getNome().trim().toLowerCase().split("\\s+");
        return parts.length == 0 || parts[0].isBlank() ? "funcionario" + funcionario.getId() : parts[0];
    }

    private void ensureClientContractData() {
        boolean changed = false;
        for (Cliente cliente : clientes()) {
            if (cliente.getCpf() == null || cliente.getCpf().isBlank()) {
                cliente.setCpf("000.000.000-00");
                changed = true;
            }
            if (cliente.getTelefone() == null || cliente.getTelefone().isBlank()) {
                cliente.setTelefone("(00) 00000-0000");
                changed = true;
            }
            if (cliente.getEmail() == null || cliente.getEmail().isBlank()) {
                cliente.setEmail(defaultUserFor(findFuncionario(cliente.getFuncionarioId()).orElse(funcionarios().get(0))) + "+cliente" + cliente.getId() + "@empresa.com");
                changed = true;
            }
            if (cliente.getEmpresa() == null) {
                cliente.setEmpresa("");
                changed = true;
            }
        }
        for (Contrato contrato : contratos()) {
            if (contrato.getObservacoes() == null) {
                contrato.setObservacoes("");
                changed = true;
            }
            if (!contrato.hasMonthlyValue() && !contrato.hasOneTimeValue() && contrato.getValor().compareTo(BigDecimal.ZERO) > 0) {
                contrato.setValorUnico(contrato.getValor());
                changed = true;
            }
            contrato.recalculateValor();
        }
        if (changed) {
            addHistorico(funcionarios().isEmpty() ? 0 : funcionarios().get(0).getId(), "Dados comerciais atualizados para novo cadastro de clientes");
            save();
        }
    }

    private void validateIntegrity() {
        List<String> problems = new DataIntegrityService(this).validate();
        problems.forEach(problem -> SystemLogService.error("Integridade: " + problem, null));
    }
}
