# Defesa individual Rede Cidadã SP

## Roteiro de 10 minutos

**0:00–1:00 — Apresentação.** “O Rede Cidadã SP é um protótipo Android que organiza numa interface demonstrações de relatos comunitários, contexto urbano e recursos de apoio. Ele não envia denúncias a órgãos públicos nem substitui os canais oficiais.”

**1:00–2:00 — Problema e público.** Explique a dificuldade de encontrar informações de contexto durante deslocamentos e o público de pessoas que circulam pela cidade. Apresente como proposta, não como resultado comprovado.

**2:00–3:00 — Solução proposta.** Mostre mapa/lista, filtros, cadastro local de relato, mobilidade, perfil e tela SOS. Deixe claro que há telas/dados de exemplo.

**3:00–6:00 — Demonstração do app.** 3:00 abrir início e filtros; explique que os relatos previamente carregados são fictícios; 4:00 salvar um relato, explicando que Room grava somente no aparelho; 5:00 mostrar clima consultado quando disponível e deixar claro que a faixa é calculada pelo protótipo; na tela de mobilidade, os trajetos e a maioria dos números são exemplos, e a busca do Metrô apenas procura uma expressão no HTML; 5:40 abrir SOS e dizer que é apenas visual.

**6:00–7:30 — Tecnologias e arquitetura.** Kotlin/Compose/Material 3 na UI; MainActivity configura NavHost; telas em `ui/screens`; estado e ações em `CitizenViewModel`; `IncidentRepository` e `PublicSafetyRepository` organizam o acesso às fontes Room e Ktor. O fluxo é tela → ViewModel → repositório → DAO/serviço → estado observado pela tela.

**7:30–9:00 — Código.** Abra um trecho escolhido pelo professor. Diga o que recebe, o que altera/retorna e quem usa. Se remover a linha, explique o efeito direto no fluxo e na UI, sem adivinhar.

### Trechos para estudar antes da defesa

- `MainActivity.kt`, função local `navigateTo`: recebe uma rota, pede ao NavController que navegue e configura estado único/restaurado para as áreas da navegação. Se a chamada `navController.navigate(route)` for removida, o destino nunca será aberto. `NavHost` liga cada nome de rota à tela correspondente.
- `MainActivity.kt`, variável `contentMaxWidth`: limita o conteúdo central em telas largas (720 ou 840 dp); em celulares, ele continua usando a largura disponível. Se o limite for removido, telas longas podem ficar excessivamente esticadas em tablets.
- `IncidentDao.observeAll()` e `IncidentRepository`: o DAO observa a tabela como `Flow`; o repositório expõe essa consulta ao ViewModel. Sem a observação, a lista não receberia automaticamente as alterações que vêm do banco.
- `CitizenViewModel.addIncident()` e `persistIncident()`: primeiro cria/insere o relato na lista de estado, depois pede ao repositório para gravá-lo em Room. Se retirar a persistência, o relato some ao encerrar/reiniciar o app.
- `SpPublicSafetyApiService.getText()`: executa uma requisição Ktor com timeout e converte erro HTTP/falha de rede em ausência de resposta; o chamador então mantém os valores demonstrativos. Cancelamento de coroutine é repropagado. Se ignorar a falha, a tela não consegue distinguir dado consultado de fallback.
- `ReportIncidentSheet.kt`, `formError`: impede salvar quando título, endereço ou descrição estão vazios e mostra um aviso. Removê-lo permite submeter campos inválidos.

**Mudança de requisito: “e se a lista precisasse ser ordenada pelo título?”** Eu alteraria o `val incidents` calculado em `CitizenViewModel.kt`, que já filtra os relatos. Depois do `filter`, acrescentaria `sortedBy { it.title.lowercase() }`. A tela inicial continua observando a mesma propriedade e passaria a receber a lista ordenada. Se a ordenação pedida fosse por data, primeiro seria necessário guardar uma data/hora real em `IncidentAlert` e `IncidentEntity`; o campo `timeAgo` é texto e não serve como chave cronológica confiável.

**9:00–10:00 — Limites e próximos passos.** Backend e sincronização multiusuário, login real, rotas reais, SOS conectado, validação oficial de fontes, testes e assinatura release do grupo são próximos passos. Não afirmar que estão prontos.

## Perguntas prováveis

**O que é o app?** Um protótipo Android de segurança comunitária e mobilidade urbana.

**Qual problema busca resolver?** A proposta busca reunir informações de contexto e relatos para apoiar a percepção de segurança nos deslocamentos; o protótipo não comprova impacto real.

**Como tenta resolver?** Organiza essas informações em telas de mapa, relatos, mobilidade, clima e apoio. Parte dos dados é fixa e o envio do relato é apenas local.

**Quem é o público?** Pessoas que circulam por São Paulo e gostariam de consultar esse tipo de informação. É o público pretendido, não uma base de usuários medida.

**Quais tecnologias?** Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModel, Room, KSP, Ktor e Google Maps Compose.

**Por que Room?** O relato tem campos estruturados; uma entidade e DAO permitem gravar/consultar esses registros e observar mudanças com `Flow`. É mais adequado a esses registros do que guardar tudo em preferências chave/valor. A implementação é local, portanto não sincroniza entre pessoas.

**O que Room salva?** Relatos e confirmações no banco SQLite local do dispositivo. Não envia ao servidor nem sincroniza.

**A API está toda em tempo real?** Não. Existem consultas externas limitadas; alguns valores e telas são demonstrativos. A tela deve ser explicada com esse limite.

**O app usa sua localização?** Não. O bairro é escolhido manualmente; a permissão de localização não é solicitada. Distâncias e pontos do mapa são referências ilustrativas.

**A Linha 1 aparece como normal ou com velocidade reduzida?** O protótipo só verifica se a expressão “Velocidade Reduzida” aparece numa página HTML. Encontrar ou não encontrar o texto não confirma a operação da linha; os dados das demais linhas são exemplos.

**A pontuação, a verificação do perfil ou a triagem de relatos usam IA?** Não. Esses elementos são demonstrativos; o protótipo não verifica identidade nem analisa relatos com inteligência artificial.

**O botão SOS chama a polícia?** Não. No protótipo ele só muda o estado visual; emergências reais devem usar os canais oficiais.

**O login autentica?** Não. É uma navegação demonstrativa sem validação real de credenciais.

**Como explicaria uma linha escolhida?** Identifique a variável/função, explique a entrada, a operação e o efeito. Depois trace quem chama o trecho. Se a linha fosse removida, descreva o primeiro efeito observável e reconheça o que não souber.

**Onde faria uma alteração?** Para campo/validação do relato: `ReportIncidentSheet.kt`; para estado e regras: `CitizenViewModel.kt`; para gravar no banco: `data/local` e a integração no ViewModel; para consulta externa: `SpPublicSafetyApiService.kt`; para rota/navegação: `MainActivity.kt`.

## Antes de apresentar

- Instale e abra o APK no aparelho/emulador.
- Desative a expectativa de dados oficiais; explique os exemplos e limites antes da demonstração.
- Não apresente trajetos, horários, contatos, contagens, relatos ou vídeos demonstrativos como informações atuais ou confirmadas.
- Separe um trecho de `MainActivity.kt`, um do ViewModel, um do DAO Room e um do serviço Ktor para estudar.
- Confirme com o grupo qual escopo foi aprovado em 19 de agosto; este arquivo não inventa essa aprovação.
