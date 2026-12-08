# Desenvolvimento e testes do Mihon DS Local

## Windows com Android Studio

1. Instale Git for Windows e Android Studio. No **SDK Manager**, instale **Android SDK Platform 36**, **Build-Tools 35.0.0** e **Android SDK Platform-Tools**. Configure o Gradle para usar um JDK 17 em **Settings → Build, Execution, Deployment → Build Tools → Gradle**. No terminal, use o mesmo JDK em `JAVA_HOME` e o SDK em `ANDROID_HOME`.
2. No Git Bash, clone o fork e prepare a dependência original antes de sincronizar. Caso o SDK esteja no local padrão, no Git Bash use `export ANDROID_HOME="$(cygpath -m "$LOCALAPPDATA")/Android/Sdk"`.

   ```bash
   git clone --branch experimental/leitura-local-validacao https://github.com/NingenMaedre/mihon-ds-more-local-one.git
   cd mihon-ds-more-local-one
   bash tools/prepare-flexible-adapter.sh
   ```

   Esse script baixa a revisão fixada de FlexibleAdapter e compila um AAR no repositório Maven local em `tools/flexible-adapter/build/maven`. O JitPack retorna erro para essa revisão. A sincronização do Android Studio encontra o AAR no diretório preparado. Em caso de erro de licenças do SDK, aceite-as pelo SDK Manager.

3. Abra o diretório raiz no Android Studio e selecione a variante `debug`. No PowerShell, execute:

   ```powershell
   .\gradlew.bat spotlessCheck "-PformatFrom=origin/main"
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
   & "$env:ANDROID_HOME\build-tools\35.0.0\apksigner.bat" verify --verbose app\build\outputs\apk\debug\app-universal-debug.apk
   ```

   A checagem com `formatFrom` cobre os arquivos modificados contra a base. `spotlessCheck` sem o parâmetro também verifica arquivos que já tinham desvios de formatação. No Linux e macOS, use `./gradlew`.

## Obter e instalar o APK

- O APK debug universal fica em `app/build/outputs/apk/debug/app-universal-debug.apk`. O APK `app-arm64-v8a-debug.apk` é a opção menor para aparelhos ARM64 compatíveis. O pacote é `app.mihon.ds.dev`, disponível para Android 8.0 (API 26) ou mais recente.
- Com um APK de teste disponível no Android, abra-o no gerenciador e autorize **Instalar apps desconhecidos** para esse aplicativo, se o sistema solicitar. Via USB com depuração habilitada, use `adb install -r app-universal-debug.apk`. O código do APK experimental é identificável por sua branch/commit e a chave é de desenvolvimento.
- Instalações de Mihon e do Mihon DS de produção usam pacotes distintos. Se houver outro `app.mihon.ds.dev`, uma atualização exige a mesma chave. Faça backup antes de remover uma instalação debug por divergência de assinatura. Remover o app apaga seus dados privados. Em restauração ou instalação com ID novo, selecione novamente as pastas para conceder acesso.
- O workflow **Mihon DS Local experimental** executa ao enviar commits à branch experimental. Em repositório privado, abra **Actions → Mihon DS Local experimental → execução do commit → Artifacts → mihon-ds-local-experimental-debug**, descompacte o ZIP e instale o APK. No fork público, o passo de upload fica desativado. O build local ou uma entrega privada ao proprietário fornece o APK nesse caso.
- Os comandos debug não ativam `include-telemetry` nem `enable-updater`. O workflow utiliza a chave debug do runner e não cria tags nem releases.

## Checklist em aparelho físico

Registre modelo, versão do Android, commit do APK, arquivo usado e resultado de cada item.

- [ ] Seletor abre e permite escolher uma pasta no armazenamento interno e outra no cartão SD. No Android 11 ou superior, use subpastas permitidas pelo seletor.
- [ ] As duas pastas ficam visíveis após fechar o app, forçar parada e reiniciar o aparelho.
- [ ] Subpastas ordenam e permitem voltar à pasta anterior. Pasta vazia mostra o estado vazio. Pasta com muitas entradas continua responsiva.
- [ ] Remover atalho o tira da lista. Abrir um item já lido pelo Histórico ainda funciona enquanto a permissão estiver válida. Revogar acesso, ejetar e reinserir o cartão mostra o aviso e permite tentar novamente.
- [ ] Abra PDF, CBZ, CBR e pasta de imagens separadamente. Confirme ordem das páginas, zoom, modos de leitura usuais e reabertura pela última página. Registre os formatos que foram de fato abertos.
- [ ] Teste um PDF com página grande, um longo, um truncado e um protegido por senha. A mensagem deve aparecer sem fechar o aplicativo. Faça o equivalente com CBZ/CBR inválido e uma pasta com imagem ilegível.
- [ ] Abra arquivos na **Fonte local** tradicional e confira um item anterior da biblioteca e um capítulo já baixado. Se a Fonte local estiver no SD, ejete-o, tente atualizar a lista de capítulos e confirme que o progresso anterior continua registrado.
- [ ] Pelo **Histórico**, abra os detalhes pelo ícone de capa, verifique progresso e adicione um item local à biblioteca. Teste também restaurar um backup de teste e conceder acesso às pastas novamente.
- [ ] Com duas telas configuradas, valide a página inteira embaixo e o zoom/guiado em cima em PDF e CBZ. Alterne páginas rapidamente, abra prévias, gire ou desligue uma tela e feche/reabra o leitor durante a renderização.
- [ ] Compare consumo e fluidez em uma sessão longa de leitura no SD e no armazenamento interno. Registre tempo aproximado, tamanho dos arquivos e travamentos ou aquecimento observados.
