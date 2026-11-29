package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Atividade;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    List<Atividade> findByEventoIdOrderByInicioAsc(Long eventoId);

    @EntityGraph(attributePaths = {"evento"})
    Optional<Atividade> findWithEventoById(Long id);
}