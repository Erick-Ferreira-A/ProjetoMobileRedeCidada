# Defesa individual — Rede Cidadã SP

A defesa tem 4 passos (cerca de 10 min): **(1)** você mostra o app funcionando (3 min); **(2)** o professor escolhe uma linha do código; **(3)** você explica o que ela faz, por que está ali e o que quebra sem ela; **(4)** ele muda um requisito e você aponta onde mexeria.

## Antes de entrar

- App instalado pela Play Store (teste fechado), com internet e localização ligadas. Faça login antes.
- Tenha pelo menos 1 guardião cadastrado (pode ser o seu próprio número) para mostrar o SOS sem assustar ninguém.
- Android Studio aberto no projeto, com `MainActivity.kt`, `CitizenViewModel.kt`, `IncidentRepository.kt`, `IncidentDao.kt` e `BackendHttp.kt` em abas.
- Releia a seção "Minha revisão" do `docs/DIARIO_IA.md`: o professor pode perguntar sobre ela.

## Passo 1 — Demonstração (3 minutos)

**0:00 — Uma frase.** "O Rede Cidadã é um app Android em que moradores de São Paulo avisam uns aos outros sobre o que acontece na rua. Ele está publicado na Play Store em teste fechado, aprovado pelo Google."

**0:20 — Início.** Mapa com os relatos perto de mim, filtros por categoria e raio, clima atual. "Os relatos vêm do servidor e ficam guardados no Room do aparelho; sem internet, a lista continua aparecendo."

**1:00 — Relatar.** Publique um relato curto (título, endereço, descrição; foto opcional). Mostre que ele aparece na hora no mapa. Se deixar um campo vazio, o formulário avisa.

**1:40 — Mobilidade.** Status das linhas (ARTESP) e previsão de ônibus (SPTrans). "Isso vem do nosso servidor, que consulta as fontes oficiais."

**2:10 — SOS.** Segure o botão 2 s: abre o WhatsApp com a mensagem e a localização para o guardião. "O app não liga para a polícia sozinho; o 190 fica a um toque."

**2:40 — Perfil.** Conta, score, fontes de dados, termos e excluir conta. Feche com: "Por trás disso tem um servidor Ktor com PostgreSQL no Railway, login com JWT e 52 testes automatizados."

## Passo 2 e 3 — Linhas que valem estudar

Para qualquer linha, responda nesta ordem: **o que faz → por que está ali → o que quebra se eu tirar**.

| Onde | O que faz | Se tirar |
|---|---|---|
| `MainActivity.kt:113` `fun navigateTo(route)` | Pede ao `NavController` para abrir a rota da barra inferior, guardando e restaurando o estado de cada aba. | A barra inferior não troca de tela (ou perde a rolagem de cada aba). |
| `MainActivity.kt:176` `NavHost(...)` | Liga cada nome de rota ("home", "metro", "sos"…) à tela Compose correspondente. | Nenhuma tela é exibida; a navegação inteira deixa de existir. |
| `IncidentDao.kt:11` `@Query(... ORDER BY createdAtEpochMs DESC)` `observeAll(): Flow` | Lê todos os relatos do Room, do mais novo para o mais antigo, e avisa sempre que a tabela muda. | A tela não recebe os relatos salvos; sem o `ORDER BY`, a ordem fica aleatória. |
| `CitizenViewModel.kt:270` `repository.observeIncidents().collect { … }` | Escuta o `Flow` do banco e substitui a lista do estado a cada mudança. | Relatos novos, sincronizados ou apagados não aparecem na tela até reabrir o app. |
| `CitizenViewModel.kt:284` `val incidents` | Lista que a tela mostra: aplica filtro de categoria e busca e calcula a distância real até cada relato. | Filtro e busca param de funcionar; a distância some. |
| `IncidentRepository.kt:39` `dao.upsert(incident)` (em `submitNew`) | Grava o relato no aparelho **antes** de enviar ao servidor. | Sem internet, o relato se perde; com internet, demora para aparecer na tela. |
| `IncidentRepository.kt:60-61` `deleteById` + `upsert(created)` | Troca a cópia local pela versão do servidor (que tem outro id). | O relato aparece duplicado na lista. |
| `IncidentRepository.kt:92-94` `upsertAll` + `deleteServerCopiesExcept` | Na sincronização, atualiza as cópias e apaga do aparelho o que o servidor removeu (moderação, exclusão). | Relatos removidos pela moderação continuam aparecendo no aparelho. |
| `CitizenDatabase.kt` `MIGRATION_2_3` | Acrescenta colunas novas sem apagar os relatos de quem já tinha o app. | Quem atualiza o app quebra ao abrir (ou perde os dados, se usar migração destrutiva). |
| `BackendHttp.kt:122` `if (authenticated && status == 401)` | Token expirou: renova uma vez e repete a chamada. | O usuário é "deslogado" a cada 15 min, no meio do uso. |
| `BackendHttp.kt:151` `refreshMutex.withLock` | Garante que só uma renovação de token aconteça por vez. | Duas telas renovam juntas, uma invalida o token da outra e o usuário cai da conta. |
| `BackendHttp.kt:29` `sealed interface ApiResult` | Todo retorno de rede é `Success` ou `Failure(mensagem, status)`; quem chama é obrigado a tratar os dois. | Erros de rede viram exceções soltas e podem derrubar o app. |
| `SosScreen.kt:192` `withTimeoutOrNull(5_000) { … currentLocation() }` | Espera no máximo 5 s pelo GPS; se não vier, manda o SOS sem localização. | Com GPS lento o SOS fica travado — justo na emergência. |
| `SosScreen.kt:125` `https://wa.me/…?text=…` | Abre a conversa do WhatsApp com o guardião e a mensagem pronta. | O SOS não chega ao guardião (cai no SMS, se houver). |
| `ReportIncidentSheet.kt:363` `if (title.isBlank() \|\| …)` | Impede publicar relato sem título, endereço ou descrição e mostra o aviso. | Relatos vazios vão para o servidor e para o mapa de todo mundo. |
| `SpPublicSafetyApiService` `fetchLiveWeatherSafety` (`catch` + `conditionLabel = ""`) | Se o Open-Meteo falhar, devolve condição vazia e a tela mostra "Clima indisponível". | Uma falha de rede derruba a tela ou mostra clima errado. |

**Se não souber uma linha:** leia em voz alta, diga o tipo do que ela recebe e devolve, procure quem chama (Ctrl+clique / "Find usages") e explique o primeiro efeito visível. Dizer "não sei, mas eu verificaria aqui" vale mais do que inventar.

## Passo 4 — Mudanças de requisito prováveis

- **"E se a lista precisasse ser ordenada?"** Em `CitizenViewModel.kt`, no `val incidents` (linha 284), depois do `.map { … }`:
  - por distância: `.sortedBy { it.distanceMeters }`;
  - por confirmações: `.sortedByDescending { it.confirmations }`;
  - por título: `.sortedBy { it.title.lowercase() }`.
  Por data já vem ordenado do banco (`ORDER BY createdAtEpochMs DESC` no DAO); para inverter, mudaria a query para `ASC`. A tela não muda: ela só lê `incidents`.
- **"E se precisasse de um campo novo no relato (ex.: gravidade)?"** `IncidentEntity` (coluna nova) + `MIGRATION_3_4` e versão 4 no `CitizenDatabase`; `IncidentAlert` e a conversão no ViewModel; campo no `ReportIncidentSheet`; no servidor, migração Flyway `V2__…sql` e a rota de relatos.
- **"E se o SOS tivesse que mandar para todos os guardiões de uma vez?"** `SosScreen.kt`, função `sendSos()`: hoje com 1 guardião abre o WhatsApp direto e com vários pede para escolher; trocaria para `composeSms(phones, text)`, que já aceita a lista inteira.
- **"E se a busca tivesse que olhar também o bairro?"** No `val incidents`, acrescentar `alert.neighborhood.contains(searchQuery, ignoreCase = true)` no `matchesQuery`.
- **"E se o app tivesse que funcionar sem login para publicar?"** Hoje o servidor exige conta (`401`) e o relato fica salvo só no aparelho (`SAVED_LOCALLY_LOGIN_REQUIRED` no `submitNew`). Mudaria a rota de relatos no servidor e a mensagem no ViewModel.

## Perguntas prováveis

**Por que Room e não só SharedPreferences?** Relatos são registros estruturados que preciso consultar, ordenar e atualizar como linhas; o DAO deixa isso explícito e o `Flow` atualiza a tela sozinho. SharedPreferences guarda só a sessão e o perfil local.

**O Room não ficou redundante com o servidor?** Não: é o cache offline. O app abre mostrando o que já tinha, grava o relato antes de enviar e funciona sem internet; o servidor é a fonte da verdade, e a sincronização acerta as diferenças.

**Onde estão as corrotinas?** Todas as chamadas de rede são `suspend` e rodam em `Dispatchers.IO`; o ViewModel lança com `viewModelScope.launch`, que cancela tudo sozinho quando a tela some. `CancellationException` é sempre relançada, nunca engolida.

**O login é real?** Sim. Senha com hash BCrypt no servidor, token JWT de curta duração e token de renovação; `BackendHttp` renova sozinho quando recebe 401.

**O SOS chama a polícia?** Não, e isso é intencional: ele avisa os guardiões pelo WhatsApp (ou SMS) com a localização e registra o alerta no servidor. O botão do 190 abre o discador; nunca liga sozinho.

**Os dados são oficiais?** Os relatos são de moradores e não são verificados pela polícia (o app avisa isso). Trilhos vêm da ARTESP, ônibus da SPTrans e clima do Open-Meteo. O Google chegou a recusar o app por faltar o link dessas fontes; corrigi a descrição e ele foi aprovado em 03/12.

**O que foi mais difícil?** A ARTESP bloqueia servidores fora do Brasil: criei um intermediário em São Paulo. E a recusa do Google, que me fez auditar o app inteiro e remover dados que eram fixos no código.

**Como a IA foi usada?** Ela escreveu boa parte do código a partir dos meus pedidos; cada mudança entrou por pull request e eu revisei e testei antes de mesclar. Senhas, pagamentos e a decisão de publicar ficaram comigo. Está tudo no diário.

**O que ainda falta?** Completar 14 dias com 12 testadores para abrir a produção; incluir as linhas do Metrô e da CPTM no status; notificações push.
