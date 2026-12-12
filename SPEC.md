# Musisol — Especificação técnica

Player de música offline para Android, com visual dark fantasy (ver `docs/mockups/grimorio.html`).
Decisões baseadas nos padrões propostos em 11/12/2026. Tudo pode ser revisto.

**Pendente:** modelo do POCO e versões do Android e da HyperOS; testes no aparelho.

## 1. Ambiente

| Item | Decisão |
|---|---|
| minSdk | 31 (Android 12). Shader AGSL no 33+, manchas de luz estáticas no 31–32 |
| compileSdk / targetSdk | 37.1 / 37 |
| Taxa de atualização | 120Hz nas interações; fundo e ondas a 60fps, só tocando e com o app na frente |
| Distribuição | APK para uso pessoal, sem impedir Play Store depois |
| Build | GitHub Actions. Nada precisa ser instalado no PC para compilar |
| Pacote | `com.playerdemusica.app` |
| Assinatura | Uma única chave para todo o projeto (debug e release), nos segredos do GitHub |
| Idioma | Português (Brasil) |

## 2. O que está implementado

**Visual e movimento**
- Biblioteca em forma de grimório, player em gravura pixel com eclipse no fim da faixa, fogueira como mini-player.
- Transição compartilhada do mini-player para o player cheio; arrastar para baixo fecha.
- Capa com mola: expande e brilha ao tocar, recolhe ao pausar; pulsa leve com os graves.
- Fundo mesh gradient em AGSL com as cores da capa (Palette), transição de 0,9s.
- Ondas finas reagindo a graves, médios e agudos, no player e no mini-player.
- Efeitos: Desligado / Sutil / Intenso. Atraso do visualizador ajustável (Bluetooth).
- Temas escuro, claro e do sistema.

**Biblioteca**
- MediaStore + cache Room; filtros de duração, pastas de voz e pastas escolhidas.
- Músicas, Recentes, Álbuns, Artistas, Pastas, Gêneros, Favoritas, Mais tocadas.
- Busca sem acentos; playlists com criar, renomear, excluir, importar e exportar `.m3u`.

**Reprodução**
- Media3 `MediaLibraryService` + ExoPlayer, gapless, foco de áudio, pausa ao tirar o fone.
- Fila com arrastar para reordenar, tocar a seguir, adicionar à fila e remover.
- Aleatório (cada música uma vez), repetir nenhuma/todas/uma.
- Temporizador por minutos ou ao fim da música.
- Transição suave (fade de 2–8s). **Não é crossfade com sobreposição:** o volume desce
  no fim e sobe no começo, preservando o gapless.
- Equalizador nativo do Android com presets e bandas.
- Retomada da última fila (fone Bluetooth, Android Auto, widget).

**Capas e informações**
- Capa embutida e `cover.jpg`/`folder.jpg` via miniaturas do MediaStore.
- Busca online sob demanda (Deezer → iTunes → MusicBrainz/Cover Art Archive), com
  limpeza do nome do arquivo e pontuação por nome e duração.
- Busca da biblioteca inteira: aplica só resultados confiáveis. Opção automática no Wi-Fi.
- Editor manual (título, artista, álbum, gênero, ano, capa da galeria).
- Correções ficam no banco do app; gravar nas tags é opcional, com confirmação do Android.

**Letras**
- Embutidas no arquivo, `.lrc` de uma pasta liberada pelo usuário, importação manual e
  busca na LRCLIB. Rolagem sincronizada; tocar numa linha pula para ela.

**Sistema**
- `CATEGORY_APP_MUSIC` e "Abrir com" para `audio/*`. O Android não tem "player padrão"
  oficial: a escolha é "Abrir com" → "Sempre".
- Notificação, tela de bloqueio, ilha dinâmica e Bluetooth via `MediaSession`, com botão
  de favoritar e capa limitada a 512 px (limite do Binder).
- Widget da tela inicial e Android Auto.
- Atalho para os ajustes de bateria do app (HyperOS: "Sem restrições" e "Início automático").

## 3. Arquitetura

- Kotlin, Compose, MVVM, Hilt. Pacotes `data`, `data/meta`, `data/lyrics`, `playback`, `ui`.
- Dois bancos Room: `library.db` (cache, pode ser recriado) e `user.db` (dados do usuário,
  exige Migration ao mudar).
- DataStore para filtros, preferências e a fila salva.
- Áudio do visualizador: `AudioProcessor` no ExoPlayer, sem permissão de microfone. Só
  analisa enquanto a tela está visível.
- Tags e letras embutidas com TagLib (`io.github.kyant0:taglib`).

## 4. Riscos conhecidos

- Ilha dinâmica, bateria da HyperOS e atraso do visualizador só se validam no aparelho.
- O equalizador depende do fabricante liberar o efeito para outros apps.
- Busca online depende de APIs públicas que podem mudar ou limitar acesso.
