package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PerfilRepository perfilRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Usuario cadastrarParticipante(String nome, String email, String senhaPura) {
        String emailNormalizado = normalizarEmail(email);
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new RegraNegocioException("Ja existe uma conta cadastrada com este e-mail.");
        }

        Perfil perfilParticipante = perfilRepository.findByNome("ROLE_PARTICIPANTE")
                .orElseThrow(() -> new RegraNegocioException("Perfil ROLE_PARTICIPANTE nao encontrado."));

        Usuario usuario = new Usuario();
        usuario.setNome(nome.trim());
        usuario.setEmail(emailNormalizado);
        usuario.setSenha(passwordEncoder.encode(senhaPura));
        usuario.setAtivo(true);
        usuario.adicionarPerfil(perfilParticipante);

        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        String emailNormalizado = normalizarEmail(email);
        return usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new RegraNegocioException("Usuario nao encontrado."));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodosOrdenados() {
        return usuarioRepository.findAllByOrderByNomeAsc();
    }

    public Usuario alternarPerfilOrganizador(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RegraNegocioException("Usuario nao encontrado."));

        Perfil perfilOrganizador = perfilRepository.findByNome("ROLE_ORGANIZADOR")
                .orElseThrow(() -> new RegraNegocioException("Perfil ROLE_ORGANIZADOR nao encontrado."));

        if (usuario.temPerfil("ROLE_ORGANIZADOR")) {
            usuario.removerPerfil(perfilOrganizador);
        } else {
            usuario.adicionarPerfil(perfilOrganizador);
        }

        return usuarioRepository.save(usuario);
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}