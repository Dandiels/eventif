package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.service.AtividadeResumo;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.RegraNegocioException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class HomeController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;

    public HomeController(EventoService eventoService, CategoriaService categoriaService) {
        this.eventoService = eventoService;
        this.categoriaService = categoriaService;
    }

    @GetMapping("/")
    public String index(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), 6, Sort.by("dataInicio").ascending());
        Page<Evento> eventosPage = eventoService.listarEventosPublicados(categoriaId, pageable);

        model.addAttribute("eventosPage", eventosPage);
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("categoriaSelecionada", categoriaId);
        return "index";
    }

    @GetMapping("/eventos/{id}")
    public String detalhesEvento(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Evento evento = eventoService.buscarEventoPublicadoPorId(id);
            List<AtividadeResumo> atividades = eventoService.listarAtividadesComVagas(id);
            model.addAttribute("evento", evento);
            model.addAttribute("atividades", atividades);
            return "eventos/detalhes";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/";
        }
    }
}