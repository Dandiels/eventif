package br.edu.ifce.eventif.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.CertificadoDados;
import br.edu.ifce.eventif.service.CertificadoPdfService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.RegraNegocioException;
import br.edu.ifce.eventif.service.UsuarioService;

@Controller
@RequestMapping("/participante")
public class ParticipanteController {

    private final InscricaoService inscricaoService;
    private final UsuarioService usuarioService;
    private final CertificadoPdfService certificadoPdfService;

    public ParticipanteController(
            InscricaoService inscricaoService,
            UsuarioService usuarioService,
            CertificadoPdfService certificadoPdfService) {
        this.inscricaoService = inscricaoService;
        this.usuarioService = usuarioService;
        this.certificadoPdfService = certificadoPdfService;
    }

    @PostMapping("/atividades/{atividadeId}/inscrever")
    public String inscrever(
            @PathVariable Long atividadeId,
            @RequestParam Long eventoId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario participante = usuarioService.buscarPorEmail(principal.getName());
            inscricaoService.inscrever(atividadeId, participante);
            redirectAttributes.addFlashAttribute("sucesso", "Inscrição realizada com sucesso!");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/eventos/" + eventoId;
    }

    @GetMapping("/inscricoes")
    public String minhasInscricoes(Principal principal, Model model) {
        Usuario participante = usuarioService.buscarPorEmail(principal.getName());
        List<Inscricao> inscricoes = inscricaoService.listarMinhasInscricoes(participante.getId());
        model.addAttribute("inscricoes", inscricoes);
        model.addAttribute("agora", LocalDateTime.now());
        return "participante/inscricoes";
    }

    @PostMapping("/inscricoes/{inscricaoId}/cancelar")
    public String cancelarInscricao(
            @PathVariable Long inscricaoId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario participante = usuarioService.buscarPorEmail(principal.getName());
            inscricaoService.cancelarInscricao(inscricaoId, participante);
            redirectAttributes.addFlashAttribute("sucesso", "Inscrição cancelada com sucesso.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/participante/inscricoes";
    }

    @GetMapping("/eventos/{eventoId}/certificado")
    public String emitirCertificado(
            @PathVariable Long eventoId,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario participante = usuarioService.buscarPorEmail(principal.getName());
            CertificadoDados certificado = inscricaoService.gerarCertificado(eventoId, participante);
            model.addAttribute("certificado", certificado);
            model.addAttribute("dataEmissao", LocalDate.now());
            return "participante/certificado";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/participante/inscricoes";
        }
    }

    @GetMapping("/eventos/{eventoId}/certificado/pdf")
    public ResponseEntity<byte[]> baixarCertificadoPdf(
            @PathVariable Long eventoId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario participante = usuarioService.buscarPorEmail(principal.getName());
            CertificadoDados certificado = inscricaoService.gerarCertificado(eventoId, participante);
            byte[] pdfBytes = certificadoPdfService.gerarPdf(certificado);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"certificado-evento-" + eventoId + ".pdf\"")
                    .body(pdfBytes);
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, "/participante/inscricoes")
                    .build();
        }
    }
}