package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Cliente;
import br.com.sistemaempresa.model.Funcionario;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DataIntegrityService {
    private final DatabaseService database;

    public DataIntegrityService(DatabaseService database) {
        this.database = database;
    }

    public List<String> validate() {
        Set<Integer> employeeIds = new HashSet<>();
        Set<Integer> clientIds = new HashSet<>();
        Set<String> users = new HashSet<>();
        java.util.ArrayList<String> problems = new java.util.ArrayList<>();

        for (Funcionario funcionario : database.funcionarios()) {
            if (!employeeIds.add(funcionario.getId())) {
                problems.add("Funcionario duplicado: id " + funcionario.getId());
            }
            String user = DomainValidator.normalizeUser(funcionario.getUsuario());
            if (!user.isBlank() && !users.add(user)) {
                problems.add("Usuario duplicado: " + user);
            }
        }

        for (Cliente cliente : database.clientes()) {
            clientIds.add(cliente.getId());
            if (!employeeIds.contains(cliente.getFuncionarioId())) {
                problems.add("Cliente sem funcionario valido: " + cliente.getNome());
            }
        }

        database.contratos().forEach(contrato -> {
            if (!clientIds.contains(contrato.getClienteId())) {
                problems.add("Contrato sem cliente valido: #" + contrato.getId());
            }
            if (!employeeIds.contains(contrato.getFuncionarioId())) {
                problems.add("Contrato sem funcionario valido: #" + contrato.getId());
            }
        });

        database.metas().forEach(meta -> {
            if (!employeeIds.contains(meta.getFuncionarioId())) {
                problems.add("Meta sem funcionario valido: #" + meta.getId());
            }
        });

        database.comissoes().forEach(comissao -> {
            if (!employeeIds.contains(comissao.getFuncionarioId())) {
                problems.add("Comissao sem funcionario valido: #" + comissao.getId());
            }
        });

        database.reunioes().forEach(reuniao -> {
            if (!employeeIds.contains(reuniao.getFuncionarioId())) {
                problems.add("Reuniao sem funcionario valido: #" + reuniao.getId());
            }
        });

        return problems;
    }
}
