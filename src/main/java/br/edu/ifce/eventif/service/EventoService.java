package br.edu.ifce.eventif.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.StatusEvento;
import br.edu.ifce.eventif.model.TipoAtividade;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;

@Service
@Transactional
public class EventoService {

    private final EventoRepository eventoRepository;
    private final AtividadeRepository atividadeRepository;
    private final CategoriaRepository categoriaRepository;
    private final InscricaoRepository inscricaoRepository;

    public EventoService(
            EventoRepository eventoRepository,
            AtividadeRepository atividadeRepository,
            CategoriaRepository categoriaRepository,
            InscricaoRepository inscricaoRepository) {
        this.eventoRepository = eventoRepository;
        this.atividadeRepository = atividadeRepository;
        this.categoriaRepository = categoriaRepository;
        this.inscricaoRepository = inscricaoRepository;
    }

    @Transactional(readOnly = true)
    public Page<Evento> listarEventosPublicados(Long categoriaId, Pageable pageable) {
        if (categoriaId != null) {
            return eventoRepository.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pageable);
        }
        return eventoRepository.findByStatus(StatusEvento.PUBLICADO, pageable);
    }

    @Transactional(readOnly = true)
    public Evento buscarEventoPublicadoPorId(Long eventoId) {
        Evento evento = eventoRepository.findWithAtividadesById(eventoId)
                .orElseThrow(() -> new RegraNegocioException("Evento não encontrado."));
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Este evento não está disponível para visualização pública.");
        }
        return evento;
    }

    @Transactional(readOnly = true)
    public List<AtividadeResumo> listarAtividadesComVagas(Long eventoId) {
        List<Atividade> atividades = atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);
        return atividades.stream()
                .map(atividade -> {
                    long inscritos = inscricaoRepository.countByAtividadeId(atividade.getId());
                    long restantes = Math.max(0L, atividade.getVagas() - inscritos);
                    return new AtividadeResumo(atividade, inscritos, restantes);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Evento> listarEventosDoOrganizador(Long organizadorId) {
        return eventoRepository.findByOrganizadorIdOrderByDataInicioDesc(organizadorId);
    }

    @Transactional(readOnly = true)
    public Evento buscarEventoDoOrganizador(Long eventoId, Usuario organizador) {
        Evento evento = eventoRepository.findWithAtividadesById(eventoId)
                .orElseThrow(() -> new RegraNegocioException("Evento não encontrado."));
        validarDonoEvento(evento, organizador);
        return evento;
    }

    public Evento criarEvento(
            String titulo,
            String descricao,
            String local,
            LocalDate dataInicio,
            LocalDate dataFim,
            Long categoriaId,
            Usuario organizador) {
        validarPeriodoEvento(dataInicio, dataFim);
        Categoria categoria = buscarCategoria(categoriaId);

        Evento evento = new Evento();
        evento.setTitulo(titulo.trim());
        evento.setDescricao(descricao.trim());
        evento.setLocal(local.trim());
        evento.setDataInicio(dataInicio);
        evento.setDataFim(dataFim);
        evento.setStatus(StatusEvento.RASCUNHO);
        evento.setCategoria(categoria);
        evento.setOrganizador(organizador);

        return eventoRepository.save(evento);
    }

    public Evento atualizarEvento(
            Long eventoId,
            String titulo,
            String descricao,
            String local,
            LocalDate dataInicio,
            LocalDate dataFim,
            Long categoriaId,
            Usuario organizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, organizador);
        validarPeriodoEvento(dataInicio, dataFim);
        Categoria categoria = buscarCategoria(categoriaId);

        evento.setTitulo(titulo.trim());
        evento.setDescricao(descricao.trim());
        evento.setLocal(local.trim());
        evento.setDataInicio(dataInicio);
        evento.setDataFim(dataFim);
        evento.setCategoria(categoria);

        return eventoRepository.save(evento);
    }

    public void excluirEvento(Long eventoId, Usuario organizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, organizador);
        eventoRepository.delete(evento);
    }

    public Evento publicarEvento(Long eventoId, Usuario organizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, organizador);
        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("Um evento encerrado não pode voltar a ser publicado.");
        }
        evento.setStatus(StatusEvento.PUBLICADO);
        return eventoRepository.save(evento);
    }

    public Evento encerrarEvento(Long eventoId, Usuario organizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, organizador);
        evento.setStatus(StatusEvento.ENCERRADO);
        return eventoRepository.save(evento);
    }

    @Transactional(readOnly = true)
    public Atividade buscarAtividadeDoOrganizador(Long atividadeId, Usuario organizador) {
        Atividade atividade = atividadeRepository.findWithEventoById(atividadeId)
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));
        validarDonoEvento(atividade.getEvento(), organizador);
        return atividade;
    }

    public Atividade criarAtividade(
            Long eventoId,
            String titulo,
            TipoAtividade tipo,
            String ministrante,
            LocalDateTime inicio,
            LocalDateTime fim,
            Integer cargaHoraria,
            Integer vagas,
            Usuario organizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, organizador);
        validarHorarioAtividade(evento, inicio, fim);
        validarCargaHoraria(inicio, fim, cargaHoraria);

        Atividade atividade = new Atividade();
        atividade.setTitulo(titulo.trim());
        atividade.setTipo(tipo);
        atividade.setMinistrante(ministrante.trim());
        atividade.setInicio(inicio);
        atividade.setFim(fim);
        atividade.setCargaHoraria(cargaHoraria);
        atividade.setVagas(vagas);
        atividade.setEvento(evento);

        return atividadeRepository.save(atividade);
    }

    public Atividade atualizarAtividade(
            Long atividadeId,
            String titulo,
            TipoAtividade tipo,
            String ministrante,
            LocalDateTime inicio,
            LocalDateTime fim,
            Integer cargaHoraria,
            Integer vagas,
            Usuario organizador) {
        Atividade atividade = buscarAtividadeDoOrganizador(atividadeId, organizador);
        validarHorarioAtividade(atividade.getEvento(), inicio, fim);
        validarCargaHoraria(inicio, fim, cargaHoraria);

        long inscritosAtuais = inscricaoRepository.countByAtividadeId(atividade.getId());
        if (vagas < inscritosAtuais) {
            throw new RegraNegocioException(
                    "O número de vagas não pode ser menor que a quantidade de inscritos atuais (" + inscritosAtuais + ").");
        }

        atividade.setTitulo(titulo.trim());
        atividade.setTipo(tipo);
        atividade.setMinistrante(ministrante.trim());
        atividade.setInicio(inicio);
        atividade.setFim(fim);
        atividade.setCargaHoraria(cargaHoraria);
        atividade.setVagas(vagas);

        return atividadeRepository.save(atividade);
    }

    public void excluirAtividade(Long atividadeId, Usuario organizador) {
        Atividade atividade = buscarAtividadeDoOrganizador(atividadeId, organizador);
        atividadeRepository.delete(atividade);
    }

    private Categoria buscarCategoria(Long categoriaId) {
        if (categoriaId == null) {
            throw new RegraNegocioException("Selecione uma categoria.");
        }
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new RegraNegocioException("Categoria não encontrada."));
    }

    private void validarPeriodoEvento(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio == null || dataFim == null) {
            throw new RegraNegocioException("Data de início e data de fim são obrigatórias.");
        }
        if (dataFim.isBefore(dataInicio)) {
            throw new RegraNegocioException("A data de fim do evento não pode ser anterior a data de início.");
        }
    }

    private void validarHorarioAtividade(Evento evento, LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null) {
            throw new RegraNegocioException("Horário de início e fim da atividade são obrigatórios.");
        }
        if (!fim.isAfter(inicio)) {
            throw new RegraNegocioException("O horário de fim da atividade deve ser posterior ao horário de início.");
        }
        LocalDate diaInicioAtividade = inicio.toLocalDate();
        LocalDate diaFimAtividade = fim.toLocalDate();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        if (diaInicioAtividade.isBefore(evento.getDataInicio()) || diaFimAtividade.isAfter(evento.getDataFim())) {
            throw new RegraNegocioException(
                    "A atividade deve ocorrer dentro do período do evento ("
                            + evento.getDataInicio().format(formatter)
                            + " a "
                            + evento.getDataFim().format(formatter)
                            + ").");
        }
    }

    private void validarCargaHoraria(LocalDateTime inicio, LocalDateTime fim, Integer cargaHoraria) {
        if (cargaHoraria == null || cargaHoraria <= 0) {
            throw new RegraNegocioException("A carga horária deve ser maior que zero.");
        }
        Duration duracaoReal = Duration.between(inicio, fim);
        Duration duracaoEsperada = Duration.ofHours(cargaHoraria);
        if (!duracaoReal.equals(duracaoEsperada)) {
            long horasReais = duracaoReal.toHours();
            long minutosRestantes = duracaoReal.minusHours(horasReais).toMinutes();
            String duracaoFormatada = minutosRestantes == 0
                    ? horasReais + "h"
                    : horasReais + "h e " + minutosRestantes + "min";
            throw new RegraNegocioException(
                    "A carga horária (" + cargaHoraria + "h) não corresponde ao intervalo informado ("
                            + duracaoFormatada + ").");
        }
    }

    private void validarDonoEvento(Evento evento, Usuario organizador) {
        if (evento.getOrganizador() == null || !evento.getOrganizador().getId().equals(organizador.getId())) {
            throw new AcessoNegadoException("Você não tem permissão para gerenciar este evento.");
        }
    }
}