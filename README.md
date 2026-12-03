# Rede Cidadã SP

Aplicativo Android em que moradores de São Paulo avisam uns aos outros sobre o que acontece na rua: relatos no mapa (com foto e vídeo), SOS para contatos de confiança, status de metrô/trem, previsão de ônibus e clima. O app conversa com um servidor próprio (Ktor + PostgreSQL) publicado no Railway e está **publicado no Google Play em teste fechado**, aprovado pelo Google em 03/12/2026.

> O app é independente: não representa governo nem polícia, e os relatos **não** são enviados às autoridades. Em emergência, ligue 190.

## Estado atual (dezembro de 2026)

| Área | O que funciona hoje |
|---|---|
| Conta | Cadastro e login reais (JWT com renovação automática), modo visitante, aceite dos termos, exclusão de conta pelo app e pela web |
| Relatos | Mapa com relatos de moradores, filtros por categoria e raio, publicação com texto, foto ou vídeo, confirmar, denunciar e bloquear autor |
| Banco local | Room guarda os relatos no aparelho e sincroniza com o servidor; a lista é observada por `Flow` |
| Vídeos | Feed estilo Reels com os vídeos dos relatos, com cache local para arquivos grandes |
| SOS | Segurar 2 s abre o WhatsApp (ou SMS) com mensagem e localização para os guardiões cadastrados; o alerta fica registrado no servidor. O app não liga para a polícia sozinho |
| Mobilidade | Status das linhas concedidas (ARTESP) e previsão de ônibus (SPTrans Olho Vivo), sempre via servidor |
| Clima | Temperatura e condição atuais (Open-Meteo); sem resposta, mostra "Clima indisponível" |
| Moderação | Relato com 3 denúncias de pessoas diferentes fica oculto até revisão |
| Publicação | AAB 1.0.1 assinado, teste fechado ativo no Google Play; política de privacidade, termos e exclusão de conta no ar |

**Limites conhecidos:** linhas do Metrô (1, 2, 3 e 15) e da CPTM ainda não aparecem no status (a API da ARTESP cobre só as concedidas); não há rotas calculadas nem notificações push; os dados de perfil editáveis (foto, telefone, endereço) ficam só no aparelho.

## Capturas de tela

Capturas do app real (as mesmas da Play Store). Os relatos que aparecem foram criados num servidor local de teste, não em produção.

<img src="loja/prints/01-inicio.png" alt="Início: mapa com relatos" width="180"> <img src="loja/prints/02-relatos.png" alt="Relatos perto de você" width="180"> <img src="loja/prints/03-sos.png" alt="SOS para os guardiões" width="180"> <img src="loja/prints/04-mobilidade.png" alt="Mobilidade: trilhos e ônibus" width="180">

## Arquitetura

```text
App Android (Kotlin, Compose, MVVM)
  ├─ Room (cache local dos relatos)
  ├─ Ktor Client ──HTTPS──► Servidor Ktor (Railway) ──► PostgreSQL 18 (Flyway)
  │                              ├─► ARTESP (via intermediário em São Paulo, Vercel)
  │                              └─► SPTrans Olho Vivo
  ├─ Ktor Client ──► Open-Meteo (clima)
  └─ Google Maps Compose
```

- **MVVM:** `CitizenViewModel`, `AuthViewModel` e `TransitViewModel` guardam o estado das telas; as telas Compose só exibem e chamam ações.
- **Repositórios:** `IncidentRepository` (Room + servidor) e `PublicSafetyRepository` (clima e catálogo de fontes) separam a UI dos dados.
- **Rede:** `BackendHttp` centraliza o Ktor Client (timeouts, token, renovação do token e tratamento de erro em `ApiResult`).
- **Servidor (`:server`):** Ktor + Netty, JWT, senhas com BCrypt, limite de tentativas de login, HikariCP, migrações Flyway, mídia em volume persistente, testes com Postgres embutido.

## Tecnologias

Kotlin 2.2, Jetpack Compose, Material 3, Navigation Compose, ViewModel, Room + KSP, Ktor Client 3 e corrotinas, Google Maps Compose. Servidor: Ktor Server, PostgreSQL 18, Flyway, HikariCP, JWT, BCrypt, Docker no Railway.

## Requisitos de desenvolvimento

- Android Studio com Android Gradle Plugin 9.4.1 (use o JBR do próprio Android Studio como JDK).
- Android SDK Platform 37; aparelho ou emulador Android 7.0 (API 24) ou superior.
- Internet na primeira sincronização do Gradle.
- `MAPS_API_KEY` no `local.properties` para o mapa do Google (sem ela, o app usa o mapa alternativo).

## Abrir e executar

1. Clone o repositório e abra a raiz no Android Studio. Aguarde o Gradle sincronizar.
2. Crie `local.properties` na raiz com `MAPS_API_KEY=SUA_CHAVE` (nunca envie esse arquivo ao Git).
3. Por padrão o app usa o servidor de produção. Para usar um servidor local, acrescente `BACKEND_URL=http://SEU_IP:8080/api/v1`.
4. Selecione um aparelho ou emulador e a configuração `app`; clique em Run.

Comandos (Windows):

```powershell
.\gradlew.bat assembleDebug        # APK de depuração
.\gradlew.bat :app:testDebugUnitTest :server:test   # testes do app e do servidor
.\gradlew.bat :server:run          # servidor local em http://localhost:8080
```

Para instalar pela loja: entre no teste fechado pelo link https://play.google.com/apps/testing/br.com.redecidada.app (só para contas na lista de testadores).

## Persistência

- **No aparelho (Room):** tabela `incidents` com os relatos, confirmações e anexos; migrações v1→v3 preservam o que já estava salvo. Escolhido porque os relatos são registros estruturados, consultados e atualizados como linhas, e o `Flow` do DAO atualiza a tela sozinho. SharedPreferences guarda só a sessão e os dados de perfil locais.
- **No servidor (PostgreSQL):** usuários, relatos, mídias, comentários, confirmações, denúncias, bloqueios, guardiões, alertas SOS e tokens de renovação (`server/src/main/resources/db/migration`).

## Estrutura principal

```text
app/src/main/java/com/example/projetorevisao/
├── MainActivity.kt          # Activity única, NavHost e barra inferior
├── data/local/              # Room: banco, DAO e entidade
├── data/remote/             # Ktor: BackendHttp, AuthApi, SosApi, TransitApi, clima
├── data/repository/         # IncidentRepository e PublicSafetyRepository
├── data/session/            # sessão e perfil local
└── ui/                      # telas, componentes, design system, tema e ViewModels
server/                      # API Ktor + PostgreSQL (deploy no Railway)
relay-artesp/                # intermediário em São Paulo para a API da ARTESP
```

## Testes

52 testes automatizados: 16 no app (regras da tela inicial, perfil, catálogo de fontes) e 36 no servidor (autenticação, relatos, moderação, SOS, transporte e importação de dados), rodando com Postgres embutido.

## Materiais do trabalho final

- [Checklist dos requisitos e pendências](docs/REQUISITOS_E_STATUS.md)
- [Roteiro da defesa individual](docs/defesa_individual.md)
- [APK assinado (versão 1.0.1)](entrega/RedeCidada-1.0.1.apk): para instalar direto no aparelho. Se o app já estiver instalado pela Play Store, desinstale antes, porque a assinatura é diferente
- [Diário de uso de IA](docs/DIARIO_IA.md)
- [Relatório técnico em DOCX](docs/Relatorio_Tecnico_Rede_Cidada.docx) e [em PDF](docs/Relatorio_Tecnico_Rede_Cidada.pdf)
- [Respostas do Play Console](PLAY_CONSOLE_RESPOSTAS.md)
