# Diário de uso de IA — Rede Cidadã SP

**Período:** semestre 2026/2, de 19/08 (escolha do app) a 03/12/2026.
**Ferramentas:** os agentes previstos em `AGENTS.md` (Codex, Claude Code, Antigravity e Gemini no Android Studio). O Claude Code aparece como coautor em 27 commits, a partir de 18/11. Para as conversas de outubro, a ferramenta usada em cada uma não ficou registrada.
**Como ler:** as datas de outubro em diante vêm do histórico de commits do GitHub (`git log`), que é a prova de quando cada mudança entrou. Os resumos não são transcrições literais. Onde a data original da conversa se perdeu, está escrito "data não registrada", sem estimativa.

## 1. Agosto a outubro — protótipo

| Data | O que foi pedido à IA | Como a IA ajudou | O que foi revisado / resultado |
|---|---|---|---|
| 19/08 | — | Sem uso de IA registrado. Escolha do tema do app em sala. | Escopo: app de segurança comunitária e mobilidade em São Paulo. |
| Data não registrada | Explicar o repositório: `MainActivity`, API remota, componentes, telas e ViewModel. | Explicação da estrutura e do fluxo para a leitura do código Kotlin. | Primeiro contato com o código; serviu de base para a apresentação. |
| Data não registrada | Deixar o guia do colaborador/README coerente e preparar o teste no Android Studio. | Orientação para sincronizar o Gradle, localizar o módulo e configurar a execução. | Houve confusão com uma cópia em `myapplication/`; a raiz certa do app foi identificada. |
| 07/10 a 09/10 | Criar o projeto, o tema e as primeiras telas (Início, SOS, Login, Mobilidade, Perfil). | Geração das telas em Compose e do tema claro/escuro. | Contraste dos temas ajustado à mão em 09/10. |
| 12/10 | Alinhar com o Figma, integrar mapa e fontes públicas. | Google Maps Compose, Material Symbols e clientes HTTP para fontes públicas. | Parte das fontes era leitura de HTML e dados fixos; ficou registrado como limite. |
| 28/10 | Ajustar barra de status, rolagem e tamanho dos toques. | Correções de UI e PR #2 (MVVM, Material Symbols, APIs). | Mesclado no GitHub. |
| Data não registrada | Apresentação do grupo (sete pessoas) com as perguntas do professor. | Organização dos slides por pessoa e por tópico. | O professor esclareceu que a defesa é individual; o roteiro de defesa foi separado. |
| 29/10 | Alinhar código e documentação às exigências do trabalho final. | Navigation Compose (`NavHost`), Room, repositórios, Ktor com timeouts e corrotinas, validação do formulário, avisos de erro, README, relatório e APK de depuração. | `clean assembleDebug` passou. Nesta data ainda não havia servidor, login real nem testes automatizados. |

## 2. Novembro — app de verdade (servidor, login e loja)

| Data | O que foi pedido à IA | Como a IA ajudou | O que foi revisado / resultado |
|---|---|---|---|
| 18/11 | Backend real e primeira etapa da Play Store. | Servidor Ktor com login JWT, senhas BCrypt, relatos, guardiões e SOS; app ligado ao servidor; deploy no Railway (PR #3). | Testes do servidor criados. Revisado: nenhum segredo no Git (`local.properties`, tokens). |
| 18/11 | Status dos trens não funcionava. | Diagnóstico: a ARTESP recusa conexões dos EUA. Solução: intermediário em São Paulo (Vercel) em `relay-artesp/` (PR #4). | Status das linhas concedidas passou a vir da fonte oficial. |
| 18/11 | Requisitos de loja. | Páginas de privacidade (LGPD), termos e exclusão de conta no servidor; R8 na versão de loja (PR #5). | Regra adotada: nenhum dado de demonstração rotulado como "ao vivo" ou "oficial". |
| 20/11 a 24/11 | Nova identidade visual e telas. | Guia visual, design system, SOS de segurar 2 s, mapa em tela cheia, feed de vídeos estilo Reels, perfil com score. | Decisão registrada: CPF/RG desativados (a política diz que não coletamos documentos). |
| 25/11 | Trocar o banco do servidor de SQLite para PostgreSQL. | Migrações Flyway, HikariCP e cópia única dos dados do SQLite antigo (PR #8); vídeos grandes com cache e download em partes (Range). | 36 testes do servidor passando com Postgres embutido. |
| 25/11 | Preparar a versão de loja. | Versão 1.0.1, ícone 512 px, imagem de destaque, capturas e política atualizada (PR #9). | AAB assinado com a chave de upload, fora do Git. |
| 28/11 a 30/11 | Preencher o Play Console. | Ficha da loja, classificação etária, público-alvo 18+, Data safety, conta de revisor, teste fechado com 12 testadores. | Senhas digitadas por mim, não pela IA. Envio para revisão em 30/11. |

## 3. Dezembro — revisão do Google e entrega

| Data | O que foi pedido à IA | Como a IA ajudou | O que foi revisado / resultado |
|---|---|---|---|
| 01/12 | Entender a recusa do Google ("declarações enganosas"). | Leitura do motivo: faltavam links para as fontes de informação governamental. Descrição da loja reescrita com aviso de app independente e links da ARTESP, Metrô e CPTM; reenvio. | Links testados um a um antes de publicar. |
| 01/12 | Auditoria completa das políticas da Play. | Revisão de permissões, conteúdo de usuários, exclusão de conta, Data safety e textos. Encontrado clima inventado quando a consulta falhava e um painel "SSP-SP" com números fixos (PR #11). | Corrigido: sem resposta, o app mostra "Clima indisponível"; o código com números fixos foi removido. Testes do app e do servidor passaram. |
| 03/12 | Publicação. | Teste fechado aprovado e ativo; link de convite preparado para os testadores. | Mapa confirmado funcionando no app instalado pela Play. |
| 03/12 | Comparar o app com a proposta do trabalho final e atualizar README, relatório e este diário. | Comparação requisito a requisito; documentos reescritos para o estado atual. | Documentos antigos ainda falavam em "sem backend" e "sem testes"; corrigido. |

## 4. Como a IA foi usada (e o que não foi delegado)

- A IA escreveu boa parte do código e da documentação a partir dos meus pedidos. Cada mudança entrou por branch e pull request no GitHub, e as mesclagens foram decididas por mim.
- Não foram delegados à IA: digitar senhas, aceitar termos, pagar serviços e decidir publicar ou enviar para revisão.
- Regras seguidas: não versionar segredos; não rotular dado de demonstração como "ao vivo" ou "oficial"; testar antes de mesclar (`:app:testDebugUnitTest` e `:server:test`).

## 5. Minha revisão (completar antes da defesa)

Preencha com as suas palavras: estas respostas podem ser cobradas na defesa.

1. Uma parte do código que eu entendi bem e sei explicar linha a linha:
2. Uma sugestão da IA que eu recusei ou corrigi, e por quê:
3. O que eu mudaria se precisasse ordenar a lista de relatos (ou outra mudança de requisito):
4. O que eu aprendi sobre Room, Ktor e MVVM neste projeto:
