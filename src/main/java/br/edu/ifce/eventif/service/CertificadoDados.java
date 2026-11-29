package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Usuario;
import java.util.List;

public record CertificadoDados(
        Usuario participante,
        Evento evento,
        List<Inscricao> presencas,
        int cargaHorariaTotal
) {
}