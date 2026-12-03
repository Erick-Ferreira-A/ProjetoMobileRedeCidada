# Requisitos do trabalho final e situação do projeto

Comparação com a proposta do trabalho final ("Trabalho Final — o seu app, maduro", Prof. Marnes, 2026/2). Situação em 03/12/2026.

## 1. O que o app precisa ter

| Requisito (pontos) | Situação | Evidência |
|---|---|---|
| Arquitetura MVVM (0,75) | ✅ Atendido | Telas em `ui/screens` só exibem e chamam ações; estado em `CitizenViewModel`, `AuthViewModel` e `TransitViewModel`; dados em `data/repository`, `data/local` e `data/remote`. |
| Compose + Material 3, navegação e telas de vários tamanhos (0,5) | ✅ Atendido | `NavHost` em `MainActivity.kt` com barra inferior de 5 áreas; tema Material 3 claro/escuro; largura limitada em tablets. |
| Persistência em banco (Room ou Firestore) (0,75) | ✅ Atendido | Room (`CitizenDatabase`, `IncidentDao`, `IncidentEntity`) como cache offline dos relatos, sincronizado com o servidor, com migrações v1→v3 e lista observada por `Flow`. |
| API externa com Ktor e corrotinas (0,6) | ✅ Atendido | `BackendHttp` (servidor próprio, token e renovação) e `SpPublicSafetyApiService` (Open-Meteo), funções `suspend` em `Dispatchers.IO` com timeouts. Trilhos (ARTESP) e ônibus (SPTrans) via servidor. |
| Tratamento de erros, sem crashes (0,4) | ✅ Atendido | `ApiResult` (sucesso/falha com mensagem), cancelamento relançado, mensagens claras ("Clima indisponível", "Sem previsão no momento"), validação do formulário de relato, relato salvo no aparelho quando não há internet. |
| Coerência com o escopo de 19/08 | ⚠️ Explicar na defesa | Tema mantido (segurança comunitária e mobilidade em SP). O escopo cresceu: servidor, contas e publicação na loja. A proposta escrita de 19/08 não está no repositório. |

## 2. Entregáveis

| Entregável (pontos) | Situação | Evidência |
|---|---|---|
| Repositório GitHub com histórico | ✅ Atendido | Mais de 50 commits e mudanças entrando por pull request. O histórico do Git começa em 07/10; o período anterior está no diário. |
| README.md (0,5) | ✅ Atendido | Estado atual, capturas reais, arquitetura, requisitos, execução, testes e persistência. |
| Relatório técnico de 3 a 6 páginas (0,5) | ✅ Atendido | `docs/Relatorio_Tecnico_Rede_Cidada.docx` e `.pdf`, 5 páginas, com a justificativa do Room. |
| Diário de IA consolidado (0,5) | ⚠️ Falta a sua parte | `docs/DIARIO_IA.md` cobre 19/08 a 03/12. **Preencher a seção "5. Minha revisão" antes da defesa.** |
| APK ou AAB assinado + ícone (0,5) | ✅ Atendido | APK 1.0.1 assinado em `entrega/RedeCidada-1.0.1.apk`; AAB 1.0.1 com a mesma chave de upload, aceito pela Play Store; ícone 512 × 512 px em `loja/icone-512.png`. |
| Bônus: publicação real (+0,5) | ✅ Atendido | Google Play, teste fechado aprovado em 03/12/2026. |

## 3. Qualidade verificada

- **Testes automatizados:** 52 (16 no app, 36 no servidor com PostgreSQL embutido). Comando: `.\gradlew.bat :app:testDebugUnitTest :server:test`.
- **Aparelho real:** app instalado pela Play Store; mapa, relatos e clima conferidos em 03/12.
- **Revisão de política da Play:** auditoria de permissões, conteúdo de usuários, exclusão de conta, Data safety e textos (PR #11).

## 4. Defesa oral (5,0)

Roteiro, linhas para estudar e respostas para mudanças de requisito em [`docs/defesa_individual.md`](defesa_individual.md).

## 5. O que dizer sobre os limites

- Os relatos são de moradores e não são verificados pela polícia; o app avisa isso na tela.
- O SOS avisa os guardiões (WhatsApp ou SMS) e não liga para a polícia sozinho.
- O status de trilhos cobre as linhas concedidas (ARTESP); Metrô (1, 2, 3, 15) e CPTM ainda não aparecem.
- A publicação para todos depende dos 14 dias de teste fechado com 12 testadores exigidos pelo Google para contas novas.
- A versão instalada é a 1.0.1; a correção do clima sem resposta (PR #11) entra na próxima versão da loja.
