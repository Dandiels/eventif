package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.StatusEvento;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    List<Evento> findByStatus(StatusEvento status);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Page<Evento> findByStatusAndCategoriaId(StatusEvento status, Long categoriaId, Pageable pageable);

    @EntityGraph(attributePaths = {"categoria"})
    List<Evento> findByOrganizadorIdOrderByDataInicioDesc(Long organizadorId);

    @EntityGraph(attributePaths = {"categoria", "organizador", "atividades"})
    Optional<Evento> findWithAtividadesById(Long id);
}