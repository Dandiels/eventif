package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.StatusEvento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
                .orElseThrow(() -> new RegraNegocioException("Atividade nao encontrada."));

        Evento evento = atividade.getEvento();
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("So e possivel se inscrever em atividades de eventos PUBLICADOS.");
        }

        if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(participante.getId(), atividade.getId())) {
            throw new RegraNegocioException("Voce ja esta inscrito nesta atividade.");
        }

        long inscritosAtuais = inscricaoRepository.countByAtividadeId(atividade.getId());
        if (inscritosAtuais >= atividade.getVagas()) {
            throw new RegraNegocioException("As vagas para esta atividade estao esgotadas.");
        }

        Inscricao inscricao = new Inscricao(LocalDateTime.now(), false, participante, atividade);
        return inscricaoRepository.save(inscricao);
    }

    public void cancelarInscricao(Long inscricaoId, Usuario participante) {
        Inscricao inscricao = inscricaoRepository.findByIdAndUsuarioId(inscricaoId, participante.getId())
                .orElseThrow(() -> new AcessoNegadoException("Inscricao nao encontrada para o usuario autenticado."));

        Atividade atividade = atividadeRepository.findWithEventoById(inscricao.getAtividade().getId())
                .orElseThrow(() -> new RegraNegocioException("Atividade nao encontrada."));

        if (!LocalDateTime.now().isBefore(atividade.getInicio())) {
            throw new RegraNegocioException("O cancelamento so e permitido antes do inicio da atividade.");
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
                .orElseThrow(() -> new RegraNegocioException("Atividade nao encontrada."));
        if (!atividade.getEvento().getOrganizador().getId().equals(organizador.getId())) {
            throw new AcessoNegadoException("Voce nao tem permissao para gerenciar a presenca desta atividade.");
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
                .orElseThrow(() -> new RegraNegocioException("Evento nao encontrado."));

        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O certificado so esta disponivel para eventos ENCERRADOS.");
        }

        List<Inscricao> presencas = inscricaoRepository
                .findByUsuarioIdAndAtividadeEventoIdAndPresenteTrueOrderByAtividadeInicioAsc(
                        participante.getId(), eventoId);

        if (presencas.isEmpty()) {
            throw new RegraNegocioException(
                    "O certificado exige presenca registrada em pelo menos uma atividade deste evento.");
        }

        int cargaHorariaTotal = presencas.stream()
                .mapToInt(inscricao -> inscricao.getAtividade().getCargaHoraria())
                .sum();

        return new CertificadoDados(participante, evento, presencas, cargaHorariaTotal);
    }
}