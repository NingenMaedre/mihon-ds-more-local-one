<div align="center">

<img src="./.github/assets/logo.svg" alt="Mihon DS logo" title="Mihon DS logo" width="256"/>

# Mihon DS Local — Personal Build

### Dual-Screen Fork of Mihon
A specialized fork of [Mihon](https://mihon.app) optimized for devices with secondary physical displays (like the AYN Thor, AYANEO Flip DS, and external monitors). This fork is capable of running side-by-side with the official app.

[![License: Apache-2.0](https://img.shields.io/github/license/mihonapp/mihon?labelColor=27303D&color=0877d2)](/LICENSE)

</div>

## Versão experimental pessoal

Este fork é uma modificação pessoal e não oficial do [Mihon DS](https://github.com/mis0suppe/mihon-ds), derivado do [Mihon](https://github.com/mihonapp/mihon). Créditos a Javier Tomás e aos mantenedores e contribuidores dos dois projetos. Esta versão é independente dos projetos de origem e destinada a testes pessoais.

Em **Navegar → Local → Adicionar pasta**, selecione uma subpasta do armazenamento interno ou cartão SD pelo seletor nativo do Android. Você pode abrir os arquivos no local e voltar a eles pelo histórico. O código reconhece PDF, CBZ, CBR, ZIP, RAR, 7z, CB7, TAR, CBT e EPUB com imagens, além de pastas de imagens. Consulte o [estado de validação](AUDITORIA.md) para distinguir reconhecimento de extensão de abertura em dispositivo.

O APK experimental usa a variante de desenvolvimento existente. [Instruções para instalar e testar no Android e compilar no Windows](TESTING.md) · [Alterações pessoais](CHANGELOG.md#alterações-do-fork-pessoal) · [Avisos de atribuição](NOTICE)

## Features

<div align="left">

*   **Dual Screen Support:** Optimized reading experience that spans across two physical displays.
*   **Side-by-Side Installation:** Mihon DS uses `app.mihon.ds`. This experimental debug build uses `app.mihon.ds.dev`.
*   **Webtoon Spanning:** Automatically synchronizes scrolling across both screens for a continuous webtoon reading experience.
*   **Guided Reading:** Detects panels in paged manga and comics for panel-by-panel navigation with dual-screen context.
*   **Reader Controls Mapper:** Map hardware buttons and controller inputs to reader actions, with global defaults and per-reading-mode overrides.
*   **Secondary Display Scroll Sensitivity:** Adjustable bottom-screen touchpad scroll speed, from 50% to 500% (100% stays one-to-one with finger movement).
*   **Tracker Progress Sync:** Optionally pulls tracker progress into local read status when refreshing entries or manually updating the library.
*   **Customizable Setup:** New onboarding steps to select the target Display ID and rotation overrides.
*   **Privacy Focused:** Telemetry and Crashlytics are disabled by default.

*Plus all the standard features of Mihon:*
*   Local reading of content.
*   A configurable reader with multiple viewers, reading directions and other settings.
*   Tracker support: MyAnimeList, AniList, Kitsu, MangaUpdates, Shikimori, and Bangumi.
*   Categories to organize your library.
*   Light and dark themes.

</div>

## Supported Devices

### Dual-Screen Handhelds
Companion page on the secondary display:
*   **AYN Thor**
*   **AYANEO Flip DS**
*   **External Monitors** (via USB-C/HDMI)

### Foldable Devices
Side-by-side view across the hinge:
*   **Microsoft Surface Duo / Duo 2**
*   **Samsung Galaxy Z Fold series**
*   Other devices with Jetpack WindowManager FoldingFeature support

## Installation & Data Sharing

Mihon DS is designed to coexist with the official Mihon app without conflict.

### Read files from your device

Open **Browse → Local → Add folder** and select a folder on your SD card or in internal storage using the Android picker. Open the saved shortcut, browse its subfolders, and tap a recognized file such as a CBZ, CBR, PDF, or image-based EPUB. In a folder with image files, choose **Read images in this folder**. The reader saves your progress in History and reads files in place.

Choose **Browse → Local → Local source** for your existing Mihon-style library in the managed `local` folder.

### Storage & Data Sharing
When you first launch Mihon DS, you will be asked to select a storage folder.
*   **Shared Content:** If you select the **same folder** as your main Mihon app, both apps will share the same **Downloads** and **Backups**. This allows you to read your existing library downloads in either app.
*   **Isolated Databases:** Even if you share the storage folder, the **Library Database** (your list of manga, read progress, and categories) remains separate for each app. You can use the Backup/Restore feature to sync your library between them.

## Contributing

Pull requests are welcome. For major changes, please open an issue first to discuss what you would like to change.

## Disclaimer

This is a fork of the [Mihon Open Source Project](https://github.com/mihonapp/mihon). The developer(s) of this fork do not have any affiliation with the content providers available, and this application hosts zero content.

## License

[LICENSE](LICENSE) preserva a Apache License 2.0 do código de aplicação. Os pesos do modelo de leitura guiada têm licença AGPL-3.0 conforme a correção do autor. Consulte [NOTICE](NOTICE) e a [auditoria de licenças](AUDITORIA.md#licença-e-atribuição) antes de redistribuir um APK contendo esses pesos.

<pre>
Copyright © 2015 Javier Tomás
Copyright © 2024 Mihon Open Source Project
Copyright © 2024 Mihon DS Contributors

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
</pre>

</div>
