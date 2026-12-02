# Guia do colaborador Rede Cidadã SP

## Preparar o ambiente

1. Instale Android Studio com Android SDK Platform 37 e abra a pasta raiz do repositório.
2. Aguarde a sincronização do Gradle. O projeto usa `:app` como módulo Android.
3. Para usar Google Maps, configure uma chave em `local.properties` como `MAPS_API_KEY=SUA_CHAVE`. Esse arquivo não deve ser enviado ao Git.
4. Selecione a configuração `app` e um emulador/aparelho com Android 7.0 (API 24) ou superior.

## Trabalhar em uma alteração

Crie uma branch a partir da branch atual antes de editar. Faça alterações pequenas e descreva o que mudou. Nunca inclua `local.properties`, senhas, tokens ou keystores em commits. Revise `git status` antes de enviar uma contribuição.

O app Android principal está em `app/src/main/java/com/example/projetorevisao/`. O banco local fica em `data/local`, consultas externas em `data/remote`, telas em `ui/screens`, componentes em `ui/components` e estado compartilhado em `ui/viewmodel/CitizenViewModel.kt`.

## Compilar e instalar

No Windows, execute `gradlew.bat assembleDebug`. O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. Ele usa assinatura de depuração e serve para teste. Não distribua como release. A versão release requer a chave oficial de assinatura do projeto.

Ao demonstrar o app, informe que os relatos persistem somente no aparelho e que login, SOS, rotas, feed e diversos indicadores ainda são demonstrativos. Leia o `README.md` antes de alterar o texto apresentado ao público.

## Contribuir

1. Crie uma branch com nome relacionado ao ajuste.
2. Edite somente os arquivos necessários.
3. Gere o APK se a alteração afetar o app e revise a interface em um emulador.
4. Faça commit na sua branch com uma mensagem clara.
5. Envie uma branch e abra um pull request para revisão do responsável pelo repositório.

\n
