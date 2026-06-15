package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.model.Perfil;
import br.com.sistemaempresa.model.Reuniao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;

public class ReuniaoService {
    private static final ZoneId BRASILIA_ZONE = ZoneId.of("America/Sao_Paulo");

    private final DatabaseService database;

    public ReuniaoService(DatabaseService database) {
        this.database = database;
    }

    public List<Reuniao> visibleMeetings(Funcionario usuario) {
        if (usuario == null) {
            return List.of();
        }
        return database.reunioes().stream()
                .filter(reuniao -> usuario.getPerfil() == Perfil.ADMINISTRADOR || reuniao.getFuncionarioId() == usuario.getId())
                .sorted(Comparator.comparing(Reuniao::getData).thenComparing(Reuniao::getHora))
                .toList();
    }

    public Reuniao schedule(Funcionario usuarioLogado, Funcionario responsavel, String nomePessoa, String empresa,
                            LocalDate data, LocalTime hora) {
        return schedule(usuarioLogado, responsavel, nomePessoa, empresa, "Reuniao comercial", "", data, hora);
    }

    public Reuniao schedule(Funcionario usuarioLogado, Funcionario responsavel, String nomePessoa, String empresa,
                            String assunto, String localOuLink, LocalDate data, LocalTime hora) {
        if (usuarioLogado == null) {
            throw new IllegalArgumentException("Usuario autenticado nao informado.");
        }
        Funcionario owner = usuarioLogado.getPerfil() == Perfil.ADMINISTRADOR ? responsavel : usuarioLogado;
        validate(owner, nomePessoa, empresa, data, hora);
        Reuniao reuniao = new Reuniao(database.nextId(), owner.getId(), nomePessoa.trim(), empresa.trim(), data, hora);
        reuniao.setAssunto(cleanOptional(assunto, "Reuniao comercial"));
        reuniao.setLocalOuLink(cleanOptional(localOuLink, ""));
        database.addReuniao(reuniao, usuarioLogado.getId());
        return reuniao;
    }

    public void update(Funcionario usuarioLogado, Reuniao reuniao, Funcionario responsavel, String nomePessoa,
                       String empresa, LocalDate data, LocalTime hora) {
        update(usuarioLogado, reuniao, responsavel, nomePessoa, empresa, reuniao.getAssunto(), reuniao.getLocalOuLink(), data, hora);
    }

    public void update(Funcionario usuarioLogado, Reuniao reuniao, Funcionario responsavel, String nomePessoa,
                       String empresa, String assunto, String localOuLink, LocalDate data, LocalTime hora) {
        if (usuarioLogado == null) {
            throw new IllegalArgumentException("Usuario autenticado nao informado.");
        }
        if (reuniao == null) {
            throw new IllegalArgumentException("Selecione uma reuniao.");
        }
        if (usuarioLogado.getPerfil() != Perfil.ADMINISTRADOR && reuniao.getFuncionarioId() != usuarioLogado.getId()) {
            throw new IllegalArgumentException("Usuario sem permissao para editar esta reuniao.");
        }
        Funcionario owner = usuarioLogado.getPerfil() == Perfil.ADMINISTRADOR ? responsavel : usuarioLogado;
        validate(owner, nomePessoa, empresa, data, hora);
        boolean changedSchedule = !data.equals(reuniao.getData()) || !hora.equals(reuniao.getHora());
        reuniao.setFuncionarioId(owner.getId());
        reuniao.setNomePessoa(nomePessoa.trim());
        reuniao.setEmpresa(empresa.trim());
        reuniao.setAssunto(cleanOptional(assunto, "Reuniao comercial"));
        reuniao.setLocalOuLink(cleanOptional(localOuLink, ""));
        reuniao.setData(data);
        reuniao.setHora(hora);
        reuniao.setValorDono(Reuniao.VALOR_FIXO);
        reuniao.setValorFuncionario(Reuniao.VALOR_FIXO);
        if (changedSchedule) {
            reuniao.setAlertaCincoMinutosEnviado(false);
        }
        database.updateReuniao(reuniao, usuarioLogado.getId());
    }

    public void reschedule(Funcionario usuarioLogado, Reuniao reuniao, LocalDate data, LocalTime hora) {
        ensureCanManage(usuarioLogado, reuniao);
        if (data == null || hora == null) {
            throw new IllegalArgumentException("Informe dia e hora da reuniao.");
        }
        reuniao.setData(data);
        reuniao.setHora(hora);
        reuniao.setAlertaCincoMinutosEnviado(false);
        database.updateReuniao(reuniao, usuarioLogado.getId());
    }

    public void delete(Funcionario usuarioLogado, Reuniao reuniao) {
        ensureCanManage(usuarioLogado, reuniao);
        database.deleteReuniao(reuniao, usuarioLogado.getId());
    }

    public void markRealizada(Funcionario usuarioLogado, Reuniao reuniao, boolean realizada) {
        ensureCanManage(usuarioLogado, reuniao);
        reuniao.setRealizada(realizada);
        database.updateReuniao(reuniao, usuarioLogado.getId());
    }

    public List<Reuniao> upcomingFiveMinuteAlerts(Funcionario usuarioLogado) {
        ZonedDateTime now = ZonedDateTime.now(BRASILIA_ZONE);
        return visibleMeetings(usuarioLogado).stream()
                .filter(reuniao -> !reuniao.isRealizada())
                .filter(reuniao -> {
                    ZonedDateTime meetingAt = meetingDateTimeInBrasilia(reuniao);
                    long seconds = java.time.Duration.between(now, meetingAt).getSeconds();
                    return seconds >= 0 && seconds <= 300;
                })
                .toList();
    }

    public LocalDateTime nowInBrasilia() {
        return LocalDateTime.now(BRASILIA_ZONE);
    }

    public LocalDateTime meetingLocalDateTime(Reuniao reuniao) {
        return meetingDateTimeInBrasilia(reuniao).toLocalDateTime();
    }

    public void markFiveMinuteAlertSent(Funcionario usuarioLogado, Reuniao reuniao) {
        ensureCanManage(usuarioLogado, reuniao);
        reuniao.setAlertaCincoMinutosEnviado(true);
        database.addNotificacao(reuniao.getFuncionarioId(), "Reuniao com " + reuniao.getNomePessoa() + " comeca em ate 5 minutos");
        database.updateReuniao(reuniao, usuarioLogado.getId());
    }

    private void validate(Funcionario responsavel, String nomePessoa, String empresa, LocalDate data, LocalTime hora) {
        if (responsavel == null) {
            throw new IllegalArgumentException("Selecione o funcionario responsavel.");
        }
        if (nomePessoa == null || nomePessoa.trim().isBlank()) {
            throw new IllegalArgumentException("Informe o nome da pessoa.");
        }
        if (empresa == null || empresa.trim().isBlank()) {
            throw new IllegalArgumentException("Informe a empresa da pessoa.");
        }
        if (data == null || hora == null) {
            throw new IllegalArgumentException("Informe dia e hora da reuniao.");
        }
    }

    private void ensureCanManage(Funcionario usuarioLogado, Reuniao reuniao) {
        if (usuarioLogado == null) {
            throw new IllegalArgumentException("Usuario autenticado nao informado.");
        }
        if (reuniao == null) {
            throw new IllegalArgumentException("Selecione uma reuniao.");
        }
        if (usuarioLogado.getPerfil() != Perfil.ADMINISTRADOR && reuniao.getFuncionarioId() != usuarioLogado.getId()) {
            throw new IllegalArgumentException("Usuario sem permissao para editar esta reuniao.");
        }
    }

    private ZonedDateTime meetingDateTimeInBrasilia(Reuniao reuniao) {
        return ZonedDateTime.of(reuniao.getData(), reuniao.getHora(), BRASILIA_ZONE);
    }

    private String cleanOptional(String value, String fallback) {
        if (value == null || value.trim().isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}
