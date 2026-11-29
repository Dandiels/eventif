package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Inscricao;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    long countByAtividadeId(Long atividadeId);

    Optional<Inscricao> findByIdAndUsuarioId(Long id, Long usuarioId);

    @EntityGraph(attributePaths = {"atividade", "atividade.evento", "atividade.evento.categoria"})
    List<Inscricao> findByUsuarioIdOrderByAtividadeInicioAsc(Long usuarioId);

    @EntityGraph(attributePaths = {"usuario"})
    List<Inscricao> findByAtividadeIdOrderByUsuarioNomeAsc(Long atividadeId);

    @EntityGraph(attributePaths = {"atividade", "atividade.evento"})
    List<Inscricao> findByUsuarioIdAndAtividadeEventoIdAndPresenteTrueOrderByAtividadeInicioAsc(
            Long usuarioId, Long eventoId);
}