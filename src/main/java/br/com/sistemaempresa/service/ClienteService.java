package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Funcionario;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class ClienteService {
    private final DatabaseService database;
    private final PermissionService permissions;

    public ClienteService(DatabaseService database, PermissionService permissions) {
        this.database = database;
        this.permissions = permissions;
    }

    public List<Cliente> visibleClients(Funcionario usuario) {
        if (usuario == null) {
            return List.of();
        }
        return database.clientes().stream()
                .filter(Cliente::isAtivo)
                .filter(cliente -> permissions.canViewClient(usuario, cliente))
                .sorted(Comparator.comparing(Cliente::getNome))
                .toList();
    }

    public Cliente createClient(Funcionario usuario, String nome, String cpf, String telefone, String email, String empresa) {
        if (usuario == null) {
            throw new IllegalArgumentException("Usuario autenticado nao informado.");
        }
        validateClient(nome, cpf, telefone, email);
        int ownerId = usuario.getId();
        Cliente cliente = new Cliente(database.nextId(), nome.trim(), cpf.trim(), telefone.trim(), email.trim(),
                empresa == null ? "" : empresa.trim(), ownerId, true, LocalDate.now());
        database.addCliente(cliente, usuario.getId());
        return cliente;
    }

    public void updateClient(Funcionario usuario, Cliente cliente, String nome, String cpf, String telefone, String email, String empresa) {
        if (!permissions.canEditClient(usuario, cliente)) {
            throw new IllegalArgumentException("Usuario sem permissao para editar este cliente.");
        }
        validateClient(nome, cpf, telefone, email);
        cliente.setNome(nome.trim());
        cliente.setCpf(cpf.trim());
        cliente.setTelefone(telefone.trim());
        cliente.setEmail(email.trim());
        cliente.setEmpresa(empresa == null ? "" : empresa.trim());
        database.updateCliente(cliente, usuario.getId());
    }

    public List<Cliente> search(Funcionario usuario, String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase();
        return visibleClients(usuario).stream()
                .filter(cliente -> normalized.isBlank()
                        || cliente.getNome().toLowerCase().contains(normalized)
                        || cliente.getCpf().toLowerCase().contains(normalized)
                        || cliente.getEmail().toLowerCase().contains(normalized)
                        || cliente.getTelefone().toLowerCase().contains(normalized)
                        || cliente.getEmpresa().toLowerCase().contains(normalized))
                .toList();
    }

    private void validateClient(String nome, String cpf, String telefone, String email) {
        DomainValidator.requireText(nome, "Nome");
        DomainValidator.requireText(cpf, "CPF");
        DomainValidator.requireText(telefone, "Telefone");
        DomainValidator.requireValidEmail(email);
    }
}
