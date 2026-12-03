# Rede Cidadã — contexto atual (para continuar em outro chat)

Atualizado em 03/12/2026. O código prevalece sobre este resumo.

> **Plano-mestre (03/12/2026):** `08_conhecimento/PLANO_EXECUCAO_2026-12-03.md` (Etapas 0–9) e o levantamento `08_conhecimento/LEVANTAMENTO_V2_2026-12-03.md` (push SOS/proximidade/trajetos, 24 h, score, Figma, páginas no Guia). Projeto Firebase criado pelo Erick em 03/12; falta registrar o app Android e baixar o `google-services.json` (Etapa 5).

## Onde está o trabalho
- Repositório: `Erick-Ferreira-A/ProjetoMobileRedeCidada`. Servidor e back-end são do **Fred** (Ktor + **Postgres em produção no Railway** desde 25/11/2026; validado em 01/12 via `/api/v1/integrations/health`, `HTTP 206 Partial Content` nos vídeos e 8 relatos migrados).
- **PRs #7, #8 (Postgres) e #9 (loja 1.0.1)** já estão mesclados na `main` (`603a000`). Servidor local: `.\gradlew.bat :server:runLocal` (Postgres embutido). Guia da troca: `server/MIGRACAO_POSTGRES.md`.
- **Fase 1 da Análise Heurística (01/12/2026):** concluída localmente na branch `agent/antigravity-fase1-heuristica-critica` (`versionCode 3` / `1.0.2`), aguardando aprovação para push/PR. Corrigidos: score 0 ("Em revisão") no Perfil, remoção de CPF/RG no Editar Perfil + confirmação de descarte/saída, Onboarding sem promessa falsa de IA ("92%") e SOS ilustrativo, Relatar com `RcAccentButton` (texto escuro em laranja) + card anônimo legível + botões Foto/Vídeo/Galeria sem quebra + dica LGPD + confirmação ao fechar rascunho, Detalhe do Alerta com badge corrigida no escuro + sem ícone de IA + sem SOS colado, Vídeos com SOS isolado (48 dp, som no trilho) + retry + loading/erro de rede + detalhe sobre a aba, MediaViewer com erro/retry, Login com `imePadding`/`onDone`/checkboxes 48 dp, SOS com confirmação ao remover guardião.
- **Etapa 1 (03/12/2026), branch local `agent/claude-etapa1-conformidade`** (sobre a Fase 1 rebaseada na `origin/main`): rotas inventadas removidas do servidor (`/telemetry/*`, `/mobility/*`, `/integrations/catalog` → 404); **relatos só das últimas 24 h** no servidor (`INCIDENT_WINDOW_HOURS`, padrão 24; detalhe vencido → 410) e no app (Room v4 com `isOwn`, limpeza do que passou de 24 h, textos "últimas 24 h"); **Excluir meu relato** (`DELETE /api/v1/incidents/{id}`, só o autor, com confirmação no Detalhe); Perfil sem itens "Em breve" e sem nota do score até a Etapa 4; Localização sem 190 e botão acima da barra; SOS e Início usam a última posição conhecida na hora; máscaras de data/telefone/CEP sem cursor pulando; páginas legais e `/` no Guia Visual (tokens, Bricolage + Atkinson servidas pelo servidor, modo escuro). Aguardando aprovação para push/PR/deploy.
- **Etapa 2 (03/12/2026), branch local `agent/claude-etapa2-relatar-detalhe`** (empilhada sobre o PR #12): Relatar em 3 passos + revisão (categorias em grade, mapa com pino fixo e rua/bairro automáticos sem número, detalhes opcionais, login antes de começar, "Relato publicado · Desfazer"); Detalhe com linha do tempo, comentários reais (anônimo opcional), "Não está mais acontecendo" e "Ver no mapa"; **Meus relatos** no Perfil; onboarding passo 1 só com funções. Servidor: `GET /api/v1/me/incidents`, `POST /api/v1/incidents/{id}/close`, `lastConfirmedAtEpochMs`. Status do relato: só `REPORTADO` ou `ENCERRADO`.
- **Etapa 3 (03/12/2026), branch local `agent/claude-etapa3-inicio-mapa`** (empilhada sobre a Etapa 2): mapa OSM sem recarregar (pinos, posição e câmera por `evaluateJavascript`), pinos agrupados, "Minha localização" e "Ver no mapa" movem a câmera, puxar-para-atualizar no painel, raio único 1·2·5·10 km salvo no perfil (`AlertRadiusStore`, `PUT /auth/profile`) e usado no Mapa e nos Vídeos, raio sem GPS a partir do centro de SP, frase crítica só para relato de até 2 h, busca "Nos relatos" separada de "Ir para endereço".
- **Etapa 4 (03/12/2026), PR #15, branch `agent/claude-etapa4-score`** (empilhada sobre o #14): score de confiabilidade calculado no servidor (Flyway `V2__score_confiabilidade.sql`, tabela `trust_events`, `TrustScoreService`, `GET /api/v1/me/trust`, `reporterTrustLevel` nos relatos). Conta nova começa em 500 ("Novo"); faixas Em revisão (<300) / Novo / Confiável (600+) / Referência (850+). Perfil mostra número, faixa, "Por que mudou" e "Como funciona". O score muda a ordem do Início e dos Vídeos e "Em revisão" não deixa o resumo vermelho. Room v5 (`reporterTrustLevel`). Privacidade (seção 3A) e Play Console atualizados.
- **Passagem (03/12/2026):** o Fred conduz o plano a partir da Etapa 4.5 (merge #12 → #15, deploy, `.aab`) e depois as Etapas 5–9. Guia: `08_conhecimento/PASSAGEM_FRED_2026-12-03.md`. APK de teste mais novo: `RedeCidada-teste-2026-12-03-v11.apk` (aponta para o Railway, que ainda roda o servidor antigo).
- **Play Store:** pendências em `CHECKLIST_PLAY_STORE.md` (dependem de Marnes, Fred e Erick). Versão atual na branch: `1.0.2` (`versionCode 3`), imagens em `loja/`.
- Pasta do projeto (desde 24/11/2026): `C:\Users\Erick Rondonia\Documents\REDE CIDADA\`. Repo em `01_app\ProjetoMobileRedeCidada` (abrir este caminho no Android Studio). Índice em `00_LEIA-ME.md`; decisões, changelog, aprendizados, pendências e rotina de sessão em `08_conhecimento\`.
- APKs de teste (não vão para o git): `C:\Users\Erick Rondonia\Documents\REDE CIDADA\03_apks\` — último: `RedeCidada-teste-2026-12-01-v10.apk` (Fase 1 da Análise Heurística, `versionCode 3` / `1.0.2`), apontando para o servidor do Railway.
- Gerar APK de teste: `.\gradlew.bat :app:assembleDebug -PBACKEND_URL=https://projetomobileredecidada-production.up.railway.app/api/v1` (com o workaround de loopback da skill `rede-cidada-validacao-mobile`).

## Documentos que mandam
- `docs/design/GUIA_VISUAL.md` (regras visuais), `docs/design/TELAS.md` (como cada tela funciona), `docs/design/guia-visual.html` (para ver/apresentar).
- `docs/ARQUITETURA_BACKEND.md`: recomendação para evoluir o servidor do Fred (Postgres, Cloudflare R2, FCM, backup; ~US$ 5/mês). **Não implementado** — o usuário decidiu seguir o caminho do Fred.
- Skills do projeto em `.claude/skills/rede-cidada-*`.

## Como o usuário quer trabalhar
- Foco em **tela** (estrutura, experiência, visual em Compose), não em integrações nem back-end.
- Opções ainda não integradas **aparecem na tela** com selo "Em breve" e comentário `INTEGRAR` no código.
- Valida no **celular real** (o emulador é lento); entregar APK a cada rodada.
- Comunicação curta em português.

## Telas no estilo novo (PR #7)
| Tela | Estado |
| --- | --- |
| Tema | Neutros quentes claro/escuro; fontes Bricolage (títulos) + Atkinson (texto); componentes em `ui/designsystem/` |
| Navegação | Início · Mobilidade · Relatar · Vídeos · Perfil; escudo SOS no topo |
| Onboarding | Brilho azul radial na logo (sem degradê vertical); passo 1 funções principais; passo 2 anônimo + score de confiabilidade; passo 3 SOS; rolável; "Pular" à direita; sem 190 |
| Início | Mapa em tela cheia, botão Filtros (categorias + raio), painel de baixo com resumo, clima com ícone e relatos |
| Mapa | Sem chave Google válida usa Leaflet + OpenStreetMap (pinos reais, centro na pessoa). Os dois mapas seguem o visual do app (claro e escuro, `ui/components/MapStyle.kt`) |
| SOS | Segurar 2 s; números 190/193/192/199 abrem o discador |
| Vídeos | Feed vertical estilo Reels (toque pausa, toque duplo = "Também vi", sem som no início). Baixa o vídeo para o cache antes de tocar (o servidor em produção ainda não tem Range) |
| Perfil | Foto/iniciais, atalho Guardiões, preferências, sair/excluir (sem "Em breve"; nota do score oculta até a Etapa 4); Editar perfil salva no aparelho, com máscaras |
| Login / Localização | Cores do tema; localização sem 190, botão acima da barra de navegação |

**Ainda no layout antigo:** Relatar (sheet), Mobilidade, Detalhe do alerta, Login (só cores ajustadas).

## Pendências e decisões
- **Google Maps:** a chave só autoriza a máquina do Fred. Ele precisa cadastrar `br.com.redecidada.app` + SHA-1 `EB:30:E4:A5:D1:04:E8:3C:5B:0D:2E:47:8F:79:AC:79:43:62:C7:C7`. Na máquina do Erick a chave está comentada em `local.properties`.
- **Cadastro no celular do Erick não funcionou:** o servidor está no ar e valida certo; falta o Erick mandar a mensagem de erro que aparece no formulário.
- **Score de confiabilidade:** decidido em 03/12: `trust_events` com os pesos do levantamento v2, conta nova começa em 500 (Etapa 4). Até lá a nota fica oculta.
- **CPF/CNPJ e RG:** decisão do usuário = manter **desativados** (a política de privacidade diz que não coleta documentos).
- **Assaltos "por região":** escrito como "relatos de assalto agora", sem rotular bairro como perigoso (guia §2.1).
- Vídeos usam `VideoView` (faixas pretas) → trocar por Media3 ExoPlayer.
- Play Store pela conta do professor; teste fechado com 15 pessoas (ver `CHECKLIST_PLAY_STORE.md`).

## Próximos passos sugeridos
1. Push e PR da branch `agent/claude-etapa1-conformidade` (inclui a Fase 1), deploy no Railway e `.aab` 1.0.2 — tudo só com OK do Erick. Depois seguir as Etapas 2–9 do plano-mestre.
2. **Fase 2:** Redesenhar Relatar (3 passos com pino arrastável), Mapa OSM sem reload + clustering + pull-to-refresh e Detalhe do alerta com linha do tempo e comentários reais no Postgres.
3. **Fase 3:** Vídeos/Reels v2 (algoritmo adaptativo em camadas sincronizado com raio do mapa + trajetos salvos + Media3 ExoPlayer + compressão Media3 Transformer).
4. **Fases 4 e 5:** Push Notifications (FCM + Postgres V2) + **Trajetos Salvos no Mapa com alerta de perigo** (Postgres V3 / PostGIS).
5. **Fase 6:** **Mobilidade Inteligente** (EMTU + SPTrans + Trilhos + monitor oficial/IA de paralisações/greves por regiões afetadas) + fechamento UX (SOS, Login, Perfil/`profiles`/`trust_events`).

## Testes e regras
- **03/12/2026 (Etapa 4):** `assembleDebug test lint` passou — `:server` 47 testes, `:app` 26, lint 0 erros. Emulador `Pixel_8` + servidor local: conta antiga migrada para 500 "Novo", "Como funciona" aberto, conta com 3 confirmações de outras pessoas mostra 530 e os 4 eventos. Capturas em `06_capturas/etapa4-2026-12-03/`.
- **03/12/2026 (Etapa 3):** `assembleDebug test lint` passou — `:server` 42 testes, `:app` 23, lint 0 erros (pare o `:server:runLocal` antes do `:server:test`). Emulador `Pixel_8` + servidor local: filtro sem recarregar o mapa, raio lido de outro aparelho, puxar-para-atualizar, "Minha localização", "Ver no mapa", busca de endereço e Vídeos com o mesmo raio. Capturas em `06_capturas/etapa3-2026-12-03/`.
- **03/12/2026 (Etapa 2):** `assembleDebug test lint` passou — `:server` 41 testes, `:app` 20, lint 0 erros. Emulador `Pixel_8` + `:server:runLocal`: comentário enviado e visto por outra conta, relato publicado com o mapa e desfeito, encerrar e "Ver no mapa" pelos Meus relatos. Capturas em `06_capturas/etapa2-2026-12-03/`.
- **03/12/2026 (Etapa 1):** `.\gradlew.bat assembleDebug test lint` passou — `:app` 18 testes, `:server` 38 testes, lint 0 erros. Emulador `Pixel_8` contra `:server:runLocal`: lista "últimas 24 h", Detalhe com "Excluir meu relato" só no relato próprio, exclusão com confirmação (DELETE 200), Perfil sem "Em breve", máscaras, páginas legais claro/escuro. Capturas em `06_capturas/etapa1-2026-12-03/`.
- **01/12/2026 (Fase 1, `agent/antigravity-fase1-heuristica-critica`):** `.\gradlew.bat test lint` passou — `:app` 17 testes, `:server` 36 testes (Postgres embutido), lint 0 erros / 56 warnings / 2 hints. Telas validadas no emulador `Pixel_8` (claro e escuro) via `android` CLI `1.1.16919734`.
- Nunca tocar em SOS/190 nem publicar relato real em teste; no emulador, conferir o foco do app antes de cada toque (skill de validação).
