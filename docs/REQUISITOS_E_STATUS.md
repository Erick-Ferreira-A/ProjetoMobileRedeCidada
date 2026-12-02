# Requisitos do trabalho final e situação do projeto

Este checklist separa o que está implementado e verificado do que ainda depende de material, decisão ou teste da equipe. A base é o enunciado do trabalho final e o estado atual do repositório.

| Requisito | Situação | Evidência ou pendência |
|---|---|---|
| Arquitetura MVVM e separação entre interface e dados | Implementado no protótipo | `MainActivity.kt`, telas Compose, `CitizenViewModel`, repositórios e fontes Room/Ktor. Não há camada de domínio independente. |
| Jetpack Compose, Material 3, navegação e adaptação a telas | Implementado no protótipo | `NavHost`, barra inferior e limite de largura do conteúdo em telas maiores. A adaptação visual ainda deve ser conferida em aparelhos reais. |
| Persistência local com Room ou Firestore | Implementado com Room | Relatos e confirmações são gravados localmente; não há sincronização entre usuários. |
| API externa com Ktor e corrotinas | Implementado de forma limitada | Ktor consulta Open-Meteo e páginas públicas; há timeout, cancelamento e fallbacks. A consulta de transporte pesquisa uma expressão no HTML, não fornece um status operacional completo. |
| Erros de rede e entrada inválida | Tratamento implementado | Timeout/fallback e aviso na interface; formulário exige título, endereço e descrição. Não foram executados testes automatizados nesta etapa. |
| Coerência com a proposta aprovada em 19/08 | Pendente de conferência | A proposta aprovada não está disponível entre os arquivos analisados. A equipe precisa comparar o escopo antes de declarar conformidade. |
| Continuidade no repositório GitHub do grupo | Pendente de publicação | As mudanças estão na cópia local, na branch `agent-complete-final-requirements`; não foi feito commit nem push. O grupo deve revisar e publicar pelo fluxo combinado. |
| README com execução e capturas | Parcialmente atendido | O README tem requisitos, execução, limites e imagens da galeria/apresentação. As capturas não foram feitas a partir desta build revisada; substituir por capturas atuais após o teste manual. |
| Relatório técnico de 3 a 6 páginas | Atendido nesta versão | O relatório tem quatro páginas e cobre decisões, Room, desafios e limitações. DOCX e PDF foram renderizados e conferidos visualmente. |
| Diário consolidado de uso de IA | Parcialmente atendido | Há um resumo honesto do histórico recuperável. Datas antigas, transcrições completas e modelo oficial da disciplina não estão disponíveis; conferir e transferir para o formato exigido. |
| APK/AAB assinado e ícone de alta resolução | APK de teste atendido | O APK debug foi compilado e sua assinatura verificada; o ícone `xxxhdpi` mede 192 × 192 px. Uma publicação/release com chave oficial do grupo não foi preparada. |
| Defesa individual de aproximadamente 10 minutos | Material preparado | `docs/defesa_individual.md` traz roteiro, demonstração e trechos para estudar. O estudante ainda precisa praticar a apresentação e a leitura do código. |
| Teste real em aparelho/emulador | Pendente | A compilação não confirma instalação e comportamento no dispositivo. O teste manual e o registro de capturas atuais ainda precisam ser feitos. |

## Limites que devem ser mantidos na apresentação

- Login, envio de relatos a autoridades, notificações, geolocalização do aparelho e SOS conectado não estão implementados.
- Relatos carregados para demonstração, vídeos, pontuação, contatos, trajetos e a maioria dos indicadores são exemplos, não fatos verificados.
- A faixa meteorológica é calculada pelo protótipo a partir de consultas parciais e não substitui avisos oficiais.
- O mapa não exibe contagem oficial Smart Sampa; o app não calcula nem valida rotas seguras.
- O APK entregue é de depuração. Não publicar nem tratar como versão release.
