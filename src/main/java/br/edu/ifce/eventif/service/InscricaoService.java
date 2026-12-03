package br.edu.ifce.eventif.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.StatusEvento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;

@Service
@Transactional
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final EventoRepository eventoRepository;

    public InscricaoService(
            InscricaoRepository inscricaoRepository,
            AtividadeRepository atividadeRepository,
            EventoRepository eventoRepository) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.eventoRepository = eventoRepository;
    }

    public Inscricao inscrever(Long atividadeId, Usuario participante) {
        Atividade atividade = atividadeRepository.findWithEventoById(atividadeId)
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));

        Evento evento = atividade.getEvento();
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Só é possível se inscrever em atividades de eventos PUBLICADOS.");
        }

        if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(participante.getId(), atividade.getId())) {
            throw new RegraNegocioException("Você já está inscrito nesta atividade.");
        }

        long inscritosAtuais = inscricaoRepository.countByAtividadeId(atividade.getId());
        if (inscritosAtuais >= atividade.getVagas()) {
            throw new RegraNegocioException("As vagas para esta atividade estão esgotadas.");
        }

        if (inscricaoRepository.existsConflitoHorario(
                participante.getId(),
                atividade.getId(),
                atividade.getInicio(),
                atividade.getFim())) {
            throw new RegraNegocioException(
                    "Você já possui inscrição em outra atividade com horário sobreposto.");
        }

        Inscricao inscricao = new Inscricao(LocalDateTime.now(), false, participante, atividade);
        return inscricaoRepository.save(inscricao);
    }

    public void cancelarInscricao(Long inscricaoId, Usuario participante) {
        Inscricao inscricao = inscricaoRepository.findByIdAndUsuarioId(inscricaoId, participante.getId())
                .orElseThrow(() -> new AcessoNegadoException("Inscrição não encontrada para o usuário autenticado."));

        Atividade atividade = atividadeRepository.findWithEventoById(inscricao.getAtividade().getId())
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));

        if (atividade.getEvento().getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("Não é possível cancelar inscrição de um evento encerrado.");
        }

        if (!LocalDateTime.now().isBefore(atividade.getInicio())) {
            throw new RegraNegocioException("O cancelamento só é permitido antes do início da atividade.");
        }

        inscricaoRepository.delete(inscricao);
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarMinhasInscricoes(Long usuarioId) {
        return inscricaoRepository.findByUsuarioIdOrderByAtividadeInicioAsc(usuarioId);
    }

    @Transactional(readOnly = true)
    public Atividade buscarAtividadeParaPresenca(Long atividadeId, Usuario organizador) {
        Atividade atividade = atividadeRepository.findWithEventoById(atividadeId)
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));
        if (!atividade.getEvento().getOrganizador().getId().equals(organizador.getId())) {
            throw new AcessoNegadoException("Você não tem permissão para gerenciar a presença desta atividade.");
        }
        return atividade;
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarInscritosDaAtividade(Long atividadeId, Usuario organizador) {
        buscarAtividadeParaPresenca(atividadeId, organizador);
        return inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId);
    }

    public void atualizarPresencas(Long atividadeId, List<Long> presentesIds, Usuario organizador) {
        buscarAtividadeParaPresenca(atividadeId, organizador);
        List<Inscricao> inscricoes = inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId);
        List<Long> idsMarcados = presentesIds == null ? List.of() : presentesIds;

        for (Inscricao inscricao : inscricoes) {
            boolean presente = idsMarcados.contains(inscricao.getId());
            inscricao.setPresente(presente);
        }
        inscricaoRepository.saveAll(inscricoes);
    }

    @Transactional(readOnly = true)
    public CertificadoDados gerarCertificado(Long eventoId, Usuario participante) {
        Evento evento = eventoRepository.findWithAtividadesById(eventoId)
                .orElseThrow(() -> new RegraNegocioException("Evento não encontrado."));

        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O certificado só está disponível para eventos ENCERRADOS.");
        }

        List<Inscricao> presencas = inscricaoRepository
                .findByUsuarioIdAndAtividadeEventoIdAndPresenteTrueOrderByAtividadeInicioAsc(
                        participante.getId(), eventoId);

        if (presencas.isEmpty()) {
            throw new RegraNegocioException(
                    "O certificado exige presença registrada em pelo menos uma atividade deste evento.");
        }

        int cargaHorariaTotal = presencas.stream()
                .mapToInt(inscricao -> inscricao.getAtividade().getCargaHoraria())
                .sum();

        return new CertificadoDados(participante, evento, presencas, cargaHorariaTotal);
    }
}