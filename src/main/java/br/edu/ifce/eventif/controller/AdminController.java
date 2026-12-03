package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.RegraNegocioException;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;

    public AdminController(CategoriaService categoriaService, UsuarioService usuarioService) {
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String painelAdmin(Model model) {
        if (!model.containsAttribute("categoriaForm")) {
            model.addAttribute("categoriaForm", new CategoriaForm());
        }
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("usuarios", usuarioService.listarTodosOrdenados());
        return "admin/painel";
    }

    @GetMapping("/categorias/{id}/editar")
    public String editarCategoriaForm(@PathVariable Long id, Model model) {
        Categoria categoria = categoriaService.buscarPorId(id);
        CategoriaForm form = new CategoriaForm();
        form.setId(categoria.getId());
        form.setNome(categoria.getNome());

        model.addAttribute("categoriaForm", form);
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("usuarios", usuarioService.listarTodosOrdenados());
        return "admin/painel";
    }

    @PostMapping("/categorias")
    public String salvarCategoria(
            @Valid @ModelAttribute("categoriaForm") CategoriaForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("usuarios", usuarioService.listarTodosOrdenados());
            return "admin/painel";
        }

        try {
            if (form.getId() == null) {
                categoriaService.criar(form.getNome());
                redirectAttributes.addFlashAttribute("sucesso", "Categoria criada com sucesso!");
            } else {
                categoriaService.atualizar(form.getId(), form.getNome());
                redirectAttributes.addFlashAttribute("sucesso", "Categoria atualizada com sucesso!");
            }
            return "redirect:/admin";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/admin";
        }
    }

    @PostMapping("/categorias/{id}/excluir")
    public String excluirCategoria(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            categoriaService.excluir(id);
            redirectAttributes.addFlashAttribute("sucesso", "Categoria excluída com sucesso.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/usuarios/{id}/organizador")
    public String alternarOrganizador(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            usuarioService.alternarPerfilOrganizador(id);
            redirectAttributes.addFlashAttribute("sucesso", "Perfil de organizador atualizado com sucesso!");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/admin";
    }
}