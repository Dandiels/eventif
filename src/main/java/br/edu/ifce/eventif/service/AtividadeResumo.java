package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.model.Atividade;

public record AtividadeResumo(
        Atividade atividade,
        long inscritosCount,
        long vagasRestantes
) {
}