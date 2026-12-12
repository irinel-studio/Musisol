# Musisol

Player de música offline para Android (Kotlin + Jetpack Compose + Media3), com visual dark fantasy:
a biblioteca é um grimório de pergaminho e o player é uma gravura em pixel.

Responda ao usuário em português do Brasil, em linguagem simples. As mensagens dele costumam ser ditadas
por voz: interprete com boa vontade.

## Onde o projeto está

Versão **1.3.0** na `main` (2026-12-12): build verde e testes passando, **ainda não testada no celular pelo
usuário**. Publicada só como artefato do Actions, não em Releases (o último release é a `v1.2.0`, visual antigo).
O usuário testa e reporta os problemas; corrigir um por um, uma entrega por vez.

### Troca de visual: grimório → pixel art (aprovada pelo usuário)

Na 1.3.0: a biblioteca (cinco abas, cada uma com um cenário vivo: castelo, galeria com o gato, salão dos bichos
músicos, biblioteca da coruja, tesouro com o dragão que **dorme sempre**), o arco do sol e da lua no player e a
opção Animações (Completas, Poucas, Nenhuma). Amostra aprovada: `docs/mockups/app.html` (`python montar_app.py`;
fontes `cancoes.modelo.html` e `cenas.js`).

Ainda no visual de pergaminho, com amostra feita em `docs/mockups/falta.html` (`python montar_falta.py`)
**esperando aprovação**: ajustes, busca, fila, listas, menu da música, caixas de diálogo, letras, temporizador,
equalizador, abertura e widget. A tela de álbum/artista/lista/pasta aberta está simples no app (falta a capa
grande da amostra) e o **índice de letras ficou de fora da 1.3.0**.

Os arquivos do grimório continuam no código (`Grimorio.kt` ainda tem `Ordem` e `LocalMotionReduced`); apagar só
depois de tudo trocado.

Está na amostra antiga e **ainda não foi feito** (não há opção falsa nos ajustes): crossfade, várias filas,
estrelas, tocar ao ligar o carro, dois cliques no botão do fone, segurar volume para trocar de música, despertar.

Conferir no aparelho: fluidez dos cenários em telefone fraco; efeitos de som (`SoundController`), que variam por
aparelho; virada de página e paisagem do player; equalizador e marcação de trecho sem rolar a página; gestos na
gravura; texto cortado em telas pequenas ou com fonte grande.

`SPEC.md`, `README.md` e `docs/PROGRESSO.md` ainda descrevem partes do visual antigo: em caso de conflito,
vale este arquivo e o código.

## O que o app tem, qualquer que seja o visual

- Abertura (capa que se abre; dá para desligar) e biblioteca em cinco seções: **Canções, Álbuns, Artistas,
  Listas, Pastas** (com a troca para Gêneros). Abrir um álbum, artista, lista ou pasta mostra as músicas dele.
- Canções: ordem por título, por artista ou mais novas; tocar ao acaso; índice de letras; segurar uma música
  abre o menu (tocar a seguir, fila, favoritar, lista, buscar e editar informações).
- Mini player sempre à mão; toca, pausa, avança e abre o player.
- Player: cena que acompanha a música, título, favorito, progresso com marcação de trecho (segurar), anterior,
  tocar/pausar, próxima, acaso, repetir, letras, temporizador, fila e equalizador. Gestos: arrastar para baixo
  fecha, para os lados troca de música, dois toques favoritam.
- Busca, fila, criar e gerenciar listas (com importação M3U e cópia em JSON).
- Ajustes em sete capítulos: Reprodução; Som; Fone e carro; Sono e descanso; Biblioteca; Aparência e gestos;
  Dados e privacidade.
- Fora do app: notificação, widget e Android Auto.

Numa troca de visual, `data/` e `playback/` ficam como estão (o widget é a exceção, tem desenho próprio). Em
`ui/`, são lógica e devem ser preservados: `LibraryViewModel`, `NowPlaying`, `PlaybackController` e a montagem
dos capítulos e da ordenação que hoje mora em `Grimorio.kt` (separar antes de apagar o arquivo).

## Build e entrega

- **A build roda só no GitHub Actions** (`irinel-studio/Musisol`, privado; a pasta local continua `PlayerDeMusica`). Não instale Gradle,
  Android Studio nem ferramentas no PC do usuário. Não há Gradle wrapper no repositório.
- Ciclo: commit → `git push` → `gh run list --commit <sha>` → `gh run watch <id> --exit-status`;
  em falha, `gh run view <id> --log-failed` e filtre por `e: `, `What went wrong`, `Cause`.
- O workflow roda `gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease` e publica dois APKs
  assinados: `Musisol` (release, enxugado pelo R8, o que o usuário usa) e `Musisol-debug` (reserva para
  comparar). Entregue ao usuário o link da execução. Biblioteca com reflexão ou código nativo precisa de regra
  em `app/proguard-rules.pro`.
- Subir `versionName` em `app/build.gradle.kts` a cada entrega; `versionCode` vem do número da build.
- Código escrito sem compilar pode falhar na primeira build (imports, assinaturas): corrigir pelo log.
- Só diga que algo funciona no aparelho se o usuário testou; build verde prova apenas que compila e passa nos testes.

## Regras que não podem ser quebradas

- **Chave de assinatura única** (alias `playerdemusica`), nos segredos `ANDROID_KEYSTORE_BASE64` e
  `ANDROID_KEYSTORE_PASSWORD`. Nunca gerar outra, nunca pôr chave ou senha no repositório.
- **Não mudar `applicationId` (`com.playerdemusica.app`)**: quebraria a atualização por cima.
- **`user.db` guarda dados do usuário**: ao mudar `UserDatabase.kt`, subir a versão e escrever Migration.
  `library.db` é só cache e pode ser recriado.
- **Kotlin fixo em 2.4.0** até o Hilt ler metadados do 2.5. `compileSdk` 37.1 (exigido pelo Compose), `minSdk` 31.
- Nomes de app: o usuário quer nomes originais; pesquisar antes de propor e nunca decidir por ele.
- O usuário só quer coisas grátis (skills, plugins, serviços) e nada instalado no PC. Não pesquisar na web nem
  baixar nada sem ele pedir.
- Mudança de visual: mostrar uma amostra e esperar a aprovação antes de programar. Sem vidro (Liquid Glass foi
  abandonado e removido).

## Mapa do código (`app/src/main/java/com/playerdemusica/app/`)

- `data/`: `MediaStoreScanner`, `Library.kt` (agrupamentos, busca, filtros: função pura e testada),
  `MusicRepository`, `UserDatabase` (favoritas, listas, contagens, correções, letras), `AppSettings`
  (`AppPrefs`, `EqCurves`), `Backup.kt` (cópia das listas em JSON), `M3u.kt`.
- `data/meta/`: busca online (Deezer → iTunes → MusicBrainz), `NameCleaner`, `ArtworkStore`, `TagFiles` (TagLib).
- `data/lyrics/`: parser LRC e `LyricsRepository` (salva, embutida, pasta .lrc, LRCLIB).
- `playback/`: `PlaybackService` (MediaLibraryService: sessão, favoritar, temporizador, fade, trecho repetido,
  áudios longos, fila que continua, retomada, widget, Android Auto), `SoundController` (efeitos de som),
  `AudioLevels` (análise do som para os efeitos visuais, equilíbrio e mono).
- `ui/`:
  - Pixel art: `BibliotecaPixel.kt` (abas e listas), `CenaViva.kt` (desenha o cenário fora da linha da interface),
    `ui/pixel/` (`Tela.kt` é o pincel; um arquivo por cenário; `Pecas.kt` tem capas, retratos, baús e ícones). O
    desenho é Kotlin puro e `CenasTest` roda todos os cenários no CI: cenário novo entra no teste.
  - Pixel: `Fogueira.kt` (mini player) e `Armas.kt` (espadas e escudo); amostras aprovadas em
    `docs/mockups/fogueira.html` (modelo C) e `botoes.html` (modelo B). `Estandartes.kt` (capítulos do livro) segue `fitas.html`, modelo B.
  - Base: `PlayerApp.kt` (navegação), `Theme.kt` (pergaminho e noite), `FolhaSolta.kt` (moldura das telas fora
    da biblioteca), `Pergaminho.kt` (cores, fontes, texturas e pixel), `Components.kt`, `Effects.kt` (`Motion`).
  - Grimório: `Grimorio.kt` (capítulos), `GrimorioPaginas.kt`, `Folha.kt` e `Dobra.kt` (virada), `Capa.kt`,
    `MiniPlayer.kt`. Ícones e menus: `Ornamentos.kt`, `Folheto.kt`.
  - Player: `NowPlayingScreen.kt`, `Paisagem.kt`, `Detalhes.kt` (título, barra de espada, golpes e faíscas,
    conforme `docs/mockups/detalhes.html`), `LyricsPanel.kt`.
  - Telas: `SearchScreen`, `QueueScreen`, `PlaylistsScreen`, `SettingsScreen`, `TrackRows.kt` (linhas, menu da
    música, `ListEmptyState`), `MetadataDialogs.kt`.

Como fazer um ajuste simples novo: campo em `AppPrefs` → chave em `AppSettings.Ajuste` → leitura em `values` →
`Opcao` em `SettingsScreen` com `viewModel.set(chave, valor)` → aplicar onde o efeito acontece (em geral no
`PlaybackService`).

## Padrões de design

- Referência das telas: `docs/mockups/grimorio.html` (aprovada). Ela é gerada de `grimorio.modelo.html` por
  `python montar.py`; edite o modelo, não o gerado.
- Biblioteca: pergaminho, página que dobra, fitas, capitulares, selo de cera, capas em ogiva.
- Player: paisagem em pixel emoldurada, do amanhecer ao eclipse; na troca de faixa o dia volta. Controles são
  espadas, escudo, lâmina e inventário.
- Identidade em qualquer mudança visual (pedido do usuário): manter a paleta atual, não trazer família de fonte
  nova sem necessidade, padronizar bordas e o detalhe dourado, pouco efeito de luz, preservar a pixel art.
  Destaque se faz com moldura, cor e movimento curto, não com halo ou brilho pulsando.
- Ícone do app: eclipse sobre o castelo (opção C de `docs/mockups/logos.html`), gerado por `python montar_icone.py`.
- Ícones das telas principais em pixel e menus/caixas em pergaminho (`ui/Ornamentos.kt`, `ui/Folheto.kt`), conforme
  `docs/mockups/refino.html` (gerada por `python montar_refino.py`).
- Fontes: Cinzel (títulos) e EB Garamond (texto). Cores em `object Grimorio`.
- `PlayerTheme(dark = false)` é o pergaminho; `dark = true` é a noite do player. Não há tema claro/escuro para escolher.
- Imagens em pixel com `FilterQuality.None`.
- Estado que muda por quadro é lido só em `graphicsLayer`/`drawBehind`/`Canvas`.
- Animações e análise de áudio param com o app em segundo plano ou pausado; respeitar `LocalMotionReduced`.
- Alvos de toque de no mínimo 40 dp; textos em português do Brasil, com acento.

## Windows

- Ao editar arquivos por script, gravar em UTF-8 sem BOM; no PowerShell, `Get-Content` sem `-Encoding`
  corrompe acentos.

## Referências

- [SPEC.md](SPEC.md): detalhes de produto. `docs/research/`: pesquisas de ajustes.
- Skills oficiais do Android em `.claude/skills` (desempenho em Compose, edge-to-edge, profiler, testes, segurança).
- Ideias sugeridas e não criadas: skills `/build-check` e `/release-apk`, hook que bloqueia keystore,
  subagente `compose-reviewer`.
