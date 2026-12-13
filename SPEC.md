# Musisol — Especificação técnica

Player de música offline para Android, com visual dark fantasy em pixel art
(amostras aprovadas em `docs/mockups/`).
Decisões baseadas nos padrões propostos em 11/12/2026. Tudo pode ser revisto.

A versão 1.4.0 foi testada e aprovada no aparelho em 13/12/2026.

## 1. Ambiente

| Item | Decisão |
|---|---|
| minSdk | 31 (Android 12) |
| compileSdk / targetSdk | 37.1 / 37 |
| Animações | Param com o app em segundo plano ou pausado |
| Distribuição | APK para uso pessoal, sem impedir Play Store depois |
| Build | GitHub Actions. Nada precisa ser instalado no PC para compilar |
| Pacote | `com.playerdemusica.app` |
| Assinatura | Uma única chave para todo o projeto (debug e release), nos segredos do GitHub |
| Idioma | Português (Brasil) |

## 2. O que está implementado

**Visual e movimento**
- Abertura no portão do castelo (pode ser desligada).
- Biblioteca em cinco abas com cenários vivos: Canções (castelo), Álbuns (galeria com o gato),
  Artistas (salão dos bichos músicos), Listas (biblioteca da coruja) e Pastas (tesouro com o dragão).
- Player em gravura pixel com o arco do sol e da lua; fogueira como mini player.
- Gestos no player: arrastar para baixo fecha, para os lados troca de música, dois toques favoritam.
- Paisagem que se mexe com o som, com atraso ajustável para Bluetooth.
- Animações Completas, Poucas ou Nenhuma, e a opção de reduzir movimento.
- Paleta única de noite; não há tema claro.

**Biblioteca**
- MediaStore + cache Room; filtros de duração, pastas de voz e pastas escolhidas.
- Canções (por título, artista ou mais novas, com índice de letras), Álbuns, Artistas, Listas,
  Pastas, Gêneros, Favoritas, Mais tocadas e Recentes.
- Busca sem acentos; playlists com criar, renomear, excluir, importar e exportar `.m3u`.
- Cópia das listas e favoritas em JSON, para guardar e trazer de volta.

**Reprodução**
- Media3 `MediaLibraryService` + ExoPlayer, gapless, foco de áudio, pausa ao tirar o fone.
- Fila com arrastar para reordenar, tocar a seguir, adicionar à fila e remover.
- Aleatório (cada música uma vez), repetir nenhuma/todas/uma.
- Temporizador por minutos ou ao fim da música.
- Transição suave (fade de 2–8s). **Não é crossfade com sobreposição:** o volume desce
  no fim e sobe no começo, preservando o gapless.
- Equalizador de dez faixas com ajustes prontos, pré-amplificador, graves, agudos e ambiente.
- Velocidade, tom, repetir um trecho, nivelar volume, equilíbrio dos lados e efeitos de som.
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
  de favoritar.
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
