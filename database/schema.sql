CREATE TABLE tabela_funcionarios (
    id INTEGER PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    usuario VARCHAR(80) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(30) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    troca_senha_obrigatoria BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (perfil IN ('ADMINISTRADOR', 'FUNCIONARIO'))
);

CREATE TABLE tabela_metas (
    id INTEGER PRIMARY KEY,
    funcionario_id INTEGER NOT NULL,
    tipo_meta VARCHAR(40) NOT NULL,
    valor_meta DECIMAL(12, 2) NOT NULL,
    data_inicio DATE NOT NULL,
    data_fim DATE NOT NULL,
    FOREIGN KEY (funcionario_id) REFERENCES tabela_funcionarios(id),
    CHECK (valor_meta > 0),
    CHECK (data_fim >= data_inicio)
);

CREATE TABLE tabela_metas_pessoais (
    id INTEGER PRIMARY KEY,
    funcionario_id INTEGER NOT NULL,
    mes VARCHAR(7) NOT NULL,
    valor_meta DECIMAL(12, 2) NOT NULL,
    FOREIGN KEY (funcionario_id) REFERENCES tabela_funcionarios(id),
    CHECK (valor_meta > 0)
);

CREATE TABLE tabela_clientes (
    id INTEGER PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    cpf VARCHAR(20) NOT NULL,
    telefone VARCHAR(30) NOT NULL,
    email VARCHAR(120) NOT NULL,
    empresa VARCHAR(120),
    funcionario_id INTEGER NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    data_cadastro DATE NOT NULL,
    FOREIGN KEY (funcionario_id) REFERENCES tabela_funcionarios(id)
);

CREATE TABLE tabela_contratos (
    id INTEGER PRIMARY KEY,
    cliente_id INTEGER NOT NULL,
    funcionario_id INTEGER NOT NULL,
    plano VARCHAR(20) NOT NULL,
    valor_mensal DECIMAL(12, 2) NOT NULL DEFAULT 0,
    valor_unico DECIMAL(12, 2) NOT NULL DEFAULT 0,
    valor_total DECIMAL(12, 2) NOT NULL,
    data_inicio DATE NOT NULL,
    data_vencimento DATE NOT NULL,
    observacoes TEXT,
    status VARCHAR(20) NOT NULL,
    FOREIGN KEY (cliente_id) REFERENCES tabela_clientes(id),
    FOREIGN KEY (funcionario_id) REFERENCES tabela_funcionarios(id),
    CHECK (plano IN ('PLUS', 'PRO', 'PREMIUM')),
    CHECK (status IN ('ATIVO', 'RENOVADO', 'VENCIDO')),
    CHECK (valor_mensal >= 0),
    CHECK (valor_unico >= 0),
    CHECK (valor_mensal > 0 OR valor_unico > 0),
    CHECK (data_vencimento >= data_inicio)
);

CREATE TABLE tabela_reunioes (
    id INTEGER PRIMARY KEY,
    funcionario_id INTEGER NOT NULL,
    nome_pessoa VARCHAR(120) NOT NULL,
    empresa VARCHAR(120) NOT NULL,
    assunto VARCHAR(160),
    local_ou_link VARCHAR(255),
    data_reuniao DATE NOT NULL,
    hora_reuniao TIME NOT NULL,
    valor_dono DECIMAL(12, 2) NOT NULL DEFAULT 35,
    valor_funcionario DECIMAL(12, 2) NOT NULL DEFAULT 35,
    realizada BOOLEAN NOT NULL DEFAULT FALSE,
    alerta_cinco_minutos_enviado BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (funcionario_id) REFERENCES tabela_funcionarios(id)
);

CREATE TABLE tabela_comissoes (
    id INTEGER PRIMARY KEY,
    funcionario_id INTEGER NOT NULL,
    tipo_comissao VARCHAR(40) NOT NULL,
    valor DECIMAL(12, 2) NOT NULL,
    data_inicio DATE NOT NULL,
    data_termino DATE,
    FOREIGN KEY (funcionario_id) REFERENCES tabela_funcionarios(id),
    CHECK (tipo_comissao IN ('PERCENTUAL', 'FIXA')),
    CHECK (valor >= 0),
    CHECK (data_termino IS NULL OR data_termino >= data_inicio)
);

CREATE TABLE tabela_historico (
    id INTEGER PRIMARY KEY,
    usuario_id INTEGER NOT NULL,
    descricao VARCHAR(255) NOT NULL,
    data_hora TIMESTAMP NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES tabela_funcionarios(id)
);

CREATE TABLE tabela_notificacoes (
    id INTEGER PRIMARY KEY,
    usuario_id INTEGER NOT NULL,
    mensagem VARCHAR(255) NOT NULL,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    data_criacao TIMESTAMP NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES tabela_funcionarios(id)
);

CREATE INDEX idx_clientes_funcionario ON tabela_clientes(funcionario_id);
CREATE INDEX idx_clientes_data_cadastro ON tabela_clientes(data_cadastro);
CREATE INDEX idx_contratos_funcionario ON tabela_contratos(funcionario_id);
CREATE INDEX idx_contratos_cliente ON tabela_contratos(cliente_id);
CREATE INDEX idx_contratos_status ON tabela_contratos(status);
CREATE INDEX idx_contratos_datas ON tabela_contratos(data_inicio, data_vencimento);
CREATE INDEX idx_metas_funcionario_periodo ON tabela_metas(funcionario_id, data_inicio, data_fim);
CREATE INDEX idx_comissoes_funcionario_periodo ON tabela_comissoes(funcionario_id, data_inicio, data_termino);
CREATE INDEX idx_reunioes_funcionario_data ON tabela_reunioes(funcionario_id, data_reuniao, hora_reuniao);
CREATE INDEX idx_historico_usuario_data ON tabela_historico(usuario_id, data_hora);
CREATE INDEX idx_notificacoes_usuario_lida ON tabela_notificacoes(usuario_id, lida, data_criacao);
