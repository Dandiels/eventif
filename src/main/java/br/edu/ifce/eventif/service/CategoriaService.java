package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Categoria buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Categoria nao encontrada."));
    }

    public Categoria criar(String nome) {
        String nomeLimpo = nome == null ? "" : nome.trim();
        if (categoriaRepository.existsByNomeIgnoreCase(nomeLimpo)) {
            throw new RegraNegocioException("Ja existe uma categoria com esse nome.");
        }
        Categoria categoria = new Categoria(nomeLimpo);
        return categoriaRepository.save(categoria);
    }

    public Categoria atualizar(Long id, String nome) {
        Categoria categoria = buscarPorId(id);
        String nomeLimpo = nome == null ? "" : nome.trim();
        categoriaRepository.findByNomeIgnoreCase(nomeLimpo)
                .filter(outra -> !outra.getId().equals(id))
                .ifPresent(outra -> {
                    throw new RegraNegocioException("Ja existe outra categoria com esse nome.");
                });

        categoria.setNome(nomeLimpo);
        return categoriaRepository.save(categoria);
    }

    public void excluir(Long id) {
        Categoria categoria = buscarPorId(id);
        if (!categoria.getEventos().isEmpty()) {
            throw new RegraNegocioException("Nao e possivel excluir uma categoria que possui eventos vinculados.");
        }
        categoriaRepository.delete(categoria);
    }
}