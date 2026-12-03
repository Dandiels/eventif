package br.edu.ifce.eventif.config;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.StatusEvento;
import br.edu.ifce.eventif.model.TipoAtividade;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Configuration
public class DataInitializer {

    @Bean
    @Transactional
    public CommandLineRunner carregarDadosIniciais(
            PerfilRepository perfilRepository,
            UsuarioRepository usuarioRepository,
            CategoriaRepository categoriaRepository,
            EventoRepository eventoRepository,
            AtividadeRepository atividadeRepository,
            InscricaoRepository inscricaoRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            Perfil perfilAdmin = obterOuCriarPerfil(perfilRepository, "ROLE_ADMIN");
            Perfil perfilOrganizador = obterOuCriarPerfil(perfilRepository, "ROLE_ORGANIZADOR");
            Perfil perfilParticipante = obterOuCriarPerfil(perfilRepository, "ROLE_PARTICIPANTE");

            Usuario admin = obterOuCriarUsuario(
                    usuarioRepository,
                    passwordEncoder,
                    "Administrador EventIF",
                    "admin@eventif.edu.br",
                    "Admin@123",
                    perfilAdmin
            );

            Usuario organizador = obterOuCriarUsuario(
                    usuarioRepository,
                    passwordEncoder,
                    "Organizador IFCE",
                    "organizador@eventif.edu.br",
                    "Org@123",
                    perfilOrganizador
            );

            Usuario participante = obterOuCriarUsuario(
                    usuarioRepository,
                    passwordEncoder,
                    "Participante Exemplo",
                    "participante@eventif.edu.br",
                    "Part@123",
                    perfilParticipante
            );

            Categoria catComputacao = obterOuCriarCategoria(categoriaRepository, "Computação e Tecnologia");
            Categoria catCiencias = obterOuCriarCategoria(categoriaRepository, "Ciências e Inovação");

            if (eventoRepository.count() == 0) {
                LocalDate hoje = LocalDate.now();

                Evento eventoPublicado = new Evento();
                eventoPublicado.setTitulo("Semana da Computação IFCE");
                eventoPublicado.setDescricao("Palestras, minicursos e oficinas sobre desenvolvimento de software, arquitetura e pesquisa.");
                eventoPublicado.setLocal("Auditório Central - IFCE Campus Maracanaú");
                eventoPublicado.setDataInicio(hoje.plusDays(10));
                eventoPublicado.setDataFim(hoje.plusDays(13));
                eventoPublicado.setStatus(StatusEvento.PUBLICADO);
                eventoPublicado.setCategoria(catComputacao);
                eventoPublicado.setOrganizador(organizador);

                Atividade ativ1 = new Atividade();
                ativ1.setTitulo("Spring Boot na Prática");
                ativ1.setTipo(TipoAtividade.MINICURSO);
                ativ1.setMinistrante("Prof. Corneli Gomes");
                ativ1.setInicio(hoje.plusDays(10).atTime(9, 0));
                ativ1.setFim(hoje.plusDays(10).atTime(12, 0));
                ativ1.setCargaHoraria(3);
                ativ1.setVagas(30);
                eventoPublicado.adicionarAtividade(ativ1);

                Atividade ativ2 = new Atividade();
                ativ2.setTitulo("Engenharia de Software e Qualidade");
                ativ2.setTipo(TipoAtividade.PALESTRA);
                ativ2.setMinistrante("Profa. Mariana Silva");
                ativ2.setInicio(hoje.plusDays(11).atTime(14, 0));
                ativ2.setFim(hoje.plusDays(11).atTime(16, 0));
                ativ2.setCargaHoraria(2);
                ativ2.setVagas(50);
                eventoPublicado.adicionarAtividade(ativ2);

                Evento eventoEncerrado = new Evento();
                eventoEncerrado.setTitulo("Jornada de Inovação e Pesquisa");
                eventoEncerrado.setDescricao("Mostra de projetos científicos, oficinas práticas e apresentações acadêmicas.");
                eventoEncerrado.setLocal("Laboratório de Inovação - IFCE");
                eventoEncerrado.setDataInicio(hoje.minusDays(15));
                eventoEncerrado.setDataFim(hoje.minusDays(12));
                eventoEncerrado.setStatus(StatusEvento.ENCERRADO);
                eventoEncerrado.setCategoria(catCiencias);
                eventoEncerrado.setOrganizador(organizador);

                Atividade ativEncerrada = new Atividade();
                ativEncerrada.setTitulo("Oficina de Análise de Dados");
                ativEncerrada.setTipo(TipoAtividade.OFICINA);
                ativEncerrada.setMinistrante("Dr. Carlos Alberto");
                ativEncerrada.setInicio(hoje.minusDays(14).atTime(8, 30));
                ativEncerrada.setFim(hoje.minusDays(14).atTime(11, 30));
                ativEncerrada.setCargaHoraria(3);
                ativEncerrada.setVagas(25);
                eventoEncerrado.adicionarAtividade(ativEncerrada);

                eventoRepository.save(eventoPublicado);
                eventoRepository.save(eventoEncerrado);

                Atividade atividadeSalva = atividadeRepository.findByEventoIdOrderByInicioAsc(eventoEncerrado.getId())
                        .stream()
                        .findFirst()
                        .orElse(null);

                if (atividadeSalva != null && !inscricaoRepository.existsByUsuarioIdAndAtividadeId(participante.getId(), atividadeSalva.getId())) {
                    Inscricao inscricao = new Inscricao(
                            LocalDateTime.now().minusDays(20),
                            true,
                            participante,
                            atividadeSalva
                    );
                    inscricaoRepository.save(inscricao);
                }
            }
        };
    }

    private Perfil obterOuCriarPerfil(PerfilRepository perfilRepository, String nome) {
        return perfilRepository.findByNome(nome)
                .orElseGet(() -> perfilRepository.save(new Perfil(nome)));
    }

    private Usuario obterOuCriarUsuario(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            String nome,
            String email,
            String senhaPura,
            Perfil perfil) {
        return usuarioRepository.findByEmail(email)
                .orElseGet(() -> {
                    Usuario usuario = new Usuario();
                    usuario.setNome(nome);
                    usuario.setEmail(email);
                    usuario.setSenha(passwordEncoder.encode(senhaPura));
                    usuario.setAtivo(true);
                    usuario.adicionarPerfil(perfil);
                    return usuarioRepository.save(usuario);
                });
    }

    private Categoria obterOuCriarCategoria(CategoriaRepository categoriaRepository, String nome) {
        return categoriaRepository.findByNomeIgnoreCase(nome)
                .orElseGet(() -> categoriaRepository.save(new Categoria(nome)));
    }
}