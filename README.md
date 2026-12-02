# Rede Cidadã SP

Aplicativo Android acadêmico que demonstra uma interface de apoio à segurança comunitária e à mobilidade urbana em São Paulo. O projeto reúne telas de mapa e relatos, clima, mobilidade, perfil, feed demonstrativo e SOS visual. **É um protótipo**: relatos locais não são enviados às autoridades, não há autenticação real, notificações, chamada SOS, upload de mídia ou cálculo de rotas.

## Estado atual e limites

- A navegação principal usa uma única Activity e Navigation Compose (`NavHost`).
- As telas são Kotlin, Jetpack Compose e Material 3; `CitizenViewModel` concentra estado e ações compartilhadas. `IncidentRepository` e `PublicSafetyRepository` conectam o ViewModel aos dados locais e remotos.
- Relatos exibidos incluem exemplos locais. Novos relatos e confirmações são gravados no banco Room do aparelho; não existe sincronização entre usuários ou backend.
- O serviço de rede usa Ktor para consultas externas limitadas de clima, páginas públicas e Overpass/OpenStreetMap. INMET/CGE e Metrô são interpretados por texto/HTML e podem falhar; os dados de distrito, rotas, Reels e muitos indicadores continuam fixos. A consulta OSM não representa contagem oficial Smart Sampa.
- O conteúdo centralizado fica limitado a 720 dp em telas menores e 840 dp em telas muito largas; listas e áreas horizontais podem rolar em aparelhos compactos.
- Em falhas, o app mantém dados de demonstração e apresenta um aviso. O formulário exige título, endereço e descrição.
- O login, anonimato, pontuação, status de atendimento, rota segura, reels e botão SOS são demonstrações visuais. Não use as informações do protótipo para decisões de emergência.
- Google Maps SDK depende de `MAPS_API_KEY` local. Sem chave, confira a alternativa de mapa disponível no app.

## Capturas de tela

Imagens do tema claro reaproveitadas da galeria/apresentação do projeto para ilustrar o design; não são capturas desta build revisada. Algumas telas exibem dados demonstrativos. Após instalar e testar o APK, substitua-as por capturas atuais do aplicativo.

<img src="docs/screenshots/tela-01.png" alt="Tela 1 do protótipo" width="150"> <img src="docs/screenshots/tela-02.png" alt="Tela 2 do protótipo" width="150"> <img src="docs/screenshots/tela-03.png" alt="Tela 3 do protótipo" width="150">
<img src="docs/screenshots/tela-04.png" alt="Tela 4 do protótipo" width="150"> <img src="docs/screenshots/tela-05.png" alt="Tela 5 do protótipo" width="150"> <img src="docs/screenshots/tela-06.png" alt="Tela 6 do protótipo" width="150">
<img src="docs/screenshots/tela-07.png" alt="Tela 7 do protótipo" width="150"> <img src="docs/screenshots/tela-08.png" alt="Tela 8 do protótipo" width="150"> <img src="docs/screenshots/tela-09.png" alt="Tela 9 do protótipo" width="150">
<img src="docs/screenshots/tela-10.png" alt="Tela 10 do protótipo" width="150"> <img src="docs/screenshots/tela-11.png" alt="Tela 11 do protótipo" width="150"> <img src="docs/screenshots/tela-12.png" alt="Tela 12 do protótipo" width="150">

## Tecnologias

Kotlin, Android Gradle Plugin, Jetpack Compose, Material 3, Navigation Compose, ViewModel, Room, KSP, Ktor Client, Google Maps Compose e APIs/páginas públicas consultadas pelo serviço remoto.

## Requisitos de desenvolvimento

- Android Studio compatível com Android Gradle Plugin 9.4.1.
- JDK 17 ou a versão recomendada pelo Android Studio/Gradle instalado.
- Android SDK Platform 37 e Build Tools compatíveis.
- Dispositivo ou emulador Android 7.0 (API 24) ou superior.
- Conexão com internet na primeira sincronização do Gradle.
- Chave do Google Maps opcional para a visualização nativa do mapa.

## Abrir e executar

1. Clone este repositório e abra a raiz no Android Studio.
2. Aguarde o Gradle sincronizar. Se precisar do mapa Google, crie `local.properties` na raiz e adicione `MAPS_API_KEY=SUA_CHAVE`. Não envie essa chave ao Git.
3. Selecione um emulador ou aparelho e a configuração `app`; pressione Run.
4. Para gerar o APK de depuração, no Windows execute `gradlew.bat assembleDebug`. O arquivo será criado em `app/build/outputs/apk/debug/app-debug.apk`.

## Persistência

Room salva os relatos e as confirmações no armazenamento local do app. Os dados são removidos se o usuário limpar os dados ou desinstalar o aplicativo. Não há backup/sincronização na nuvem implementados.

## Estrutura principal

```text
app/src/main/java/com/example/projetorevisao/
├── MainActivity.kt                         # Activity, NavHost e composição do shell
├── data/local/                             # Room: entidade, DAO e banco local
├── data/repository/                        # Repositórios local e remoto
├── data/remote/SpPublicSafetyApiService.kt # Cliente Ktor e modelos de telemetria
└── ui/
    ├── components/                         # Mapa, ícones e navegação reutilizáveis
    ├── screens/                            # Telas Compose
    ├── theme/                              # Tema Material 3
    └── viewmodel/CitizenViewModel.kt       # Estado e ações compartilhadas
```

## Entrega e apresentação

- A apresentação em sete partes é material de apresentação do grupo; a defesa definida pelo professor é individual e inclui demonstração do app e leitura de código.
- Antes da entrega final, alinhe o escopo com a proposta aprovada, preencha os nomes/curso/docente, inclua capturas atuais, complete o diário de IA no modelo da disciplina e assine a versão release com a chave oficial do grupo.
- O APK `debug` gerado localmente é assinado com a chave de depuração desta máquina e serve para instalação/teste. Não é uma assinatura release de distribuição.

## Materiais do trabalho final

- [Checklist dos requisitos e pendências](docs/REQUISITOS_E_STATUS.md)
- [Roteiro da defesa individual](docs/defesa_individual.md)
- [Diário de uso de IA](docs/DIARIO_IA.md)
- [Relatório técnico em DOCX](docs/Relatorio_Tecnico_Rede_Cidada.docx) e [em PDF](docs/Relatorio_Tecnico_Rede_Cidada.pdf)
