# ORION Midias Digitais - CRM Comercial

Aplicacao JavaFX com identidade visual da ORION Midias Digitais para gestao comercial, clientes, contratos, metas, comissoes, performance, ranking, alertas de renovacao, historico, relatorios, tema claro/escuro, backup e controle simples de permissoes.

## Executar

```bash
./run.sh
```

O script usa as bibliotecas JavaFX ja presentes no cache local do usuario.

No IntelliJ, use a configuracao **Sistema Empresa** e selecione a classe `br.com.sistemaempresa.Launcher`.

No VS Code, a configuracao fica em `.vscode/launch.json`. Depois de abrir a pasta, execute **Java: Clean Java Language Server Workspace** se os erros antigos continuarem aparecendo no editor.

## Acesso inicial

- Usuario: `admin`
- Senha: `admin123`

Use essas credenciais apenas no primeiro acesso local e altere a senha imediatamente em **Minha senha**.
O administrador pode cadastrar novos funcionarios na aba **Funcionarios** ou pelo botao **Novo funcionario** no topo da tela principal.

## Fluxo atual

- Administrador acessa dashboard global, clientes, contratos, funcionarios, metas, comissoes, ranking, relatorios e historico.
- Funcionario acessa dashboard individual, clientes, contratos e sua performance.
- Funcionarios podem cadastrar clientes e contratos; o cliente fica vinculado automaticamente ao usuario logado.
- Funcionarios e administradores podem agendar reunioes na aba **Reunioes**.
- Cada reuniao tem valor fixo de `R$ 35,00`: custo para o dono da empresa e recebimento do funcionario responsavel.
- Funcionarios visualizam e editam apenas seus proprios clientes e contratos.
- Metas e comissoes sao configuradas exclusivamente pelo administrador.
- Todos os usuarios podem alterar a propria senha.

## Diagnostico sem interface

Se a janela nao abrir, valide primeiro o nucleo da aplicacao:

```bash
./test.sh
```

Para validar apenas a compilacao da interface:

```bash
./run.sh --compile-only
```

## Estrutura

- `src/main/java/br/com/sistemaempresa/model`: entidades e enums.
- `src/main/java/br/com/sistemaempresa/service`: regras de negocio, persistencia, relatorios, logs e permissoes.
- `src/main/java/br/com/sistemaempresa/view`: telas JavaFX.
- `src/main/resources/styles`: temas claro e escuro.
- `database/schema.sql`: referencia das tabelas solicitadas.

## Dados

A base local fica em `data/sistema-empresa.db`. Backups automaticos sao gravados em `backups/` ao iniciar e ao fechar a aplicacao. Relatorios exportados ficam em `exports/`.

## MySQL/JDBC opcional

Por padrao o sistema usa o banco local para facilitar testes. Para usar MySQL, informe as variaveis abaixo e inclua o conector JDBC no classpath:

```bash
export ORION_DB_URL="jdbc:mysql://localhost:3306/orion_crm"
export ORION_DB_USER="usuario"
export ORION_DB_PASSWORD="senha"
export ORION_EXTRA_CLASSPATH="/caminho/mysql-connector-j.jar"
./run.sh
```

Quando `ORION_DB_URL` estiver definida, a aplicacao usa persistencia JDBC transacional e cria as tabelas necessarias caso ainda nao existam.
