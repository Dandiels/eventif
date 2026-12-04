# EventIF - Sistema de Gestão de Eventos Acadêmicos

## Integrantes

- Daniel Freitas da Silva

## Vídeo Explicativo

- Link do vídeo: (https://youtu.be/te_zuVD87E0)

## Pré-requisitos

- Java 21 (JDK 21)
- Apache Maven 3.9+ (caso deseje rodar localmente sem container de build)
- Docker Engine e Docker Compose (para execução completa via containers)
- MySQL 8.4 (caso opte por rodar a aplicação fora do Docker com banco local)

## Como Subir o Projeto (Docker Compose)

1. Na raiz do repositório, garanta que a porta externa padrão do banco no `docker-compose.yml` não conflita com nenhum MySQL local já ativo (se necessário, ajuste `DB_EXTERNAL_PORT`, por exemplo `DB_EXTERNAL_PORT=3307`).
2. Suba o banco de dados e a aplicação com o comando:

```bash
docker compose up -d --build
```

3. Acompanhe os logs da aplicação até a conclusão da inicialização e a disponibilidade do servidor:

```bash
docker compose logs -f app
```

4. Com a aplicação em execução, acesse no navegador: (http://localhost:8080)

Para encerrar os containers ao finalizar o uso:

```bash
docker compose down
```

## Variáveis de Ambiente e Configurações

O `docker-compose.yml` utiliza as seguintes variáveis de ambiente (todas com valores padrão definidos, podendo ser sobrescritas no terminal ou em um arquivo `.env` na raiz do projeto):

| Variável | Descrição | Valor Padrão |
| :--- | :--- | :--- |
| `DB_NAME` | Nome do banco de dados MySQL | `eventif` |
| `DB_USER` | Usuário da aplicação no MySQL | `eventif` |
| `DB_PASSWORD` | Senha do usuário da aplicação no MySQL | `Eventif@2026` |
| `DB_ROOT_PASSWORD` | Senha do usuário `root` do container MySQL | `RootEventif@2026` |
| `DB_EXTERNAL_PORT` | Porta externa exposta pelo MySQL no host | `3307` |
| `APP_PORT` | Porta externa exposta pela aplicação no host | `8080` |

## Usuários de Teste

Na carga inicial da aplicação, são disponibilizados usuários de teste para acessar os diferentes perfis do sistema:

| Perfil | E-mail | Senha | Escopo Principal |
| :--- | :--- | :--- | :--- |
| **Administrador** | `admin@eventif.edu.br` | `Admin@123` | Gerenciamento de categorias e concessão/revogação de papel de organizador |
| **Organizador** | `organizador@eventif.edu.br` | `Org@123` | CRUD de eventos (`RASCUNHO`, `PUBLICADO`, `ENCERRADO`), CRUD de atividades e registro de presenças |
| **Participante** | `participante@eventif.edu.br` | `Part@123` | Inscrição e cancelamento em atividades, acompanhamento de presenças e emissão de certificado |

## Stack Tecnológica

- **Linguagem e Runtime:** Java 21
- **Framework Web e Dados:** Spring Boot 3, Spring MVC, Spring Data JPA / Hibernate ORM, Bean Validation
- **Segurança:** Spring Security com autenticação via formulário (`/login`), `BCryptPasswordEncoder`, autorização por perfil (`ROLE_ADMIN`, `ROLE_ORGANIZADOR`, `ROLE_PARTICIPANTE`) e proteção CSRF
- **Interface:** Thymeleaf com layout compartilhado em fragments
- **Banco de Dados:** MySQL 8.4
- **Build e Infraestrutura:** Apache Maven, Docker e Docker Compose

## Funcionalidades Implementadas

### Requisitos Funcionais e Regras de Negócio
- **Acesso e Perfis:** Cadastro de participantes com atribuição de `ROLE_PARTICIPANTE`, autenticação em `/login`, e-mail normalizado e único, e controle administrativo de categorias e usuários organizadores.
- **Eventos e Atividades:** Criação de eventos em `RASCUNHO`, publicação e encerramento, cadastro e edição de atividades (tipo, ministrante, horário, carga horária e vagas) com validação de intervalo dentro do evento, consistência de carga horária e ajuste de vagas sem violar inscrições existentes.
- **Inscrições, Presenças e Certificados:** Vitrine pública paginada de eventos `PUBLICADO` com filtro por categoria, inscrição respeitando status e capacidade, cancelamento antes do início da atividade sem evento `ENCERRADO`, registro de presença por checkboxes pelo organizador e emissão de certificado em evento `ENCERRADO` com ao menos uma presença, somando apenas a carga horária das atividades presentes.

### Segurança e Interface
- **Segurança:** Senhas codificadas com BCrypt, bloqueio de rotas por perfil (`403`), verificação de posse de recursos para organizadores, proteção CSRF em formulários e ocultação de ações conforme o perfil autenticado.
- **Interface Thymeleaf:** Telas para fluxos público, de participante, de organizador e de administrador com layout compartilhado e mensagens de feedback de sucesso, erro e validação.

## Visão Geral da Estrutura do Projeto

- `src/main/java/br/edu/ifce/eventif`
  - `config/` — Configuração da aplicação, `PasswordEncoder` e carga inicial (`DataInitializer`)
  - `controller/` — Controllers MVC (público, autenticação, participante, organizador, admin e tratamento global de exceções)
  - `dto/` — Objetos de transferência de dados usados nos formulários web com regras de validação (`Bean Validation`)
  - `model/` — Entidades JPA (`Usuario`, `Categoria`, `Evento`, `Atividade`, `Inscricao`) e enums de domínio
  - `repository/` — Interfaces Spring Data JPA com consultas personalizadas e paginação
  - `security/` — Configuração do Spring Security e regras de autorização por rota e perfil
  - `service/` — Regras de negócio, validações, controle de posse e geração de certificado em PDF
- `src/main/resources`
  - `templates/` — Páginas Thymeleaf organizadas por perfil e layout compartilhado (`fragments`)
  - `static/` — Arquivos estáticos (CSS, JS e imagens)
  - `application.properties` — Configurações da aplicação e conexão com o banco de dados
- `Dockerfile` — Build multi-stage da aplicação Java 21 com Maven
- `docker-compose.yml` — Orquestração dos serviços `db` (MySQL 8.4) e `app` (Spring Boot)
- `pom.xml` — Dependências Maven (Spring Boot, Spring Security, Thymeleaf, Spring Data JPA, MySQL Connector, OpenPDF)

## Extras Implementados

- **EX02 — Impedir inscrição em atividades com horários sobrepostos:** Validação no `InscricaoRepository` e no `InscricaoService` bloqueando inscrições quando o participante já possui outra atividade cujo intervalo `[início, fim)` colide com a nova atividade.
- **EX03 — Certificado em PDF:** Geração e download de certificado em formato `application/pdf` no servidor (`CertificadoPdfService` utilizando OpenPDF), mantendo todas as validações de evento encerrado e presença confirmada.
- **Não implementados:** `EX01` (lista de espera com promoção automática) e `EX04` (testes automatizados JUnit).