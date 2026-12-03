package br.edu.ifce.eventif.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.TipoAtividade;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.AtividadeResumo;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.RegraNegocioException;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/organizador")
public class OrganizadorController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;
    private final InscricaoService inscricaoService;

    public OrganizadorController(
            EventoService eventoService,
            CategoriaService categoriaService,
            UsuarioService usuarioService,
            InscricaoService inscricaoService) {
        this.eventoService = eventoService;
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/eventos")
    public String meusEventos(Principal principal, Model model) {
        Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
        List<Evento> eventos = eventoService.listarEventosDoOrganizador(organizador.getId());
        model.addAttribute("eventos", eventos);
        return "organizador/eventos";
    }

    @GetMapping("/eventos/novo")
    public String novoEventoForm(Model model) {
        if (!model.containsAttribute("eventoForm")) {
            model.addAttribute("eventoForm", new EventoForm());
        }
        model.addAttribute("categorias", categoriaService.listarTodas());
        return "organizador/evento-form";
    }

    @PostMapping("/eventos")
    public String criarEvento(
            @Valid @ModelAttribute("eventoForm") EventoForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "organizador/evento-form";
        }

        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            eventoService.criarEvento(
                    form.getTitulo(),
                    form.getDescricao(),
                    form.getLocal(),
                    form.getDataInicio(),
                    form.getDataFim(),
                    form.getCategoriaId(),
                    organizador
            );
            redirectAttributes.addFlashAttribute("sucesso", "Evento criado em rascunho com sucesso!");
            return "redirect:/organizador/eventos";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "organizador/evento-form";
        }
    }

    @GetMapping("/eventos/{id}/editar")
    public String editarEventoForm(@PathVariable Long id, Principal principal, Model model) {
        Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
        Evento evento = eventoService.buscarEventoDoOrganizador(id, organizador);

        if (!model.containsAttribute("eventoForm")) {
            EventoForm form = new EventoForm();
            form.setId(evento.getId());
            form.setTitulo(evento.getTitulo());
            form.setDescricao(evento.getDescricao());
            form.setLocal(evento.getLocal());
            form.setDataInicio(evento.getDataInicio());
            form.setDataFim(evento.getDataFim());
            form.setCategoriaId(evento.getCategoria().getId());
            model.addAttribute("eventoForm", form);
        }

        model.addAttribute("categorias", categoriaService.listarTodas());
        return "organizador/evento-form";
    }

    @PostMapping("/eventos/{id}")
    public String atualizarEvento(
            @PathVariable Long id,
            @Valid @ModelAttribute("eventoForm") EventoForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            form.setId(id);
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "organizador/evento-form";
        }

        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            eventoService.atualizarEvento(
                    id,
                    form.getTitulo(),
                    form.getDescricao(),
                    form.getLocal(),
                    form.getDataInicio(),
                    form.getDataFim(),
                    form.getCategoriaId(),
                    organizador
            );
            redirectAttributes.addFlashAttribute("sucesso", "Evento atualizado com sucesso!");
            return "redirect:/organizador/eventos";
        } catch (RegraNegocioException ex) {
            form.setId(id);
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "organizador/evento-form";
        }
    }

    @PostMapping("/eventos/{id}/excluir")
    public String excluirEvento(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            eventoService.excluirEvento(id, organizador);
            redirectAttributes.addFlashAttribute("sucesso", "Evento excluído com sucesso.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/publicar")
    public String publicarEvento(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            eventoService.publicarEvento(id, organizador);
            redirectAttributes.addFlashAttribute("sucesso", "Evento publicado com sucesso!");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/encerrar")
    public String encerrarEvento(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            eventoService.encerrarEvento(id, organizador);
            redirectAttributes.addFlashAttribute("sucesso", "Evento encerrado com sucesso!");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @GetMapping("/eventos/{eventoId}/atividades")
    public String atividadesDoEvento(
            @PathVariable Long eventoId,
            @RequestParam(required = false) Long editarId,
            Principal principal,
            Model model) {
        Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, organizador);
        List<AtividadeResumo> atividades = eventoService.listarAtividadesComVagas(eventoId);

        if (!model.containsAttribute("atividadeForm")) {
            AtividadeForm form = new AtividadeForm();
            if (editarId != null) {
                Atividade existente = eventoService.buscarAtividadeDoOrganizador(editarId, organizador);
                form.setId(existente.getId());
                form.setTitulo(existente.getTitulo());
                form.setTipo(existente.getTipo());
                form.setMinistrante(existente.getMinistrante());
                form.setInicio(existente.getInicio());
                form.setFim(existente.getFim());
                form.setCargaHoraria(existente.getCargaHoraria());
                form.setVagas(existente.getVagas());
            }
            model.addAttribute("atividadeForm", form);
        }

        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividades);
        model.addAttribute("tiposAtividade", TipoAtividade.values());
        return "organizador/atividades";
    }

    @PostMapping("/eventos/{eventoId}/atividades")
    public String salvarAtividade(
            @PathVariable Long eventoId,
            @Valid @ModelAttribute("atividadeForm") AtividadeForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, organizador);

        if (bindingResult.hasErrors()) {
            model.addAttribute("evento", evento);
            model.addAttribute("atividades", eventoService.listarAtividadesComVagas(eventoId));
            model.addAttribute("tiposAtividade", TipoAtividade.values());
            return "organizador/atividades";
        }

        try {
            if (form.getId() == null) {
                eventoService.criarAtividade(
                        eventoId,
                        form.getTitulo(),
                        form.getTipo(),
                        form.getMinistrante(),
                        form.getInicio(),
                        form.getFim(),
                        form.getCargaHoraria(),
                        form.getVagas(),
                        organizador
                );
                redirectAttributes.addFlashAttribute("sucesso", "Atividade adicionada ao evento!");
            } else {
                eventoService.atualizarAtividade(
                        form.getId(),
                        form.getTitulo(),
                        form.getTipo(),
                        form.getMinistrante(),
                        form.getInicio(),
                        form.getFim(),
                        form.getCargaHoraria(),
                        form.getVagas(),
                        organizador
                );
                redirectAttributes.addFlashAttribute("sucesso", "Atividade atualizada com sucesso!");
            }
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("evento", evento);
            model.addAttribute("atividades", eventoService.listarAtividadesComVagas(eventoId));
            model.addAttribute("tiposAtividade", TipoAtividade.values());
            return "organizador/atividades";
        }
    }

    @PostMapping("/eventos/{eventoId}/atividades/{atividadeId}/excluir")
    public String excluirAtividade(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            eventoService.excluirAtividade(atividadeId, organizador);
            redirectAttributes.addFlashAttribute("sucesso", "Atividade removida.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @GetMapping("/atividades/{atividadeId}/presencas")
    public String presencasForm(@PathVariable Long atividadeId, Principal principal, Model model) {
        Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
        Atividade atividade = inscricaoService.buscarAtividadeParaPresenca(atividadeId, organizador);
        List<Inscricao> inscricoes = inscricaoService.listarInscritosDaAtividade(atividadeId, organizador);

        model.addAttribute("atividade", atividade);
        model.addAttribute("inscricoes", inscricoes);
        return "organizador/presencas";
    }

    @PostMapping("/atividades/{atividadeId}/presencas")
    public String salvarPresencas(
            @PathVariable Long atividadeId,
            @RequestParam(name = "presentesIds", required = false) List<Long> presentesIds,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            inscricaoService.atualizarPresencas(atividadeId, presentesIds, organizador);
            redirectAttributes.addFlashAttribute("sucesso", "Presenças registradas com sucesso!");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/atividades/" + atividadeId + "/presencas";
    }
}