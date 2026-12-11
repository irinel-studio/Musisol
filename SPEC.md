# PlayerDeMusica — Especificação técnica

Player de música offline para Android, com estética Liquid Glass.
Decisões baseadas nos padrões propostos em 11/12/2026. Tudo pode ser revisto.

**Pendente:** modelo do POCO e versões do Android e da HyperOS.

## 1. Ambiente

| Item | Decisão |
|---|---|
| minSdk | 31 (Android 12). Shaders AGSL no 33+, fallback no 31–32 |
| compileSdk / targetSdk | 37.1 / 37 |
| Taxa de atualização | 120Hz em interações e player; fundo fluido a 30–60fps |
| Distribuição | APK para uso pessoal, sem impedir Play Store depois |
| Build | GitHub Actions. Nada precisa ser instalado no PC para compilar |
| Pacote | `com.playerdemusica.app` |
| Assinatura | Uma única chave para todo o projeto (debug e release), nos segredos do GitHub |
| Idioma | Português (Brasil), textos preparados para tradução |

## 2. Visual e movimento

- Só tema escuro profundo na Fase 1.
- Sem música tocando: azul-noite, violeta e um toque de âmbar.
- Superfícies de vidro: translucidez em camadas, blur de fundo, borda especular.
- Barra inferior e mini-player flutuantes; transição compartilhada para o player cheio.
- Play: capa expande com mola e brilho colorido. Pause: capa recolhe e sombra diminui.
- Visualizador em ondas fluidas. Intensidade: Desligado / **Sutil** / Intenso.
- Fundo mesh gradient (AGSL) com cores da capa e transição suave entre faixas.

## 3. Capas e metadados

- Leitura local: tags ID3/Vorbis/FLAC, capa embutida, `cover.jpg` e `folder.jpg`.
- Busca online sob demanda ("Buscar info"). Automática no Wi-Fi é opção desligada.
- Fontes, em ordem: Deezer, iTunes, MusicBrainz + Cover Art Archive, respeitando limites.
- Aplicação automática só com alta confiança (nome e duração); o resto vai para revisão.
- Correções salvas no Room. Gravar no arquivo é ação explícita, com confirmação do Android.
- Editor manual: título, artista e capa da galeria.
- Dimensionamento: até 5.000 faixas.

## 4. Fases

| Fase | Conteúdo |
|---|---|
| 1 | Biblioteca e filtros, player e fila, gapless, serviço em segundo plano e integrações, Liquid Glass, visualizador, capas locais, busca online sob demanda, editor simples (só banco), favoritas, busca, sleep timer |
| 2 | Playlists com `.m3u`, letras `.lrc` e embutidas, equalizador nativo, gravação em tags |
| 3 | Crossfade, widgets, tema claro, Android Auto |

Ordem da Fase 1:

1. **Base:** projeto, serviço de reprodução, lista simples, "Abrir com", build no GitHub.
2. Biblioteca com Room (álbuns, artistas, pastas, gêneros, filtros).
3. Design system Liquid Glass, navegação, mini-player e player cheio.
4. Fila, aleatório, repetição, favoritas, busca, sleep timer.
5. Capas e metadados.
6. Visualizador e fundo reativo; ajuste de performance e bateria no POCO.

## 5. Arquitetura

- Kotlin, Jetpack Compose, MVVM com fluxo unidirecional.
- Um módulo `app` com pacotes `playback`, `data`, `ui`; separar em módulos quando crescer.
- Hilt (entra junto com o Room, na etapa 2).
- AndroidX Media3: ExoPlayer + `MediaSessionService` (`MediaLibraryService` na Fase 3).
- Room, DataStore, Coil, Retrofit/OkHttp.
- Blur de fundo com Haze; brilho e bordas com AGSL próprio.
- Áudio do visualizador via `AudioProcessor` (sem permissão de microfone), com compensação de atraso.
- Aleatório: embaralha a fila inteira sem repetir até tocar todas.

## 6. Sistema, POCO e HyperOS

- `CATEGORY_APP_MUSIC` e `ACTION_VIEW` para `audio/*` via `content://` e `file://`.
- O Android não tem "player padrão" oficial: a escolha é "Abrir com" → "Sempre".
- Audio focus e pausa ao desconectar fones.
- Ilha dinâmica, tela de bloqueio e Bluetooth via `MediaSession` padrão; o layout é decidido pelo sistema.
- Controles: anterior, play/pause, próxima, progresso e favoritar (se o sistema exibir).
- Fechar pelos recentes: continua se estiver tocando; encerra se estiver pausado.
- Guia opcional na primeira execução para "Sem restrições" e "Início automático".
- Permissões só de áudio e notificações, no momento do uso.
- Ignorar áudios com menos de 30s e pastas de WhatsApp e gravações.

## 7. Performance

- Shaders, blur animado e leitura de áudio param em segundo plano ou com a tela apagada.
- Recomposições isoladas com `graphicsLayer` e `drawWithCache`.
