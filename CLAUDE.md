# Musisol

Player de música offline para Android (Kotlin + Jetpack Compose + Media3), com visual dark fantasy em pixel
art: a biblioteca são cinco cenários vivos e o player é uma gravura em pixel. (O visual antigo, um grimório de
pergaminho, foi trocado.)

Responda ao usuário em português do Brasil, em linguagem simples. As mensagens dele costumam ser ditadas
por voz: interprete com boa vontade. Em trabalho demorado, mande recados curtos sobre o andamento.

## Onde o projeto está (2026-12-18)

- **`main`: versão 1.6.3** (mundo vivo, parte 1: evento Vaso caído remasterizado). É a única branch. Build verde e
  testes passando (<https://github.com/irinel-studio/Musisol/actions/runs/50376037765>), **não testada no celular**.
  A última testada e aprovada pelo usuário foi a 1.4.0.
- **Releases** em GitHub: `v1.6.1` (a "latest", que o site oferece), `v1.6.0` e `v1.5.3` como reserva. Nenhuma testada.
- **Release só com aprovação** (dito em 2026-12-18): a cada mudança, só commit, push e build no Actions, entregando o
  link da execução. Não publicar release nem perguntar "publico?" até o usuário testar, aprovar e pedir. Quando ele
  pedir: baixar o artefato `Musisol`, renomear para `Musisol-<versão>.apk` e `gh release create v<versão>` com notas
  em português.

**Mundo vivo** (pedido e aprovado em 2026-12-17; desenho em `docs/superpowers/specs/2026-12-17-mundo-vivo-design.md`,
amostra `docs/mockups/mundo.html`): eventos sorteados que ligam os cenários, em quatro entregas. Feita a **1.6.0**
(build verde, não testada no celular): `ui/pixel/Mundo.kt` (relógio e diretor, lista embaralhada, 30 a 60 s entre
eventos, só anda com música tocando) e `Vaso.kt` (evento Vaso caído, refeito na **1.6.1** a partir da amostra aprovada: o gato pula e bate no vaso de rosas,
que gira e quebra com cacos, poça e poeira; o gato se assusta e foge; o sapo sai do salão, varre com vassoura e volta;
dura 58 s). Depois, na **1.6.2** e **1.6.3** (só Actions, sem release): o gato fica em pé nas patas de trás com o braço do
tamanho certo, vira antes de fugir, o sapo traz o vaso novo na cabeça e deixa o tambor no banquinho, e o gato parte de onde o
roteiro estava e volta para onde o roteiro vai estar (sem salto). Não testadas no celular. Faltam: 2) toque no gato e gato bravo, 3) coruja mensageira, ronco do dragão,
ensaio, livro fugitivo, velas, estrela cadente, 4) segredos. O dragão dorme sempre.

**Novidades aprovadas** (amostra `docs/mockups/novidades.html`), uma entrega por vez:
1. Listas inteligentes: feita na 1.5.0.
2. Várias filas (até 5): falta.
3. Equalizador por saída (alto-falante, fone com fio, Bluetooth): falta.
4. Crossfade ("Cruzada", sem cruzar músicas do mesmo álbum): falta.

**Próximo passo:** o usuário testa a 1.6.3 (instalar por cima). Depois, as partes 2 a 4 do mundo vivo ou o item 2 das
novidades, o que ele escolher. Animação nova ou mudada: amostra em `docs/mockups/mundo.modelo.js` antes do Kotlin, com
corpos de medida certa (nada esticando), ninguém surgindo do nada e passagens entre poses.

**Internet** (dito pelo usuário em 2026-12-13): a busca de capas, informações e letras fica; função nova não
pode depender de internet.

Estava numa amostra antiga e não foi pedido (não há opção falsa nos ajustes): estrelas, tocar ao ligar o carro,
dois cliques no botão do fone, segurar volume para trocar de música, despertar.

**Site** (no ar desde 2026-12-17): <https://irinel-studio.github.io/Musisol/>, GitHub Pages. Fonte em `site/`
(edite `pagina.modelo.html`, rode `python -I site/montar_site.py --previa`; `index.html` é gerado e vai junto). O botão de baixar
lê a última release pela API do GitHub. Publica pelo `.github/workflows/site.yml`; a build do app ignora `site/**`.
Commit só de site com `[skip ci]` não publica: rode `gh workflow run site.yml`.

## O que o app tem

- Abertura no portão do castelo (dá para desligar) e biblioteca em cinco abas, cada uma com um cenário:
  **Canções** (castelo), **Álbuns** (galeria com o gato), **Artistas** (salão dos bichos músicos), **Listas**
  (biblioteca da coruja), **Pastas** (tesouro com o dragão, que **dorme sempre**; troca para Gêneros).
- Canções: ordem por título, artista ou mais novas; tocar ao acaso; índice de letras (mais de 15 músicas, só
  por título ou artista); segurar abre o menu (tocar a seguir, fila, favoritar, lista, buscar e editar dados).
- Álbum, artista, lista ou pasta aberta: capa grande, "Tocar tudo", "Ao acaso" e as músicas.
- Mini player (fogueira) sempre à mão.
- Player: cena com o arco do sol e da lua, título, favorito, progresso com marcação de trecho (segurar),
  anterior, tocar/pausar, próxima, acaso, repetir, letras, temporizador, fila e equalizador. Gestos: arrastar
  para baixo fecha, para os lados troca de música, dois toques favoritam.
- Listas inteligentes por regra (tempo sem ouvir, vezes, chegada, gênero, favoritas, ordem, tamanho), com
  duas prontas: Esquecidas e Nunca ouvidas. Regra pura em `data/SmartLists.kt`.
- Busca, fila, criar e gerenciar listas (importação M3U e cópia em JSON).
- Ajustes em sete capítulos: Reprodução; Som; Fone e carro; Sono e descanso; Biblioteca; Aparência e gestos;
  Dados e privacidade. Animações: Completas, Poucas ou Nenhuma.
- Fora do app: notificação, widget e Android Auto.

## Build e entrega

- **A build roda só no GitHub Actions** (`irinel-studio/Musisol`, público; a pasta local continua
  `PlayerDeMusica`). Não instale Gradle, Android Studio nem ferramentas no PC do usuário. Não há Gradle wrapper.
- Ciclo: commit → `git push` → `gh run list --commit <sha>` → `gh run watch <id> --exit-status`;
  em falha, `gh run view <id> --log-failed` e filtre por `e: `, `What went wrong`, `Cause`.
- Commit só de documentação leva `[skip ci]`, num push separado do código (senão a build inteira é pulada).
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
- **O visual está fechado** (dito pelo usuário em 2026-12-13): o design da 1.4.0 é a assinatura do app. Não
  mudar o estilo nem propor redesenho. Tela ou função nova segue este mesmo estilo, com amostra aprovada antes
  de programar; consertar um defeito visual não pode alterar o estilo. Sem vidro (Liquid Glass foi abandonado).
- Não chamar agentes (subagentes) sem o usuário pedir.

## Mapa do código (`app/src/main/java/com/playerdemusica/app/`)

- `data/`: `MediaStoreScanner`, `Library.kt` (agrupamentos, busca, filtros: função pura e testada),
  `MusicRepository`, `UserDatabase` (favoritas, listas, contagens, correções, letras), `AppSettings`
  (`AppPrefs`, `EqCurves`), `Backup.kt` (cópia das listas em JSON), `M3u.kt`.
- `data/meta/`: busca online (Deezer → iTunes → MusicBrainz), `NameCleaner`, `ArtworkStore`, `TagFiles` (TagLib).
- `data/lyrics/`: parser LRC e `LyricsRepository` (salva, embutida, pasta .lrc, LRCLIB).
- `playback/`: `PlaybackService` (MediaLibraryService: sessão, favoritar, temporizador, fade, trecho repetido,
  áudios longos, fila que continua, retomada, widget, Android Auto), `PlayerWidget` (desenho em
  `res/layout/widget_player.xml` e `res/drawable/widget_*.xml`), `SoundController` (efeitos de som),
  `AudioLevels` (análise do som para os efeitos visuais, equilíbrio e mono).
- `ui/`:
  - Biblioteca: `BibliotecaPixel.kt` (abas, listas, índice de letras, `Ordem`), `CenaViva.kt` (desenha o cenário fora da
    linha da interface), `Molduras.kt` (moldura de ouro, capa, marca do que toca, ícones).
  - `ui/pixel/`: `Tela.kt` é o pincel; um arquivo por cenário e `Portao.kt` (abertura); `Pecas.kt` tem capas,
    retratos, baús e ícones. O desenho é Kotlin puro e `CenasTest` roda tudo no CI: cena nova entra no teste.
  - Base: `PlayerApp.kt` (navegação), `Theme.kt` (noite das telas e do player), `FolhaSolta.kt` (moldura das
    telas fora da biblioteca), `Pergaminho.kt` (cores em `object Grimorio`, fontes, pixel), `Components.kt`,
    `Effects.kt` (`Motion`, `LocalMotionReduced`), `Ornamentos.kt` e `Folheto.kt` (ícones, menus e caixas), `Capa.kt` (abertura).
  - Player: `NowPlayingScreen.kt` (inclui o temporizador), `Paisagem.kt`, `Detalhes.kt`, `LyricsPanel.kt`,
    `MiniPlayer.kt` com `Fogueira.kt`, `Armas.kt` (espadas e escudo).
  - Telas: `SearchScreen`, `QueueScreen`, `PlaylistsScreen`, `SettingsScreen`, `TrackRows.kt` (linhas, álbum
    aberto, menu da música), `MetadataDialogs.kt`.
- Lógica em `ui/` que troca de visual não pode perder: `LibraryViewModel`, `NowPlaying`, `PlaybackController`.

Como fazer um ajuste simples novo: campo em `AppPrefs` → chave em `AppSettings.Ajuste` → leitura em `values` →
`Opcao` em `SettingsScreen` com `viewModel.set(chave, valor)` → aplicar onde o efeito acontece (em geral no
`PlaybackService`).

## Padrões de design

- Amostras aprovadas em `docs/mockups/` (edite o `.modelo.html`, não o gerado): `app.html` (biblioteca;
  `python montar_app.py`, fontes `cancoes.modelo.html` e `cenas.js`), `falta.html` (demais telas;
  `python montar_falta.py`), `detalhes.html` (player), `fogueira.html` modelo C e `botoes.html` modelo B.
  `grimorio.html`, `fitas.html` e `refino.html` são do visual antigo.
- Identidade (pedido do usuário): manter a paleta atual, não trazer família de fonte nova sem necessidade,
  padronizar bordas e o detalhe dourado, pouco efeito de luz, preservar a pixel art. Destaque se faz com
  moldura, cor e movimento curto, não com halo ou brilho pulsando.
- Fundo noite, letra cor de osso, moldura preta com filete dourado, cantos retos. Os nomes em `object Grimorio`
  são antigos: `Tinta` é a letra clara, `Rubrica` (vermelho) só preenche, letra de destaque é `OuroClaro`.
- Fontes: Cinzel (títulos) e EB Garamond (texto). Não há tema claro/escuro para escolher.
- O player e o mini player usam as mesmas cores de `object Grimorio`: conferir os dois ao mudá-las.
- Ícone do app: a coruja pousada nos livros, noite de lua (opção B de `docs/mockups/coruja.html`, escolhida em
  2026-12-13), gerado por `python montar_icone.py`.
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
- Ficaram fora do git, sem decisão: `.claude/skills/pixelcore/` (skill baixada com permissão),
  `docs/mockups/um-dia.html` e `visor.html` (amostras antigas).
- Ideias sugeridas e não criadas: skills `/build-check` e `/release-apk`, hook que bloqueia keystore,
  subagente `compose-reviewer`.
