package br.edu.ifce.eventif.service;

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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
                .orElseThrow(() -> new RegraNegocioException("Evento nao encontrado."));
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Este evento nao esta disponivel para visualizacao publica.");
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
                .orElseThrow(() -> new RegraNegocioException("Evento nao encontrado."));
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
            throw new RegraNegocioException("Um evento encerrado nao pode voltar a ser publicado.");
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
                .orElseThrow(() -> new RegraNegocioException("Atividade nao encontrada."));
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

        long inscritosAtuais = inscricaoRepository.countByAtividadeId(atividade.getId());
        if (vagas < inscritosAtuais) {
            throw new RegraNegocioException(
                    "O numero de vagas nao pode ser menor que a quantidade de inscritos atuais (" + inscritosAtuais + ").");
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
                .orElseThrow(() -> new RegraNegocioException("Categoria nao encontrada."));
    }

    private void validarPeriodoEvento(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio == null || dataFim == null) {
            throw new RegraNegocioException("Data de inicio e data de fim sao obrigatorias.");
        }
        if (dataFim.isBefore(dataInicio)) {
            throw new RegraNegocioException("A data de fim do evento nao pode ser anterior a data de inicio.");
        }
    }

    private void validarHorarioAtividade(Evento evento, LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null) {
            throw new RegraNegocioException("Horario de inicio e fim da atividade sao obrigatorios.");
        }
        if (!fim.isAfter(inicio)) {
            throw new RegraNegocioException("O horario de fim da atividade deve ser posterior ao horario de inicio.");
        }
        LocalDate diaInicioAtividade = inicio.toLocalDate();
        LocalDate diaFimAtividade = fim.toLocalDate();
        if (diaInicioAtividade.isBefore(evento.getDataInicio()) || diaFimAtividade.isAfter(evento.getDataFim())) {
            throw new RegraNegocioException(
                    "A atividade deve ocorrer dentro do periodo do evento ("
                            + evento.getDataInicio() + " a " + evento.getDataFim() + ").");
        }
    }

    private void validarDonoEvento(Evento evento, Usuario organizador) {
        if (evento.getOrganizador() == null || !evento.getOrganizador().getId().equals(organizador.getId())) {
            throw new AcessoNegadoException("Voce nao tem permissao para gerenciar este evento.");
        }
    }
}