# Musisol

Player de música offline para Android, Kotlin + Jetpack Compose + Media3, visual dark fantasy (grimório e gravura em pixel).
Detalhes de produto em [SPEC.md](SPEC.md). Responda ao usuário em português do Brasil.

## Build e entrega

- **A build roda só no GitHub Actions** (`irinel-studio/PlayerDeMusica`, privado). Não instale Gradle,
  Android Studio nem ferramentas no PC do usuário.
- Validar: commit → `git push` → `gh run list --commit <sha>` → `gh run watch <id> --exit-status`;
  em falha, `gh run view <id> --log-failed` e filtre por `e: `, `What went wrong`, `Cause`.
- O workflow roda `gradle :app:testDebugUnitTest :app:assembleDebug` e publica o APK assinado.
- Subir `versionName` em `app/build.gradle.kts` a cada entrega (atual: 0.15.0); `versionCode` vem do número da build.
- Código escrito sem compilar costuma falhar na primeira build (imports, assinaturas): é normal, corrigir pelo log.

## Regras que não podem ser quebradas

- **Chave de assinatura única** (alias `playerdemusica`), nos segredos `ANDROID_KEYSTORE_BASE64` e
  `ANDROID_KEYSTORE_PASSWORD`. Nunca gerar outra, nunca pôr chave ou senha no repositório.
- **Não mudar `applicationId` (`com.playerdemusica.app`)**: quebraria a atualização por cima.
- **`user.db` guarda dados do usuário**: ao mudar `UserDatabase.kt`, subir a versão e escrever Migration.
  `library.db` é só cache e pode ser recriado.
- **Kotlin fixo em 2.4.0** até o Hilt ler metadados do 2.5. `compileSdk` 37.1 (exigido pelo Compose).
- Nomes de app: o usuário quer nomes originais; pesquisar antes de propor e nunca decidir por ele.
- O usuário só quer coisas grátis (skills, plugins, serviços) e nada instalado no PC. Não pesquisar na web nem
  baixar nada sem ele pedir.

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
  `frost` sem desfoque para o conteúdo), `Effects.kt` (céu e sol planos, `ArtBackdrop`, espectro, `Motion`), `SunArc.kt` (sol do progresso no player),
  `Components.kt` (`pressable`, `enter`, `Segmented`, `PillButton`, `MorphIcon`...), uma tela por arquivo.
  Grimório: `Grimorio.kt` (capítulos), `GrimorioPaginas.kt`, `Folha.kt`/`Dobra.kt` (virada), `Pergaminho.kt` (texturas e pixel), `Capa.kt`. Player: `NowPlayingScreen.kt`, `Paisagem.kt`.
- `ui/SettingsScreen.kt`: busca + seis categorias (Reprodução, Som, Fone e carro, Biblioteca, Aparência, Dados e privacidade);
  opções novas em `AppPrefs` (seek, Anterior, velocidade, tom, ReplayGain, retomar no fone, reduzir movimento).
- `TrackRows.kt` tem `ListEmptyState` (estado vazio padrão); `LibraryScreen.kt` tem a ordenação (só na sessão da tela).

## Padrões de design

- Referência das telas: `docs/mockups/grimorio.html` (aprovada). Em caso de dúvida, o app segue a amostra.
- Biblioteca é um grimório de pergaminho (página que dobra, fitas, capitulares, selo de cera); player é uma
  paisagem em pixel emoldurada, que vai do amanhecer ao eclipse; controles são armas, lâmina e inventário.
- Fontes: Cinzel (títulos) e EB Garamond (texto), em `docs/mockups/fontes/`.
- O código atual ainda usa o visual antigo (`Glass.kt`, `Effects.kt`, biblioteca Haze):
  remover conforme cada tela for reescrita. Nada novo de vidro.
- Estado que muda por quadro é lido só em `graphicsLayer`/`drawBehind` (via `Motion.tick`).
- Animações e análise de áudio param com o app em segundo plano ou pausado.
- Alvos de toque de no mínimo 40 dp; textos em português do Brasil, com acento.
- Skills oficiais do Android em `.claude/skills` (Compose performance, edge-to-edge, profiler, testes, segurança).

## Estado e pendências

- Trabalho na `main`. 0.15.0: grimório e player prontos; busca, fila, equalizador e ajustes ainda no visual antigo.
  Ordem, uma parte por versão: grimório, player, demais abas, ajustes existentes, ajustes novos (selo NOVO
  na amostra). O usuário testa no aparelho.
- Notas do redesenho e pendências: `docs/PROGRESSO.md`; pesquisas em `docs/research/`.
- Ideias já sugeridas e ainda não criadas: skills `/build-check` e `/release-apk`, hook que bloqueia keystore,
  subagente `compose-reviewer`.
