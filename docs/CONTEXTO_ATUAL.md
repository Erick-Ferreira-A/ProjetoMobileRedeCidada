# Rede Cidadã — contexto atual (para continuar em outro chat)

Atualizado em 01/12/2026. O código prevalece sobre este resumo.

## Onde está o trabalho
- Repositório: `Erick-Ferreira-A/ProjetoMobileRedeCidada`. Servidor e back-end são do **Fred** (Ktor + **Postgres em produção no Railway** desde 25/11/2026; validado em 01/12 via `/api/v1/integrations/health`, `HTTP 206 Partial Content` nos vídeos e 8 relatos migrados).
- **PRs #7, #8 (Postgres) e #9 (loja 1.0.1)** já estão mesclados na `main` (`603a000`). Servidor local: `.\gradlew.bat :server:runLocal` (Postgres embutido). Guia da troca: `server/MIGRACAO_POSTGRES.md`.
- **Fase 1 da Análise Heurística (01/12/2026):** concluída localmente na branch `agent/antigravity-fase1-heuristica-critica` (`versionCode 3` / `1.0.2`), aguardando aprovação para push/PR. Corrigidos: score 0 ("Em revisão") no Perfil, remoção de CPF/RG no Editar Perfil + confirmação de descarte/saída, Onboarding sem promessa falsa de IA ("92%") e SOS ilustrativo, Relatar com `RcAccentButton` (texto escuro em laranja) + card anônimo legível + botões Foto/Vídeo/Galeria sem quebra + dica LGPD + confirmação ao fechar rascunho, Detalhe do Alerta com badge corrigida no escuro + sem ícone de IA + sem SOS colado, Vídeos com SOS isolado (48 dp, som no trilho) + retry + loading/erro de rede + detalhe sobre a aba, MediaViewer com erro/retry, Login com `imePadding`/`onDone`/checkboxes 48 dp, SOS com confirmação ao remover guardião.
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
| Perfil | Foto/iniciais, score de confiabilidade (0–1000), atalhos, preferências, sair/excluir; Editar perfil salva no aparelho |
| Login / Localização | Cores do tema; localização com 190 no topo |

**Ainda no layout antigo:** Relatar (sheet), Mobilidade, Detalhe do alerta, Login (só cores ajustadas).

## Pendências e decisões
- **Google Maps:** a chave só autoriza a máquina do Fred. Ele precisa cadastrar `br.com.redecidada.app` + SHA-1 `EB:30:E4:A5:D1:04:E8:3C:5B:0D:2E:47:8F:79:AC:79:43:62:C7:C7`. Na máquina do Erick a chave está comentada em `local.properties`.
- **Cadastro no celular do Erick não funcionou:** o servidor está no ar e valida certo; falta o Erick mandar a mensagem de erro que aparece no formulário.
- **Score de confiabilidade:** fixo em 940 no servidor; a "análise automática (IA)" citada no onboarding **não existe** (marcado `INTEGRAR`) — implementar ou tirar antes da Play Store.
- **CPF/CNPJ e RG:** decisão do usuário = manter **desativados** (a política de privacidade diz que não coleta documentos).
- **Assaltos "por região":** escrito como "relatos de assalto agora", sem rotular bairro como perigoso (guia §2.1).
- Vídeos usam `VideoView` (faixas pretas) → trocar por Media3 ExoPlayer.
- Play Store pela conta do professor; teste fechado com 15 pessoas (ver `CHECKLIST_PLAY_STORE.md`).

## Próximos passos sugeridos
1. Push e PR da branch `agent/antigravity-fase1-heuristica-critica` (após validação do APK v10 pelo Erick).
2. **Fase 2:** Redesenhar Relatar (3 passos com pino arrastável), Mapa OSM sem reload + clustering + pull-to-refresh e Detalhe do alerta com linha do tempo e comentários reais no Postgres.
3. **Fase 3:** Vídeos/Reels v2 (algoritmo adaptativo em camadas sincronizado com raio do mapa + trajetos salvos + Media3 ExoPlayer + compressão Media3 Transformer).
4. **Fases 4 e 5:** Push Notifications (FCM + Postgres V2) + **Trajetos Salvos no Mapa com alerta de perigo** (Postgres V3 / PostGIS).
5. **Fase 6:** **Mobilidade Inteligente** (EMTU + SPTrans + Trilhos + monitor oficial/IA de paralisações/greves por regiões afetadas) + fechamento UX (SOS, Login, Perfil/`profiles`/`trust_events`).

## Testes e regras
- **01/12/2026 (Fase 1, `agent/antigravity-fase1-heuristica-critica`):** `.\gradlew.bat test lint` passou — `:app` 17 testes, `:server` 36 testes (Postgres embutido), lint 0 erros / 56 warnings / 2 hints. Telas validadas no emulador `Pixel_8` (claro e escuro) via `android` CLI `1.1.16919734`.
- Nunca tocar em SOS/190 nem publicar relato real em teste; no emulador, conferir o foco do app antes de cada toque (skill de validação).
