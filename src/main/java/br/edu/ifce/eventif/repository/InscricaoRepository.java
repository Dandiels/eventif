package br.edu.ifce.eventif.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.ifce.eventif.model.Inscricao;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    long countByAtividadeId(Long atividadeId);

    @Query("""
            SELECT COUNT(i) > 0
            FROM Inscricao i
            WHERE i.usuario.id = :usuarioId
              AND i.atividade.id <> :atividadeId
              AND i.atividade.inicio < :fim
              AND i.atividade.fim > :inicio
            """)
    boolean existsConflitoHorario(
            @Param("usuarioId") Long usuarioId,
            @Param("atividadeId") Long atividadeId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim);

    Optional<Inscricao> findByIdAndUsuarioId(Long id, Long usuarioId);

    @EntityGraph(attributePaths = {"atividade", "atividade.evento", "atividade.evento.categoria"})
    List<Inscricao> findByUsuarioIdOrderByAtividadeInicioAsc(Long usuarioId);

    @EntityGraph(attributePaths = {"usuario"})
    List<Inscricao> findByAtividadeIdOrderByUsuarioNomeAsc(Long atividadeId);

    @EntityGraph(attributePaths = {"atividade", "atividade.evento"})
    List<Inscricao> findByUsuarioIdAndAtividadeEventoIdAndPresenteTrueOrderByAtividadeInicioAsc(
            Long usuarioId, Long eventoId);
}