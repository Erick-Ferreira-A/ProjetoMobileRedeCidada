# Diário de uso de IA — Rede Cidadã SP

**Período:** semestre letivo de 2026/2, conforme o trabalho final. As datas exatas das conversas anteriores não aparecem no histórico disponível; por isso, os registros anteriores estão marcados como “data não registrada”. As solicitações e respostas abaixo são resumos, não transcrições literais. O histórico não foi completado por estimativa.

## Histórico de uso recuperável

| Data | Objetivo solicitado | Apoio de IA utilizado | Revisão ou resultado que aparece no histórico |
|---|---|---|---|
| Data não registrada | Entender o repositório do Rede Cidadã e explicar `MainActivity`, API remota, componentes, telas e ViewModel. | Explicação da estrutura e preparação para leitura do código Kotlin e apresentação do fluxo. | O usuário informou que não conhecia o projeto e precisava apresentá-lo. O histórico completo das respostas não está preservado aqui.
| Data não registrada | Deixar o guia do colaborador/README mais coerente e preparar o teste no Android Studio. | Revisão da organização documental e orientação para sincronizar o Gradle, localizar o módulo e configurar a execução. | O usuário abriu o projeto e relatou dificuldades com o módulo. Depois encontrou `src` em uma pasta `myapplication`; houve erro do Manifest nessa cópia e dúvidas sobre encontrar `MainActivity`. O histórico mostra que a configuração da pasta de teste e a raiz original do app foram confundidas.
| Data não registrada | Entender o que precisava ser atualizado no Android Studio e como executar o app. | Orientação sobre sincronização, execução do módulo Android e diferença entre iniciar emulador e executar o app. | O usuário informou que a sincronização aparentemente funcionou e perguntou como interpretar os botões Run/Device Manager. Não há confirmação histórica de teste concluído no celular.
| Data não registrada | Preparar APK e incluir uma logo; também resumir o app e conversar sobre seu potencial, área de dados e rentabilidade. | Apoio na preparação de pacote de teste e explicações de produto, sempre distinguindo proposta de resultado comprovado. | O usuário pediu uma frase de resumo e perguntou sobre potencial, relação com dados e rentabilidade. Não há validação de mercado ou estimativa financeira observada.
| Data não registrada | Criar uma apresentação para sete pessoas, usando o guia e as imagens do site, com foco no tema claro e sem repetição. | Organização da apresentação por pessoa e distribuição das capturas conforme os tópicos. Depois, inclusão das perguntas do professor sobre app, funcionalidades/público, problema, solução e tecnologias. | Foi produzida uma apresentação de grupo com telas claras. O professor depois esclareceu que a defesa avaliada é individual, então o roteiro de defesa foi separado da apresentação em grupo.
| 29/10/2026 | Alinhar o código, a documentação e a defesa às exigências do trabalho final. | Implementação de Navigation Compose, Room, repositórios, Ktor, validação de formulário, avisos de erro, revisão de conteúdo demonstrativo (incluindo neutralização dos relatos fictícios antigos no código e em registros Room existentes; rótulo da Linha 1 corrigido para aguardar a consulta), README, checklist de requisitos, relatório técnico, roteiro de defesa e APK de depuração. | A compilação limpa `clean assembleDebug` passou; a compilação final `assembleDebug` também terminou com sucesso após a revisão dos relatos de demonstração e do estado inicial da Linha 1. `apksigner verify` confirmou a assinatura debug do APK copiado para entrega. O relatório foi conferido visualmente em quatro páginas. Não foram executados testes automatizados nem instalação em aparelho nesta sessão.

## Registro técnico da sessão de 29/10/2026

- **Objetivo:** adequar o projeto existente aos requisitos técnicos e preparar os entregáveis possíveis sem inventar escopo aprovado ou histórico do semestre.
- **Mudanças de código:** navegação com `NavHost`; camada `data/repository`; Room para persistência local; Ktor com timeouts e corrotinas; tratamento de cancelamento; validação do relato; avisos de falha; conteúdo centralizado para telas largas; remoção de permissões de localização sem uso; rótulos explícitos para relatos, vídeos, rotas, perfil e indicadores demonstrativos; correção da consulta limitada da Linha 1 e dos textos de localização, anonimato, verificação e IA.
- **Escolha de dados:** Room mantém registros estruturados no dispositivo e permite observar consultas com `Flow`. Não cria servidor ou sincronização entre usuários.
- **Verificação:** compilação limpa `clean assembleDebug` concluída e uma nova `assembleDebug` passou após a última alteração da interface; a assinatura do APK mais recente foi verificada. O relatório final foi exportado para PDF, atualizado para quatro páginas e conferido visualmente página a página. DOCX e PDF correspondem à mesma versão. O APK continua sem teste de instalação nesta sessão.
- **Limites atuais:** backend e sincronização, login real, cálculo de rotas, upload de mídia, chamadas e notificações SOS continuam ausentes; as consultas externas são parciais e algumas telas usam dados demonstrativos.

## Revisão humana e pontos a completar

1. Conferir os resumos acima com as conversas originais e acrescentar datas e respostas efetivamente usadas, quando forem recuperadas.
2. O arquivo/modelo oficial do Diário de IA não foi fornecido entre os materiais localizados. Transferir os registros para o modelo da disciplina se ele for diferente deste formato.
3. A equipe deve registrar a própria revisão do código e o alinhamento com a proposta aprovada em 19/08. A proposta aprovada não está disponível neste histórico.
4. Não atribuir à IA a validação do professor ou a decisão final de arquitetura.
