package br.com.sistemaempresa.model;

import java.math.BigDecimal;

public record RankingItem(
        int posicao,
        Funcionario funcionario,
        BigDecimal valorVendido,
        long contratosFechados,
        double percentualMeta
) {
}
