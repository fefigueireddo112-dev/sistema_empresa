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
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Optional;

final class JdbcDataStorePersistence implements DataStorePersistence {
    private final String jdbcUrl;
    private final String user;
    private final String password;

    JdbcDataStorePersistence(String jdbcUrl, String user, String password) {
        this.jdbcUrl = jdbcUrl;
        this.user = user;
        this.password = password;
    }

    @Override
    public Optional<DataStore> load() throws IOException {
        try (Connection connection = connect()) {
            createSchema(connection);
            if (!hasRows(connection, "tabela_funcionarios")) {
                return Optional.empty();
            }
            DataStore store = new DataStore();
            int maxId = 0;
            maxId = Math.max(maxId, loadFuncionarios(connection, store));
            maxId = Math.max(maxId, loadClientes(connection, store));
            maxId = Math.max(maxId, loadContratos(connection, store));
            maxId = Math.max(maxId, loadMetas(connection, store));
            maxId = Math.max(maxId, loadMetasPessoais(connection, store));
            maxId = Math.max(maxId, loadComissoes(connection, store));
            maxId = Math.max(maxId, loadHistoricos(connection, store));
            maxId = Math.max(maxId, loadNotificacoes(connection, store));
            maxId = Math.max(maxId, loadReunioes(connection, store));
            store.ensureNextIdAtLeast(maxId + 1);
            return Optional.of(store);
        } catch (SQLException exception) {
            throw new IOException("Falha ao carregar dados via JDBC", exception);
        }
    }

    @Override
    public void save(DataStore store) throws IOException {
        try (Connection connection = connect()) {
            createSchema(connection);
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                clearTables(connection);
                saveFuncionarios(connection, store);
                saveClientes(connection, store);
                saveContratos(connection, store);
                saveMetas(connection, store);
                saveMetasPessoais(connection, store);
                saveComissoes(connection, store);
                saveHistoricos(connection, store);
                saveNotificacoes(connection, store);
                saveReunioes(connection, store);
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException exception) {
            throw new IOException("Falha ao salvar dados via JDBC", exception);
        }
    }

    @Override
    public Path dataFile() {
        return Path.of("data", "jdbc-storage");
    }

    @Override
    public boolean isFileBacked() {
        return false;
    }

    @Override
    public void preserveFailedLoad() {
        SystemLogService.info("Persistencia JDBC ativa; preservacao fisica depende do backup do banco.");
    }

    private Connection connect() throws SQLException {
        if (user.isBlank()) {
            return DriverManager.getConnection(jdbcUrl);
        }
        return DriverManager.getConnection(jdbcUrl, user, password);
    }

    private void createSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_funcionarios (
                        id INTEGER PRIMARY KEY,
                        nome VARCHAR(120) NOT NULL,
                        usuario VARCHAR(80) NOT NULL UNIQUE,
                        senha_hash VARCHAR(255) NOT NULL,
                        perfil VARCHAR(30) NOT NULL,
                        ativo BOOLEAN NOT NULL,
                        troca_senha_obrigatoria BOOLEAN NOT NULL DEFAULT TRUE
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_clientes (
                        id INTEGER PRIMARY KEY,
                        nome VARCHAR(120) NOT NULL,
                        cpf VARCHAR(20) NOT NULL,
                        telefone VARCHAR(30) NOT NULL,
                        email VARCHAR(120) NOT NULL,
                        empresa VARCHAR(120),
                        funcionario_id INTEGER NOT NULL,
                        ativo BOOLEAN NOT NULL,
                        data_cadastro DATE NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_contratos (
                        id INTEGER PRIMARY KEY,
                        cliente_id INTEGER NOT NULL,
                        funcionario_id INTEGER NOT NULL,
                        plano VARCHAR(20) NOT NULL,
                        valor_mensal DECIMAL(12, 2) NOT NULL,
                        valor_unico DECIMAL(12, 2) NOT NULL,
                        valor_total DECIMAL(12, 2) NOT NULL,
                        data_inicio DATE NOT NULL,
                        data_vencimento DATE NOT NULL,
                        observacoes TEXT,
                        status VARCHAR(20) NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_metas (
                        id INTEGER PRIMARY KEY,
                        funcionario_id INTEGER NOT NULL,
                        tipo_meta VARCHAR(40) NOT NULL,
                        valor_meta DECIMAL(12, 2) NOT NULL,
                        data_inicio DATE NOT NULL,
                        data_fim DATE NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_metas_pessoais (
                        id INTEGER PRIMARY KEY,
                        funcionario_id INTEGER NOT NULL,
                        mes VARCHAR(7) NOT NULL,
                        valor_meta DECIMAL(12, 2) NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_comissoes (
                        id INTEGER PRIMARY KEY,
                        funcionario_id INTEGER NOT NULL,
                        tipo_comissao VARCHAR(40) NOT NULL,
                        valor DECIMAL(12, 2) NOT NULL,
                        data_inicio DATE NOT NULL,
                        data_termino DATE
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_historico (
                        id INTEGER PRIMARY KEY,
                        usuario_id INTEGER NOT NULL,
                        descricao VARCHAR(255) NOT NULL,
                        data_hora TIMESTAMP NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_notificacoes (
                        id INTEGER PRIMARY KEY,
                        usuario_id INTEGER NOT NULL,
                        mensagem VARCHAR(255) NOT NULL,
                        lida BOOLEAN NOT NULL,
                        data_criacao TIMESTAMP NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tabela_reunioes (
                        id INTEGER PRIMARY KEY,
                        funcionario_id INTEGER NOT NULL,
                        nome_pessoa VARCHAR(120) NOT NULL,
                        empresa VARCHAR(120) NOT NULL,
                        assunto VARCHAR(160),
                        local_ou_link VARCHAR(255),
                        data_reuniao DATE NOT NULL,
                        hora_reuniao TIME NOT NULL,
                        valor_dono DECIMAL(12, 2) NOT NULL,
                        valor_funcionario DECIMAL(12, 2) NOT NULL,
                        realizada BOOLEAN NOT NULL,
                        alerta_cinco_minutos_enviado BOOLEAN NOT NULL
                    )
                    """);
        }
    }

    private boolean hasRows(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return result.next() && result.getLong(1) > 0;
        }
    }

    private void clearTables(Connection connection) throws SQLException {
        String[] tables = {
                "tabela_notificacoes", "tabela_historico", "tabela_reunioes", "tabela_comissoes",
                "tabela_metas_pessoais", "tabela_metas", "tabela_contratos", "tabela_clientes",
                "tabela_funcionarios"
        };
        try (Statement statement = connection.createStatement()) {
            for (String table : tables) {
                statement.executeUpdate("DELETE FROM " + table);
            }
        }
    }

    private int loadFuncionarios(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_funcionarios ORDER BY id")) {
            while (result.next()) {
                Funcionario funcionario = new Funcionario(
                        result.getInt("id"),
                        result.getString("nome"),
                        result.getString("usuario"),
                        result.getString("senha_hash"),
                        enumValue(Perfil.class, result.getString("perfil"), Perfil.FUNCIONARIO),
                        result.getBoolean("ativo"));
                funcionario.setTrocaSenhaObrigatoria(booleanColumn(result, "troca_senha_obrigatoria"));
                store.getFuncionarios().add(funcionario);
                maxId = Math.max(maxId, funcionario.getId());
            }
        }
        return maxId;
    }

    private int loadClientes(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_clientes ORDER BY id")) {
            while (result.next()) {
                Cliente cliente = new Cliente(
                        result.getInt("id"),
                        result.getString("nome"),
                        result.getString("cpf"),
                        result.getString("telefone"),
                        result.getString("email"),
                        result.getString("empresa"),
                        result.getInt("funcionario_id"),
                        result.getBoolean("ativo"),
                        localDate(result, "data_cadastro"));
                store.getClientes().add(cliente);
                maxId = Math.max(maxId, cliente.getId());
            }
        }
        return maxId;
    }

    private int loadContratos(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_contratos ORDER BY id")) {
            while (result.next()) {
                Contrato contrato = new Contrato(
                        result.getInt("id"),
                        result.getInt("cliente_id"),
                        result.getInt("funcionario_id"),
                        enumValue(TipoPlano.class, result.getString("plano"), TipoPlano.PLUS),
                        money(result, "valor_total"),
                        localDate(result, "data_inicio"),
                        localDate(result, "data_vencimento"),
                        result.getString("observacoes"),
                        enumValue(StatusContrato.class, result.getString("status"), StatusContrato.ATIVO));
                contrato.setValorMensal(money(result, "valor_mensal"));
                contrato.setValorUnico(money(result, "valor_unico"));
                store.getContratos().add(contrato);
                maxId = Math.max(maxId, contrato.getId());
            }
        }
        return maxId;
    }

    private int loadMetas(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_metas ORDER BY id")) {
            while (result.next()) {
                Meta meta = new Meta(
                        result.getInt("id"),
                        result.getInt("funcionario_id"),
                        enumValue(TipoMeta.class, result.getString("tipo_meta"), TipoMeta.FATURAMENTO_MENSAL),
                        money(result, "valor_meta"),
                        localDate(result, "data_inicio"),
                        localDate(result, "data_fim"));
                store.getMetas().add(meta);
                maxId = Math.max(maxId, meta.getId());
            }
        }
        return maxId;
    }

    private int loadMetasPessoais(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_metas_pessoais ORDER BY id")) {
            while (result.next()) {
                MetaPessoal meta = new MetaPessoal(
                        result.getInt("id"),
                        result.getInt("funcionario_id"),
                        YearMonth.parse(result.getString("mes")),
                        money(result, "valor_meta"));
                store.getMetasPessoais().add(meta);
                maxId = Math.max(maxId, meta.getId());
            }
        }
        return maxId;
    }

    private int loadComissoes(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_comissoes ORDER BY id")) {
            while (result.next()) {
                Comissao comissao = new Comissao(
                        result.getInt("id"),
                        result.getInt("funcionario_id"),
                        enumValue(TipoComissao.class, result.getString("tipo_comissao"), TipoComissao.FIXA),
                        money(result, "valor"),
                        localDate(result, "data_inicio"),
                        localDate(result, "data_termino"));
                store.getComissoes().add(comissao);
                maxId = Math.max(maxId, comissao.getId());
            }
        }
        return maxId;
    }

    private int loadHistoricos(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_historico ORDER BY id")) {
            while (result.next()) {
                Historico historico = new Historico(
                        result.getInt("id"),
                        result.getInt("usuario_id"),
                        result.getString("descricao"),
                        localDateTime(result, "data_hora"));
                store.getHistoricos().add(historico);
                maxId = Math.max(maxId, historico.getId());
            }
        }
        return maxId;
    }

    private int loadNotificacoes(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_notificacoes ORDER BY id")) {
            while (result.next()) {
                Notificacao notificacao = new Notificacao(
                        result.getInt("id"),
                        result.getInt("usuario_id"),
                        result.getString("mensagem"),
                        result.getBoolean("lida"),
                        localDateTime(result, "data_criacao"));
                store.getNotificacoes().add(notificacao);
                maxId = Math.max(maxId, notificacao.getId());
            }
        }
        return maxId;
    }

    private int loadReunioes(Connection connection, DataStore store) throws SQLException {
        int maxId = 0;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM tabela_reunioes ORDER BY id")) {
            while (result.next()) {
                Reuniao reuniao = new Reuniao(
                        result.getInt("id"),
                        result.getInt("funcionario_id"),
                        result.getString("nome_pessoa"),
                        result.getString("empresa"),
                        localDate(result, "data_reuniao"),
                        localTime(result, "hora_reuniao"));
                reuniao.setAssunto(result.getString("assunto"));
                reuniao.setLocalOuLink(result.getString("local_ou_link"));
                reuniao.setValorDono(money(result, "valor_dono"));
                reuniao.setValorFuncionario(money(result, "valor_funcionario"));
                reuniao.setRealizada(result.getBoolean("realizada"));
                reuniao.setAlertaCincoMinutosEnviado(result.getBoolean("alerta_cinco_minutos_enviado"));
                store.getReunioes().add(reuniao);
                maxId = Math.max(maxId, reuniao.getId());
            }
        }
        return maxId;
    }

    private void saveFuncionarios(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_funcionarios
                (id, nome, usuario, senha_hash, perfil, ativo, troca_senha_obrigatoria)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (Funcionario funcionario : store.getFuncionarios()) {
                statement.setInt(1, funcionario.getId());
                statement.setString(2, funcionario.getNome());
                statement.setString(3, funcionario.getUsuario());
                statement.setString(4, funcionario.getSenhaHash());
                statement.setString(5, funcionario.getPerfil().name());
                statement.setBoolean(6, funcionario.isAtivo());
                statement.setBoolean(7, funcionario.isTrocaSenhaObrigatoria());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveClientes(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_clientes
                (id, nome, cpf, telefone, email, empresa, funcionario_id, ativo, data_cadastro)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (Cliente cliente : store.getClientes()) {
                statement.setInt(1, cliente.getId());
                statement.setString(2, cliente.getNome());
                statement.setString(3, cliente.getCpf());
                statement.setString(4, cliente.getTelefone());
                statement.setString(5, cliente.getEmail());
                statement.setString(6, cliente.getEmpresa());
                statement.setInt(7, cliente.getFuncionarioId());
                statement.setBoolean(8, cliente.isAtivo());
                statement.setDate(9, Date.valueOf(cliente.getDataCadastro()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveContratos(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_contratos
                (id, cliente_id, funcionario_id, plano, valor_mensal, valor_unico, valor_total, data_inicio, data_vencimento, observacoes, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (Contrato contrato : store.getContratos()) {
                statement.setInt(1, contrato.getId());
                statement.setInt(2, contrato.getClienteId());
                statement.setInt(3, contrato.getFuncionarioId());
                statement.setString(4, contrato.getPlano().name());
                statement.setBigDecimal(5, contrato.getValorMensal());
                statement.setBigDecimal(6, contrato.getValorUnico());
                statement.setBigDecimal(7, contrato.getValorComercialTotal());
                statement.setDate(8, Date.valueOf(contrato.getDataInicio()));
                statement.setDate(9, Date.valueOf(contrato.getDataFim()));
                statement.setString(10, contrato.getObservacoes());
                statement.setString(11, contrato.getStatus().name());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveMetas(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_metas
                (id, funcionario_id, tipo_meta, valor_meta, data_inicio, data_fim)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            for (Meta meta : store.getMetas()) {
                statement.setInt(1, meta.getId());
                statement.setInt(2, meta.getFuncionarioId());
                statement.setString(3, meta.getTipoMeta().name());
                statement.setBigDecimal(4, meta.getValorMeta());
                statement.setDate(5, Date.valueOf(meta.getDataInicio()));
                statement.setDate(6, Date.valueOf(meta.getDataFim()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveMetasPessoais(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_metas_pessoais
                (id, funcionario_id, mes, valor_meta)
                VALUES (?, ?, ?, ?)
                """)) {
            for (MetaPessoal meta : store.getMetasPessoais()) {
                statement.setInt(1, meta.getId());
                statement.setInt(2, meta.getFuncionarioId());
                statement.setString(3, meta.getMes().toString());
                statement.setBigDecimal(4, meta.getValorMeta());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveComissoes(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_comissoes
                (id, funcionario_id, tipo_comissao, valor, data_inicio, data_termino)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            for (Comissao comissao : store.getComissoes()) {
                statement.setInt(1, comissao.getId());
                statement.setInt(2, comissao.getFuncionarioId());
                statement.setString(3, comissao.getTipoComissao().name());
                statement.setBigDecimal(4, comissao.getValor());
                statement.setDate(5, Date.valueOf(comissao.getDataInicio()));
                setNullableDate(statement, 6, comissao.getDataTermino());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveHistoricos(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_historico
                (id, usuario_id, descricao, data_hora)
                VALUES (?, ?, ?, ?)
                """)) {
            for (Historico historico : store.getHistoricos()) {
                statement.setInt(1, historico.getId());
                statement.setInt(2, historico.getUsuarioId());
                statement.setString(3, historico.getDescricao());
                statement.setTimestamp(4, Timestamp.valueOf(historico.getDataHora()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveNotificacoes(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_notificacoes
                (id, usuario_id, mensagem, lida, data_criacao)
                VALUES (?, ?, ?, ?, ?)
                """)) {
            for (Notificacao notificacao : store.getNotificacoes()) {
                statement.setInt(1, notificacao.getId());
                statement.setInt(2, notificacao.getUsuarioId());
                statement.setString(3, notificacao.getMensagem());
                statement.setBoolean(4, notificacao.isLida());
                statement.setTimestamp(5, Timestamp.valueOf(notificacao.getDataCriacao()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void saveReunioes(Connection connection, DataStore store) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO tabela_reunioes
                (id, funcionario_id, nome_pessoa, empresa, assunto, local_ou_link, data_reuniao, hora_reuniao,
                 valor_dono, valor_funcionario, realizada, alerta_cinco_minutos_enviado)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (Reuniao reuniao : store.getReunioes()) {
                statement.setInt(1, reuniao.getId());
                statement.setInt(2, reuniao.getFuncionarioId());
                statement.setString(3, reuniao.getNomePessoa());
                statement.setString(4, reuniao.getEmpresa());
                statement.setString(5, reuniao.getAssunto());
                statement.setString(6, reuniao.getLocalOuLink());
                statement.setDate(7, Date.valueOf(reuniao.getData()));
                statement.setTime(8, Time.valueOf(reuniao.getHora()));
                statement.setBigDecimal(9, reuniao.getValorDono());
                statement.setBigDecimal(10, reuniao.getValorFuncionario());
                statement.setBoolean(11, reuniao.isRealizada());
                statement.setBoolean(12, reuniao.isAlertaCincoMinutosEnviado());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private LocalDate localDate(ResultSet result, String column) throws SQLException {
        Date value = result.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    private LocalTime localTime(ResultSet result, String column) throws SQLException {
        Time value = result.getTime(column);
        return value == null ? null : value.toLocalTime();
    }

    private LocalDateTime localDateTime(ResultSet result, String column) throws SQLException {
        Timestamp value = result.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private BigDecimal money(ResultSet result, String column) throws SQLException {
        BigDecimal value = result.getBigDecimal(column);
        return value == null ? BigDecimal.ZERO : value;
    }

    private void setNullableDate(PreparedStatement statement, int index, LocalDate value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, Date.valueOf(value));
        }
    }

    private boolean booleanColumn(ResultSet result, String column) {
        try {
            return result.getBoolean(column);
        } catch (SQLException exception) {
            return false;
        }
    }

    private <T extends Enum<T>> T enumValue(Class<T> type, String value, T fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException exception) {
            return fallback;
        }
    }
}
