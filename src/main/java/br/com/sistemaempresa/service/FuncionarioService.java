package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.Perfil;

import java.util.Optional;

public class FuncionarioService {
    private final DatabaseService database;
    private final PermissionService permissions;
    private final AuthService auth;

    public FuncionarioService(DatabaseService database, PermissionService permissions) {
        this.database = database;
        this.permissions = permissions;
        this.auth = new AuthService(database);
    }

    public Funcionario save(Funcionario usuarioLogado, Funcionario funcionario, String nome, String usuario,
                            String senha, Perfil perfil, boolean ativo) {
        ensureAdmin(usuarioLogado);
        String cleanName = DomainValidator.requireText(nome, "Nome");
        String normalizedUser = DomainValidator.requireValidUser(usuario);
        if (perfil == null) {
            throw new IllegalArgumentException("Perfil e obrigatorio.");
        }
        if (funcionario == null || !isBlank(senha)) {
            DomainValidator.requireStrongPassword(senha);
        }

        Optional<Funcionario> existing = database.findFuncionarioByUsuario(normalizedUser);
        if (existing.isPresent() && (funcionario == null || existing.get().getId() != funcionario.getId())) {
            throw new IllegalArgumentException("Ja existe funcionario com esse usuario.");
        }

        if (funcionario == null) {
            Funcionario created = new Funcionario(database.nextId(), cleanName, normalizedUser,
                    auth.hashPassword(senha), perfil, ativo);
            created.setTrocaSenhaObrigatoria(true);
            database.addFuncionario(created, usuarioLogado.getId());
            return created;
        }

        funcionario.setNome(cleanName);
        funcionario.setUsuario(normalizedUser);
        funcionario.setPerfil(perfil);
        funcionario.setAtivo(ativo);
        if (!isBlank(senha)) {
            funcionario.setSenhaHash(auth.hashPassword(senha));
            funcionario.setTrocaSenhaObrigatoria(true);
        }
        database.updateFuncionario(funcionario, usuarioLogado.getId());
        return funcionario;
    }

    public void deactivate(Funcionario usuarioLogado, Funcionario funcionario) {
        ensureAdmin(usuarioLogado);
        if (funcionario == null) {
            throw new IllegalArgumentException("Selecione um funcionario.");
        }
        if (funcionario.getId() == usuarioLogado.getId()) {
            throw new IllegalArgumentException("O administrador logado nao pode se desativar.");
        }
        database.deleteFuncionario(funcionario, usuarioLogado.getId());
    }

    public void changePassword(Funcionario funcionario, String senhaAtual, String novaSenha, String confirmacao) {
        if (funcionario == null) {
            throw new IllegalArgumentException("Usuario autenticado nao informado.");
        }
        if (auth.login(funcionario.getUsuario(), senhaAtual).isEmpty()) {
            throw new IllegalArgumentException("Senha atual incorreta.");
        }
        if (novaSenha == null || !novaSenha.equals(confirmacao)) {
            throw new IllegalArgumentException("A nova senha e a confirmacao devem ser iguais.");
        }
        DomainValidator.requireStrongPassword(novaSenha);
        funcionario.setSenhaHash(auth.hashPassword(novaSenha));
        funcionario.setTrocaSenhaObrigatoria(false);
        database.updateFuncionario(funcionario, funcionario.getId());
    }

    private void ensureAdmin(Funcionario usuarioLogado) {
        if (usuarioLogado == null || !permissions.canManageEmployees(usuarioLogado.getPerfil())) {
            throw new IllegalArgumentException("Apenas administradores podem gerenciar funcionarios.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isBlank();
    }
}
