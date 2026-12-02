# Rede Cidadã SP

**Protótipo acadêmico Android de segurança comunitária e mobilidade urbana.** A proposta é reunir relatos comunitários, informações de contexto e recursos de apoio para quem circula por São Paulo. Os dados de ocorrência, mobilidade e segurança exibidos como exemplo não são alertas oficiais nem fatos confirmados.

## O que o protótipo faz

- **Início:** mostra mapa, relatos de demonstração, busca e filtros.
- **Novo relato:** valida título, endereço e descrição; salva o registro no banco Room local do aparelho. Não publica o relato nem o envia a autoridades.
- **Clima e contexto:** tenta consultar Open-Meteo, páginas do INMET e CGE. Parte dessas consultas é textual/aproximada; em falhas, a tela usa valores demonstrativos.
- **Mobilidade:** apresenta linhas e trajetos ilustrativos. A consulta do Metrô só procura o texto “Velocidade Reduzida” em uma página HTML para a Linha 1; não confirma a situação operacional completa.
- **Reels, perfil e SOS:** são telas demonstrativas. Não existe autenticação real, reprodução de vídeos publicados, análise por IA, ligação SOS, envio de localização ou notificação a contatos.

## Arquitetura e fluxo de dados

O projeto usa Kotlin, Jetpack Compose e Material 3, organizado em partes inspiradas em MVVM. `MainActivity` cria o `CitizenViewModel` com uma fábrica e fornece os repositórios. A navegação entre onboarding, login, início, mobilidade, reels, SOS e perfil usa Navigation Compose (`NavHost`).

Fluxo simplificado: **tela Compose → ação no ViewModel → repositório → Room ou serviço remoto → estado atualizado → recomposição da tela**.

- **UI (`ui/screens`, `ui/components`):** desenha telas e componentes; encaminha eventos do usuário.
- **`CitizenViewModel`:** mantém estado observável, filtros, seleção de bairro e ações. Dados de exemplo antigos e registros salvos com os IDs da demonstração são apresentados como fictícios.
- **`IncidentRepository` + Room:** persistem relatos no SQLite local; o DAO expõe registros como `Flow`. Não há servidor nem sincronização entre aparelhos.
- **`PublicSafetyRepository` + `SpPublicSafetyApiService`:** isolam consultas externas e telemetria. As chamadas usam Ktor, corrotinas e timeouts; cancelamentos são propagados e falhas retornam fallback/aviso.
- **`ui/theme`:** cores, tipografia e tema Material 3.

Não há uma camada de domínio separada. A organização, portanto, implementa separação UI/dados e parte de MVVM, mas não deve ser descrita como Clean Architecture completa.

## Integrações e limites

| Fonte | O que o código consulta | Limite importante |
|---|---|---|
| Open-Meteo | Condições meteorológicas atuais para coordenadas associadas ao bairro selecionado. | O bairro é escolhido manualmente; não é a localização atual do usuário. A classificação de risco é uma regra do protótipo, não um alerta oficial. |
| INMET / CGE-SP | Páginas públicas; procura termos de aviso/alagamento no texto/HTML. | Não interpreta um feed estruturado geográfico; ocorrências de palavras não confirmam um ponto ativo. |
| Overpass / OpenStreetMap | Contagem de elementos OSM identificados como polícia/vigilância na região consultada. | Não é Smart Sampa nem dado oficial da SSP-SP; indicadores de distrito exibidos também têm valores de demonstração. |
| Metrô de São Paulo | Consulta uma página e procura a expressão “Velocidade Reduzida”. | Resultado limitado à busca textual da Linha 1; texto encontrado/ausente não valida o estado operacional completo. |
| Google Maps Compose | Mostra mapa do SDK se uma chave válida for configurada. | O projeto não usa Routes API para calcular os trajetos apresentados. Sem chave, há alternativas visuais no código; o APK de teste pode não mostrar o mapa Google. |

O catálogo de integrações exibido no perfil é informativo; a presença de nomes de serviços nesse catálogo não significa que estejam conectados. Não afirmar que o app usa Gemini/IA, Firebase/FCM ou que acessa câmeras Smart Sampa.

## Estrutura principal

```text
app/src/main/java/com/example/projetorevisao/
├── MainActivity.kt
├── data/
│   ├── local/       # Entidade, DAO e banco Room
│   ├── remote/      # SpPublicSafetyApiService.kt
│   └── repository/  # IncidentRepository e PublicSafetyRepository
└── ui/
    ├── components/  # Mapa, ícones e barras de navegação
    ├── screens/     # Telas Compose e formulário de relato
    ├── theme/       # Tema visual
    └── viewmodel/   # CitizenViewModel.kt e estado da interface
```

Arquivos para apresentar:

- `MainActivity.kt`: inicialização, criação do ViewModel, `NavHost`, barras compartilhadas e abertura do formulário.
- `data/remote/SpPublicSafetyApiService.kt`: requisições Ktor, parsing e fallbacks das fontes externas.
- `data/repository/IncidentRepository.kt` e `PublicSafetyRepository.kt`: ponto de acesso entre ViewModel e fontes de dados.
- `data/local/IncidentEntity.kt`, `IncidentDao.kt` e `CitizenDatabase.kt`: modelo e persistência Room.
- `ui/components/CitizenGoogleMapView.kt`, `CitizenIcons.kt` e `CitizenNavigationShell.kt`: componentes compartilhados.
- `ui/screens/`: onboarding, login demonstrativo, início, mobilidade, reels, perfil, SOS e formulário.
- `ui/viewmodel/CitizenViewModel.kt`: estado, filtros, criação de relato e consulta aos repositórios.

## Requisitos para executar

- Android Studio com suporte ao projeto e SDK Android instalado.
- Java 11 para compilação do app; o Gradle Wrapper do projeto gerencia a versão do Gradle.
- `minSdk` 24 e `targetSdk` 37.
- Para o mapa do Google, configure `MAPS_API_KEY` em `local.properties` ou como variável de ambiente. Não inclua a chave no Git.

Abra a pasta raiz do repositório no Android Studio, aguarde a sincronização do Gradle, selecione o módulo `app` e execute em um emulador ou aparelho. Para gerar o APK de teste no Windows:

```powershell
.\gradlew.bat assembleDebug
```

O arquivo é criado em `app/build/outputs/apk/debug/app-debug.apk`. A compilação bem-sucedida não substitui teste manual de instalação e execução. As imagens em `docs/screenshots` vieram da galeria/apresentação anterior, não desta build revisada; atualize-as depois de validar o app.

## Documentos do projeto

- [Checklist dos requisitos e pendências](docs/REQUISITOS_E_STATUS.md)
- [Roteiro de defesa individual](docs/defesa_individual.md)
- [Diário de uso de IA](docs/DIARIO_IA.md)
- [Relatório técnico (DOCX)](docs/Relatorio_Tecnico_Rede_Cidada.docx)
- [Relatório técnico (PDF)](docs/Relatorio_Tecnico_Rede_Cidada.pdf)

## Escopo não concluído

Autenticação real, backend e sincronização multiusuário, envio de denúncias a órgãos públicos, localização contínua, rotas calculadas, publicação de vídeos, notificações e SOS funcional não fazem parte do funcionamento atual. Antes da entrega, compare a implementação com a proposta aprovada pela disciplina e faça a demonstração em aparelho/emulador.
