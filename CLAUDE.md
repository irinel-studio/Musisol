# Musiaura (nome provisório; o usuário escolhe o final)

Player de música offline para Android, Kotlin + Jetpack Compose + Media3, tema solar com liquid glass.
Detalhes de produto em [SPEC.md](SPEC.md). Responda ao usuário em português do Brasil.

## Build e entrega

- **A build roda só no GitHub Actions** (`irinel-studio/PlayerDeMusica`, privado). Não instale Gradle,
  Android Studio nem ferramentas no PC do usuário.
- Validar: commit → `git push` → `gh run list --commit <sha>` → `gh run watch <id> --exit-status`;
  em falha, `gh run view <id> --log-failed` e filtre por `e: `, `What went wrong`, `Cause`.
- O workflow roda `gradle :app:testDebugUnitTest :app:assembleDebug` e publica o APK assinado.
- Subir `versionName` em `app/build.gradle.kts` a cada entrega; `versionCode` vem do número da build.

## Regras que não podem ser quebradas

- **Chave de assinatura única** (alias `playerdemusica`), nos segredos `ANDROID_KEYSTORE_BASE64` e
  `ANDROID_KEYSTORE_PASSWORD`. Nunca gerar outra, nunca pôr chave ou senha no repositório.
- **Não mudar `applicationId` (`com.playerdemusica.app`)**: quebraria a atualização por cima.
- **`user.db` guarda dados do usuário**: ao mudar `UserDatabase.kt`, subir a versão e escrever Migration.
  `library.db` é só cache e pode ser recriado.
- **Kotlin fixo em 2.4.0** até o Hilt ler metadados do 2.5. `compileSdk` 37.1 (exigido pelo Compose).
- Nomes de app: o usuário quer nomes originais; pesquisar antes de propor e nunca decidir por ele.

## Windows / PowerShell

- Ao editar arquivos por script, ler e gravar com `New-Object Text.UTF8Encoding $false`;
  `Get-Content` sem `-Encoding` corrompe acentos.

## Mapa do código (`app/src/main/java/com/playerdemusica/app/`)

- `data/`: `MediaStoreScanner`, `Library.kt` (agrupamentos, busca, filtros: função pura e testada),
  `MusicRepository`, `UserDatabase` (favoritas, playlists, contagens, correções, letras), `AppSettings`.
- `data/meta/`: busca online (Deezer → iTunes → MusicBrainz), `NameCleaner`, `ArtworkStore`, `TagFiles` (TagLib).
- `data/lyrics/`: parser LRC e `LyricsRepository` (salva, embutida, pasta .lrc, LRCLIB).
- `playback/`: `PlaybackService` (MediaLibraryService: sessão, favoritar, timer, fade, equalizador,
  retomada, widget, Android Auto), `AudioLevels` (análise do som para os efeitos).
- `ui/`: `Theme.kt` (paleta solar, `Radii`, `Motion3`), `Glass.kt` (`glass` com desfoque para o que flutua,
  `frost` sem desfoque para o conteúdo), `Effects.kt` (sol AGSL, capa desfocada, ondas, `Motion`),
  `Components.kt` (`pressable`, `enter`, `Segmented`, `PillButton`...), uma tela por arquivo.

## Padrões de design

- Raios concêntricos (externo = interno + espaçamento); toque com `pressable`, não ripple.
- Estado que muda por quadro é lido só em `graphicsLayer`/`drawBehind` (via `Motion.tick`).
- Shaders: `RuntimeShader` em `remember`, uniforms de tamanho no `drawWithCache`.
- Animações e análise de áudio param com o app em segundo plano ou pausado.
- Skills oficiais do Android em `.claude/skills` (Compose performance, edge-to-edge, profiler, testes, segurança).
