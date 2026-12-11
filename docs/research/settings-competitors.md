# Ajustes e opções dos melhores players offline: pesquisa para o Musisol

Pesquisa A, 11/12/2026. Apps analisados: Poweramp, Musicolet, Samsung Music, Apple Music, Oto Music,
Retro Music / Metro, Phonograph / Gramophone, Auxio, BlackPlayer, Pi Music Player, Xiaomi/HyperOS Música.

**Como ler:**
- **Fontes primárias** foram os arquivos `strings.xml` do Auxio, do Retro Music e do Gramophone, que trazem
  o texto exato de cada ajuste. Também usei manuais oficiais (Samsung, Apple, Xiaomi), o FAQ do BlackPlayer,
  o site do Musicolet e artigos e fóruns sobre o Poweramp.
- Os itens marcados com **(*)** vêm de conhecimento prévio sobre o app e não apareceram nas páginas
  consultadas. Confirme no aparelho antes de citá-los como fato. Várias páginas bloquearam acesso
  automático (Play Store, fórum do Poweramp, manual do Pi e APKMirror do Oto).
- A coluna **"Já existe no Musisol?"** foi preenchida a partir de `SPEC.md`, `CLAUDE.md`, `AppSettings.kt`,
  `SettingsScreen.kt` e de buscas no código. Um "parcial" indica que o comportamento existe, mas fixo,
  sem opção para o usuário.

Abreviações: PA = Poweramp, MC = Musicolet, SM = Samsung Music, AM = Apple Music, OT = Oto,
RM = Retro/Metro, GR = Gramophone (Phonograph), AX = Auxio, BP = BlackPlayer, PI = Pi Music Player,
XM = Xiaomi Música.

---

## 1. Tabela de opções por categoria

### 1.1 Reprodução

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Gapless | Toca sem silêncio entre faixas | AX, OT, BP, PA, GR (todos via ExoPlayer ou motor próprio) | Sempre ligado, sem chave | Alta | sim (fixo) |
| Crossfade com sobreposição | Sobrepõe o fim de uma faixa ao começo da próxima | PA, SM, AM, RM ("Crossfade (Beta)"), BP | Desligado; 2–12 s | Média | não (só fade sem sobreposição) |
| Fade ao pausar/retomar | Abaixa e sobe o volume ao pausar e ao dar play | RM ("Fade audio"), OT, PA | Ligado, 300 ms | Alta | não |
| Fade no fim/início da faixa | Volume desce no fim e sobe no começo | Musisol | Desligado | — | sim |
| Comportamento do "Anterior" | Volta ao início da faixa se passou de X s, ou sempre vai para a anterior | AX ("Rewind before skipping back"), GR ("Always skip to previous track"), BP ("Fast/Classic"), MC | Volta ao início se passou de 3 s | Alta | parcial (padrão do Media3, sem opção) |
| Lembrar pausa ao pular | Mantém o estado pausado ao trocar de faixa ou editar a fila | AX ("Remember pause") | Ligado | Baixa | não |
| Pausar ao repetir | Pausa quando a faixa repete | AX ("Pause on repeat") | Desligado | Baixa | não |
| Pausar com volume zero | Pausa quando o volume chega a 0 e retoma quando sobe | RM ("Pause on zero") | Desligado | Média | não |
| Velocidade e tom | Muda a velocidade (0,5–2×) e o tom | PA, MC (*), BP (*), Oto (*) | 1,0× | Média | não |
| Pular silêncio | Corta silêncios no meio e entre faixas | SM ("Skip silence between tracks"), PA (*) | Desligado | Média | não |
| Lembrar posição em faixas longas | Retoma audiolivros e mixes de onde parou | MC (*), PA (*) | Ligado para faixas com mais de 10 min | Média | parcial (retoma só a última fila) |
| Tocar ao abrir o app | Começa a tocar assim que o app abre | GR ("Play on launch") | Desligado | Baixa | não |
| Parar ao fechar dos recentes | Encerra a reprodução quando o app é removido dos recentes | AX ("Always exit on close"), GR ("Stop on dismiss") | Desligado | Média | não |
| Ignorar foco de áudio ("Always play") | Continua tocando mesmo se outro app pedir o áudio | RM ("Always play") | Desligado | Baixa | não |
| Desabilitar alto-falante interno | Toca só em fone ou Bluetooth | RM ("Disable internal speaker") | Desligado | Baixa | não |
| Audio offload | Decodifica no DSP para economizar bateria | GR ("Audio offload") | Ligado se não houver EQ ou visualizador | Média | não |
| Qualidade de saída / resampler / dither / alta resolução | Controla a saída de 24 bits/alta taxa, o resampler e o dither | PA ("Hi-Res output", "Resampler", "Dither"), AM ("Lossless") | Automático | Baixa | não |
| Ignorar comandos Bluetooth por X s | Evita play acidental ao conectar o fone | PA ("Ignore Bluetooth commands") | 1 s | Baixa | não |

### 1.2 Fila e aleatório

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Aleatório sem repetição | Toca cada música uma vez | Todos | Ligado | — | sim |
| Lembrar aleatório | Mantém o aleatório ligado ao tocar uma nova lista | AX ("Remember shuffle") | Ligado | Média | não (verificar) |
| Ao tocar da biblioteca | Escolhe o que entra na fila ao tocar uma música da lista (todas as músicas, o álbum, o artista ou só ela) | AX ("When playing from the library", "…from item details") | Toda a lista visível | Alta | não (fixo) |
| No fim da fila | Para, repete ou volta à categoria anterior | PA ("On Queue End"), MC (*) | Parar | Média | parcial (repetir todas) |
| Aleatório respeita a fila | Aplica o aleatório ou não sobre a fila manual | PA ("Ignore Shuffle") | Respeitar a ordem manual | Baixa | não |
| Modos de aleatório | Por faixas, por álbuns, por álbuns em ordem etc. | PA (5 modos, alvo de reclamação) | Só faixas | Baixa | não |
| Múltiplas filas | Mantém várias filas (até 20) e alterna entre elas | MC (exclusivo) | 1 | Baixa | não |
| Salvar fila como playlist | Transforma a fila atual em uma playlist | MC, PA, RM, SM | — | Alta | não (verificar) |
| Rolar até a música tocando | A lista se posiciona na faixa atual | RM ("Scroll to the playing song") | Ligado | Média | não |
| Buscar dentro da playlist | Mostra um campo de busca na playlist | RM ("Enable search in playlist"), MC (QuickSearchBox) | Ligado | Média | não |

### 1.3 Biblioteca e varredura

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Duração mínima | Ignora áudios curtos | PA ("Ignore Short Tracks"), RM, GR, XM ("By length"), MC | 30 s | — | sim |
| Filtro por tamanho do arquivo | Ignora arquivos pequenos | XM ("By size") | Desligado | Baixa | não |
| Pastas incluídas (whitelist) | Carrega só as pastas escolhidas | AX ("Folders to load"), PA ("Music Folders"), RM, GR | Todas | Média | parcial (só oculta pastas) |
| Pastas excluídas (blacklist) | Oculta pastas | AX, RM, GR, BP (EX), PA | WhatsApp e gravações ocultos | — | sim |
| Ocultar não música | Ignora podcasts e toques | AX ("Exclude non-music") | Ligado | Média | parcial (pastas de voz) |
| Incluir arquivos ocultos | Lê pastas começando com "." | AX ("Include hidden files") | Desligado | Baixa | não |
| Recarregar automaticamente | Reindexa quando a pasta muda | AX ("Automatic reloading") | Ligado | Média | não (verificar) |
| Reescanear / limpar cache | Faz uma releitura completa das tags | AX ("Refresh music" / "Rescan music"), PA ("Rescan"), BP | — (botão) | Alta | não (sem botão) |
| Separadores de valores múltiplos | Divide "A; B" e "A / B" em vários artistas | AX ("Multi-value separators") | `;` e `/` | Média | não |
| Ordenação inteligente | Ignora "The", "A" e "O" e ordena números naturalmente | AX ("Intelligent sorting") | Ligado | Média | não |
| Ocultar colaboradores | Mostra só o artista do álbum | AX ("Hide collaborators") | Desligado | Baixa | não |
| Ordenação por lista | Ordena por título, artista, ano, data de adição ou duração | MC, BP, OT, RM, PA | Título | Alta | não |
| Abas visíveis e ordem | Escolhe e reordena as abas da biblioteca | AX ("Library tabs"), RM ("Library categories"), GR ("Configure tab order"), OT, BP | Todas | Alta | não |
| Lembrar última aba | Abre na última aba usada | RM ("Remember last tab"), BP ("Startpage") | Ligado | Média | não |
| Intervalo de "Adicionadas recentemente" | Define o período considerado recente | RM ("Last added playlist interval"), BP | 1 mês | Baixa | não (verificar Recentes) |
| Pausar histórico | Para de registrar o que foi tocado | RM ("Pause history") | Desligado | Média | não |
| Mostrar nome do arquivo | Usa o nome do arquivo no lugar do título na aba de pastas | GR ("Show file names") | Desligado | Baixa | não |
| Lembrar última pasta | Volta à última pasta aberta | RM ("Save last directory") | Ligado | Baixa | não |
| Grade/lista e tamanho da grade | Mostra álbuns e artistas em grade de N colunas ou em lista | RM, OT, PA | Grade de 2 colunas | Média | não |

### 1.4 Capas e metadados

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Baixar capas que faltam | Busca capas online | PA ("Download Album Art"), RM | Sob demanda | — | sim |
| Busca automática no Wi-Fi | Corrige a biblioteca sozinho no Wi-Fi | Musisol | Desligado | — | sim |
| Imagens de artista | Baixa fotos dos artistas | RM ("Auto-download artist images") | Desligado | Média | não |
| Fonte da capa | Escolhe entre embutida, cover.jpg e MediaStore | AX ("Album covers"), RM ("Ignore Media Store covers") | Embutida, depois pasta | Baixa | parcial (fixo) |
| Forçar capa quadrada | Corta a capa em 1:1 | AX ("Force square album covers") | Ligado | Baixa | não |
| Forma da capa | Cantos arredondados ou formato "cookie" | AX ("Round mode"), GR ("Album round corner", "Cookie cover") | Arredondada | Baixa | parcial (fixo) |
| Editor de tags em lote | Edita várias faixas de uma vez | MC, PA (*), BP | — | Média | não (só individual) |
| Gravar correções nas tags | Copia os dados do banco para o arquivo | Musisol, MC, BP | Confirmação | — | sim |
| Limpar cache de miniaturas | Apaga as capas em cache | BP ("Delete Thumbnails") | — (botão) | Média | não |
| Mostrar formato, bitrate e frequência | Exibe FLAC, 24 bits e 96 kHz no player | RM ("Song info"), GR ("Audio quality info"), PA | Desligado | Média | não |
| Salvar capa na galeria | Exporta a capa em tela cheia | MC | — | Baixa | não |

### 1.5 Letras

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Letras embutidas e .lrc | Lê a letra do arquivo e de arquivos .lrc | MC, GR, OT, RM, PA, BP | Ligado | — | sim |
| Pasta de .lrc | Escolhe a pasta de onde vêm os .lrc | Musisol | — | — | sim |
| Busca online de letras | Busca na LRCLIB ou abre o navegador | Musisol (LRCLIB), PA (navegador) | Sob demanda | — | sim |
| Criar letra sincronizada | Marca o tempo de cada linha no editor | MC (Tag Editor) | — | Baixa | não |
| Tamanho, negrito e alinhamento | Configura a aparência da letra | GR ("Bold lyrics", "Center alignment", "Font size") | Centro, normal | Média | não |
| Manter tela ligada com letras | Impede que a tela apague enquanto a letra aparece | RM ("Keep screen on when showing lyrics") | Ligado | Alta | não |
| Letra na notificação/barra de status | Mostra a linha atual no lugar do título | GR ("Notification lyrics", "Status bar lyrics") | Desligado | Baixa | não |
| Desligar animação das linhas | Remove o movimento da letra | GR ("Disable animations") | Desligado | Média (acessibilidade) | não |
| Remover espaços das linhas | Limpa espaços em branco da letra | GR ("Remove spaces around lyrics") | Ligado | Baixa | não |
| Ajuste de sincronia (offset) | Adianta ou atrasa a letra | PA (*), MC (*) | 0 ms | Média | não |
| Letra na tela de bloqueio | Mostra a letra sobre a tela bloqueada | MC (lock screen com fila e letras) | Desligado | Baixa | não |

### 1.6 Visual e tema

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Tema claro/escuro/sistema | Define o tema do app | Todos | Sistema | — | sim (padrão atual: escuro) |
| Preto puro (AMOLED) | Usa fundo #000 | AX ("Black theme"), GR ("Pure black"), PI ("Black"), RM | Desligado | Média | não |
| Cor de destaque | Paleta fixa, Material You ou cor da capa | AX ("Color scheme"), RM ("Wallpaper accent", "Adaptive color"), OT, BP (11 cores) | Cor da capa | Média | parcial (sempre cor da capa) |
| Cores dessaturadas | Atenua as cores no modo escuro | RM ("Desaturated color"), GR ("Color accuracy") | Desligado | Baixa | não |
| Tema do player | Escolhe entre 10 ou mais layouts do "tocando agora" | RM (10+), OT, PA ("Skin"), BP | Um só bem feito | Baixa | não |
| Intensidade do desfoque | Controla o blur do fundo | RM ("Blur amount") | Médio | Média (desempenho) | não |
| Efeitos reativos | Ondas e pulsação com o som | Musisol, PA (visualizações) | Sutil | — | sim |
| Atraso do visualizador | Compensa a latência do Bluetooth | Musisol | 250 ms | — | sim |
| Fonte e tamanho do texto | Escolhe a fonte do app | RM ("Use Manrope font"), GR ("Font size"), BP (*) | Sistema | Baixa | não |
| Título centralizado/negrito | Configura o estilo do título no player | GR | — | Baixa | não |
| Estilo da barra de progresso | Simples ou em onda | PA ("Seekbar Style"), GR ("Default progress bar") | Onda | Baixa | não |
| Modo tela cheia (imersivo) | Esconde as barras do sistema | RM ("Fullscreen app") | Desligado | Baixa | não |
| Manter tela ligada | Mantém a tela acesa no player | RM ("Keep the screen on"), PI | Desligado | Média | não |
| Idioma do app | Escolhe o idioma independente do sistema | RM ("Select language") | Sistema | Baixa | não |
| Ícone e atalhos do app | Colore os atalhos do launcher | RM ("Colored app shortcuts") | — | Baixa | não |

### 1.7 Gestos e controles

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Deslizar na capa para trocar faixa | Swipe lateral pula para a próxima ou a anterior | PA, RM ("Swipe anywhere to change song"), OT | Ligado | Alta | não (verificar) |
| Arrastar para baixo fecha o player | Fecha o player com um gesto | RM ("Swipe to dismiss"), Musisol | Ligado | — | sim |
| Deslizar o mini-player | Swipe troca de faixa; arrastar para baixo fecha | PA, RM | Ligado | Média | não |
| Ação extra no mini-player | Botão configurável no mini-player (próxima, favoritar, aleatório) | AX ("Custom playback bar action"), RM ("Extra controls") | Próxima | Média | não |
| Controle de volume no player | Mostra um slider de volume no player | RM ("Volume controls") | Desligado | Baixa | não |
| Ações rápidas na capa | Toque longo abre letras, editor e timer | BP ("Quick Actions"), PA | — | Baixa | não |
| Long-press em aleatório/repetir | Abre os modos ao segurar o botão | BP | — | Baixa | não |
| Toque na notificação abre o player | Abre o player em vez da biblioteca | RM ("Show now playing screen") | Ligado | Média | não (verificar) |
| Seleção múltipla e inverter seleção | Aplica uma ação em lote | MC | — | Média | não (verificar) |

### 1.8 Notificação, tela de bloqueio e widget

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Botões da notificação | Escolhe os botões extras (favoritar, aleatório, repetir, fechar) | PA, MC (add a playlists pela notificação), AX | Favoritar e fechar | Alta | parcial (favoritar fixo) |
| Capa na tela de bloqueio / desfoque | Usa a capa como fundo da tela de bloqueio | PA ("Album Art", "Blur"), RM ("Show album cover", "Blur album cover"), BP | Sistema decide | Baixa (Android 13+ ignora) | não |
| Player próprio na tela de bloqueio | Desenha uma tela cheia sobre o bloqueio | RM ("Fullscreen controls", "Show when locked"), MC | Desligado | Baixa | não |
| Esconder notificação ao pausar | Remove a notificação após X min pausado | BP ("Auto Hide Notification"), PA (*) | 30 min | Média | não |
| Widgets redimensionáveis / vários estilos | Oferece widgets que se ajustam ao tamanho e mais de um estilo | AX, OT (3 widgets Material You), MC, RM | — | Média | parcial (1 widget) |
| Transmitir "tocando agora" | Envia a faixa atual para scrobblers e outros apps | BP ("Broadcast Now Playing"), PA | Ligado | Baixa | parcial (MediaSession) |
| Serviço persistente | Mantém o serviço vivo em segundo plano | BP ("Persistent Service"), PA ("Keep Service") | Desligado | Baixa | não |

### 1.9 Fone e Bluetooth

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Pausar ao desconectar o fone | Pausa quando o áudio fica "barulhento" | Todos | Ligado | — | sim (fixo) |
| Retomar ao conectar o fone com fio | Dá play ao plugar | PA ("Resume on wired"), AX ("Headset autoplay"), RM ("Auto-play") | Desligado | Alta | não |
| Retomar ao conectar Bluetooth | Dá play ao conectar | PA ("Resume On Bluetooth"), RM ("Bluetooth playback") | Desligado | Alta | parcial (o botão do fone retoma) |
| Ações do botão do fone (1, 2, 3 ou 4 toques) | Mapeia play, próxima, anterior e favoritar | MC (*), PA (*); Symfonium como referência | 1 = play/pause, 2 = próxima, 3 = anterior | Média | não (padrão do Media3) |
| Volume ao conectar | Define um volume inicial por tipo de saída | PA (*) | Desligado | Baixa | não |
| Modo carro / Android Auto | Navega a biblioteca no carro | MC, AX, OT, RM ("Driving Mode") | — | — | sim (Android Auto) |

### 1.10 Áudio e equalizador

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Equalizador com presets e bandas | Ajusta as frequências | Todos | Desligado | — | sim |
| Equalizador por saída | Usa um EQ diferente para fone, Bluetooth e alto-falante | PA (*) | Desligado | Média | não |
| Graves e virtualizador | Reforça os graves e amplia o palco sonoro | PI (bass boost, 3D, virtualizer), PA, BP | 0 | Média | não (verificar EqualizerScreen) |
| Amplificador (Loudness Enhancer) | Aumenta o volume acima do limite | BP ("Loudness Enhancer"), PA | 0 dB | Baixa | não |
| Balanço L/R | Ajusta o equilíbrio entre os canais | PA | Centro | Baixa | não |
| Mono | Mistura os canais | PA (*) | Desligado | Média (acessibilidade) | não |
| ReplayGain / normalização | Nivela o volume por faixa ou por álbum | AX ("Volume normalization", "ReplayGain strategy", "pre-amp"), GR (mode, pre-amp, attenuation, DRC), PA ("Replay Gain", "Source", "Preamp"), SM ("Volume leveling"/"Smart volume"), AM ("Sound Check") | Ligado, faixa e álbum automático, pre-amp 0 dB | Alta | não |
| Prevenção de clipping | Limita os picos após o ganho | PA, GR (DRC) | Ligado | Média | não |
| Usar EQ externo | Abre o Wavelet ou outro EQ do sistema | AX ("External equalizer") | — (botão) | Média | não (verificar) |
| Dolby Atmos / Adapt Sound | Aplica o efeito do fabricante | SM, XM, AM | Sistema | Baixa (depende do aparelho) | não |
| Corrigir EQ que desliga sozinho | Reaplica a sessão de áudio | BP ("Fix Equalizer turning off") | Ligado | Média (HyperOS) | não |
| Controle direto de volume (DVC) | Aplica o volume no motor do app, não no sistema | PA ("Direct Volume Control") | Desligado | Baixa | não |

### 1.11 Temporizador

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Por minutos | Para depois de X min | Todos (PA de 5 a 120 min, XM, SM, PI, RM, BP) | 30 min | — | sim |
| Ao fim da música | Espera a faixa acabar | PA ("Play Last Song To End"), Musisol | Ligado | — | sim |
| Por número de músicas | Para depois de N faixas | MC | 5 | Média | não |
| Fade-out antes de parar | Abaixa o volume no último minuto | PA (*) | 30 s | Média | não |
| Lembrar último tempo | Reabre com o último valor | PA (slider persistente) | Ligado | Baixa | não (verificar) |
| Atalho rápido do timer | Abre o timer pelo player ou por uma ação | BP ("Show Sleep timer", Quick Action) | — | Baixa | sim (no player) |

### 1.12 Privacidade e backup

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Sem internet / modo offline total | Bloqueia qualquer acesso à rede | MC (sem permissão de internet), AX, Metro (build offline) | Busca online só por ação do usuário | Média | parcial (há busca online; falta uma chave "nunca acessar a rede") |
| Backup e restauração | Exporta e importa ajustes, playlists, favoritas e contagens | MC (*), PA (*, exporta ajustes) | — (botão) | Alta | não (só playlists .m3u) |
| Importar/exportar playlists .m3u | Troca playlists com outros apps | MC, BP, Musisol | — | — | sim |
| Pausar histórico | Não registra o que foi tocado | RM | Desligado | Média | não |
| Limpar histórico e contagens | Zera "Mais tocadas" e "Recentes" | PA (*), RM (*) | — (botão) | Média | não |
| Exportar logs | Gera um diagnóstico para suporte | GR ("Export app logs") | — | Baixa | não |
| Licenças e versão | Mostra a tela "Sobre" | AX, RM, GR | — | Baixa | não (verificar) |

### 1.13 Acessibilidade

| Opção | O que faz | Quais apps têm | Valor padrão sugerido | Prioridade | Já existe no Musisol? |
|---|---|---|---|---|---|
| Reduzir movimento | Desliga animações e shaders | GR (animações da letra), Musisol (Efeitos: Desligado) | Seguir a opção do sistema "Remover animações" | Alta | parcial |
| Tamanho de fonte da letra/app | Aumenta o texto | GR ("Font size") | Sistema | Média | não |
| Áudio mono / balanço | Atende quem ouve de um lado só | PA (*) | Desligado | Média | não |
| Alto contraste / sem vidro | Troca o vidro translúcido por um fundo sólido | — (oportunidade; RM usa "Desaturated color") | Desligado | Média | não |
| Rótulos de leitor de tela | Descreve os controles para o TalkBack | AX (foco em UX) | — | Alta (não é ajuste, é requisito) | verificar |
| Controle por voz | Comanda o player pela voz | SM (antigo) | — | Baixa | não |

---

## 2. Top 25 para implementar agora

Dificuldade estimada com Media3 ExoPlayer e a arquitetura atual (DataStore, `PlaybackService`, Room).

| # | Opção | Por que vale | Dificuldade |
|---|---|---|---|
| 1 | ReplayGain / normalização de volume | Pedido número 1 de quem tem biblioteca mista. AX, GR, PA, SM e AM têm. Ler as tags com TagLib e aplicar o ganho em `player.volume` ou num `AudioProcessor` | médio |
| 2 | Ordenação das listas (título, artista, ano, data de adição, duração, crescente/decrescente) | Todo concorrente tem, e o Musisol não tem nenhuma. Função pura em `Library.kt` | fácil |
| 3 | Retomar ao conectar o fone (com fio e Bluetooth, chaves separadas) | Recurso elogiado no PA. `AudioDeviceCallback` no service, com play só se havia fila | médio |
| 4 | Comportamento do "Anterior" (reiniciar após 3 s ou sempre voltar) | AX, GR, BP e MC expõem a opção. `setMaxSeekToPreviousPositionMs` ou override no `ForwardingPlayer` | fácil |
| 5 | Fade ao pausar e retomar | Polimento perceptível, já existe a infra de fade. Rampa de `volume` antes do `pause()` | fácil |
| 6 | Abas visíveis e ordem da biblioteca | AX, RM, GR, OT e BP. Simplifica a biblioteca de quem não usa Gêneros e Pastas | médio |
| 7 | Backup e restauração (ajustes, favoritas, playlists, contagens, correções) | `user.db` guarda anos de dados, e trocar de celular hoje perde tudo. Exportar ZIP com o banco e o DataStore via SAF | médio |
| 8 | "Ao tocar uma música da lista, tocar…" (a lista toda / só ela / o álbum) | Define o modelo mental da fila. Opção do AX muito citada | fácil |
| 9 | Velocidade de reprodução (e tom) | Audiolivros, aulas e treino. `PlaybackParameters` já é nativo | fácil |
| 10 | Manter a tela ligada com letras (e opção geral no player) | Quem canta junto sofre com a tela apagando. `FLAG_KEEP_SCREEN_ON` condicional | fácil |
| 11 | Pular silêncio | SM tem. `ExoPlayer.setSkipSilenceEnabled(true)` em uma linha | fácil |
| 12 | Lembrar a posição em faixas longas | Audiolivros e mixes. Salvar a posição por faixa no `user.db` quando a duração passar de 10 min (exige Migration) | médio |
| 13 | Botão "Reescanear biblioteca" e "Limpar cache de capas" | Resolve tags editadas fora do app sem reinstalar. O `library.db` pode ser recriado | fácil |
| 14 | Temporizador por número de músicas + fade-out antes de parar | MC tem o primeiro, PA o segundo. Estende o timer que já existe | fácil |
| 15 | Preto puro (AMOLED) | Barato e pedido em todo app com tema escuro. Variante da paleta em `Theme.kt` | fácil |
| 16 | Deslizar na capa para trocar de faixa (e no mini-player) | Gesto padrão no PA, RM e OT. `detectHorizontalDragGestures` com mola | médio |
| 17 | Botões configuráveis da notificação (favoritar, aleatório, repetir, fechar) | O Media3 `CommandButton` com `setCustomLayout` já está em uso para favoritar | médio |
| 18 | Mostrar formato, bitrate e frequência no player | Audiófilos querem confirmar FLAC 24/96. `Format` do ExoPlayer via `onTracksChanged` | fácil |
| 19 | Parar ao remover dos recentes | AX e GR têm. Override de `onTaskRemoved` com a chave | fácil |
| 20 | Pausar com volume zero e retomar ao subir | RM tem e é útil para quem zera o volume em vez de pausar. Observar `STREAM_MUSIC` | médio |
| 21 | Separadores de múltiplos artistas (`;` `/` `feat.`) | Corrige a aba Artistas para quem tem feats. Mexe no agrupamento em `Library.kt`, que é testável | médio |
| 22 | Ordenação inteligente (ignorar "The/O/A", números naturais) | Barata e melhora todas as listas. Comparator em `Library.kt` | fácil |
| 23 | Crossfade real com sobreposição | Pedido comum (PA, SM, AM, RM). Exige dois ExoPlayers ou um mixer próprio e conflita com o gapless | difícil |
| 24 | Busca dentro dos Ajustes | O MC tem e o padrão Android também. Quando a lista crescer com este Top 25, vira necessidade. Índice estático de títulos e sinônimos | médio |
| 25 | Esconder a notificação após X min pausado | Evita a notificação "fantasma" que irrita no HyperOS. `stopSelf` com timer quando está pausado | fácil |

Ficaram de fora do Top 25 por custo ou risco: EQ por saída de áudio, múltiplas filas (MC), editor de tags
em lote, letra na barra de status (só Meizu e HyperOS antigos), player próprio na tela de bloqueio
(o Android 13+ já entrega a mídia no bloqueio) e resampler/DVC (nicho do PA).

---

## 3. Reclamações sobre telas de ajustes e como os melhores organizam

### 3.1 Reclamações recorrentes

1. **Opções demais e jargão técnico (Poweramp).** Revisões dizem que o número de ajustes intimida e
   que os rótulos técnicos confundem o ouvinte casual. Uma delas resume o Poweramp como app para quem
   aceita "passar 20 minutos nos ajustes". O TheNextWeb chamou a interface de pouco intuitiva e opressiva
   para quem só quer ouvir música.
2. **Opções espalhadas em várias telas.** No fórum do Poweramp, um usuário reclama que, a cada versão,
   as opções ficam espalhadas por mais telas. Outro pede para simplificar os cinco modos de aleatório.
3. **Ajuste que muda sozinho ou não "pega".** Há relatos de aleatório que volta ao padrão e de ReplayGain
   que só funciona depois de desligar e religar (PA). Ajustes de comportamento precisam de efeito
   imediato e visível.
4. **Opções enterradas em menus inesperados.**
   - O filtro de duração da Xiaomi fica em Conta > Ajustes > Ajustes avançados.
   - O Adapt Sound da Samsung aparece no app em um modelo e nos ajustes do sistema em outro.
   - No BlackPlayer, opções úteis ficam em "Interface > More…" ou em "Advanced".
   - No Poweramp, a fila fica em "Library > Queue", lugar que ninguém adivinha.
5. **Recursos básicos atrás de paywall.** O BlackPlayer cobra pela blacklist de pastas e pela página
   inicial; o Oto+ cobra pelo EQ de 10 bandas e pelos temas.
6. **Opções que dependem do aparelho sem avisar.** Equalizador que desliga sozinho (BP), crossfade
   indisponível em certos Snapdragon (BP), "Show when locked" exigindo reiniciar o app (RM) e
   cliques duplos e triplos do fone que o firmware do fone intercepta (nota do Podcast Addict).
7. **Opções que gastam bateria sem aviso.** O FAQ do BlackPlayer lista o que desligar para economizar.
   O RM avisa sobre "Keep screen on" e sobre o desfoque ("lower is faster").
8. **Falta de padrões sensatos.** O usuário não deveria precisar configurar nada para ter gapless,
   pausa ao tirar o fone e filtro de áudios curtos.

### 3.2 Como os melhores organizam

- **Poucas categorias de topo, cada uma com uma linha de descrição.** O Auxio usa quatro telas:
  "Look and feel" (tema e cores), "Personalize" (controles e comportamento), "Content" (como música
  e imagens são carregadas) e "Audio" (som e comportamento de reprodução). O Gramophone segue o mesmo
  modelo ("Appearance", "Behavior", "Player UI", "Audio", "Library", "Experimental", "About"), sempre
  com subtítulo.
- **Uma descrição curta em cada opção** dizendo o efeito e o custo. Exemplo do Auxio: "Can be faster,
  but may behave worse with some devices". O RM avisa sobre bateria no próprio item.
- **Aviso no lugar do risco.** O Auxio alerta que pre-amp alto pode causar picos e que separadores podem
  quebrar tags. O GR rotula "Experimental" numa seção própria.
- **Busca nos ajustes.** O Musicolet tem "Search option in the Settings menu" (site oficial). É o
  padrão do Android Settings e resolve o problema de "opção enterrada" do Poweramp.
- **Ajustes onde a ação acontece (acesso rápido):**
  - O Poweramp põe o timer no ícone de relógio do player e as "List Options" no menu de três pontos.
  - O BlackPlayer usa Quick Actions na capa e long-press em aleatório e repetir.
  - A Samsung põe EQ e Dolby em "Sound quality and effects" no menu do player.
  - O Musisol já faz isso com o timer e a fila no player e pode seguir o mesmo caminho com velocidade
    e EQ.
- **Separar "Avançado" e "Experimental"** para que o caso comum fique curto (GR, BP "Advanced Settings",
  PA "Advanced Tweaks").
- **Padrões que funcionam sem tocar em nada.** Auxio e Apple Music expõem poucas opções e decidem bem
  por padrão. A Apple quase não tem ajustes no app; eles ficam no app Ajustes do sistema, com apenas
  "Sound Check", "EQ", "Crossfade" e "Dolby Atmos" em Audio.

### 3.3 Recomendação de estrutura para o Musisol

Hoje a tela tem sete grupos: Visual, Som, Informações e capas, Letras, Bateria, Biblioteca e Pastas
exibidas. Com o Top 25 a lista dobra. Proposta:

1. **Busca no topo da tela de Ajustes**, filtrando títulos, descrições e sinônimos ("crossfade" acha
   "Transição suave").
2. **Seis categorias com subtítulo**, como cartões de vidro que abrem subtelas:
   - **Reprodução:** anterior, fades, velocidade, pular silêncio, ao tocar da lista, fim da fila,
     parar ao remover dos recentes.
   - **Som:** EQ, normalização, prevenção de clipping, mono.
   - **Fone e carro:** retomar com fio e Bluetooth, botões do fone, Android Auto.
   - **Biblioteca:** abas, ordenação, pastas, filtros, separadores, reescanear.
   - **Aparência:** tema, preto puro, efeitos, desfoque, informações técnicas, tela ligada, reduzir
     movimento.
   - **Dados e privacidade:** busca online, Wi-Fi, letras, backup, histórico, bateria e "Sobre".
3. **Atalhos no player** para o que se muda durante a música (velocidade, timer, EQ e letras), sem
   duplicar a lógica.
4. **Cada item com uma frase de efeito e custo**, no estilo das `Note` que o Musisol já usa.
5. **Seção "Avançado" recolhida** para atraso do visualizador, pre-amp, separadores e logs.

---

## Fontes

- Auxio, README: https://github.com/OxygenCobalt/Auxio
- Auxio, strings de ajustes: https://raw.githubusercontent.com/OxygenCobalt/Auxio/dev/app/src/main/res/values/strings.xml
- Retro Music, strings de ajustes: https://raw.githubusercontent.com/RetroMusicPlayer/RetroMusicPlayer/dev/app/src/main/res/values/strings.xml
- Gramophone, strings de ajustes: https://raw.githubusercontent.com/FoedusProgramme/Gramophone/beta/app/src/main/res/values/strings.xml
- Metro (fork do Retro): https://apt.izzysoft.de/fdroid/index/apk/io.github.muntashirakon.Music?repo=main , https://alternativeto.net/software/metro--a-music-player-for-android/about
- Musicolet, site oficial: https://krosbits.in/musicolet/
- BlackPlayer, FAQ: https://blackplayerapp.appspot.com/Faq.html
- BlackPlayer, comparativos: https://guidingtechac.pages.dev/posts/blackplayer-vs-gonemad-comparing-two-great-android-music-players , https://www.sourceforge.net/software/product/BlackPlayer-EX
- Poweramp, truques e ajustes: https://www.guidingtech.com/best-poweramp-settings-tricks/
- Poweramp, ReplayGain: https://forum.powerampapp.com/topic/24553-replay-gain/
- Poweramp, fila e aleatório: https://forum.powerampapp.com/topic/17435-req-loop-queue/ , https://forum.powerampapp.com/topic/27970-shuffle-options , https://forum.powerampapp.com/topic/27818-poweramp-shuffle-settings-always-resets
- Poweramp, changelogs (DVC, resampler, dither, seekbar): https://www.apkmirror.com/apk/max-mp/poweramp/poweramp-v3-build-816-play-release/
- Poweramp, críticas à complexidade: https://freedom251.com/poweramp-for-android-review/ , https://thenextweb.com/news/poweramp-for-android-brings-a-new-sound-engine-and-visualizations-to-delight-audiophiles , https://forum.powerampapp.com/topic/8837-sumeets-wish-list/ , https://forum.powerampapp.com/topic/24662-initial-user-feedback-related-to-the-interface/
- Samsung Music: https://www.samsung.com/uk/support/mobile-devices/samsung-music-app/ , https://www.manualsdir.com/manuals/421520/samsung-sm-s975lzkatfn.html?page=249 , https://us.community.samsung.com/t5/A-Series-Other-Mobile/Adapt-Sounds-Settings/td-p/3457726
- Apple Music: https://support.apple.com/guide/music/musdf855a1b/mac , https://support.apple.com/guide/iphone/listen-to-dolby-atmos-music-iphac459a29e/ios , https://methodshop.com/best-apple-music-settings-iphone-mac/
- Xiaomi Música: https://www.manualsdir.com/manuals/849973/xiaomi-miui-14.html?page=120 , https://www.techbone.de/xiaomi/smartphone/audio-in-musik-app-dateien-filtern?from=poco-m2
- Pi Music Player: https://www.manula.com/manuals/100pi-labs/pi-music-player/1/en/topic/5-0-settings , https://www.manula.com/manuals/100pi-labs/pi-music-player/1/en/topic/equalizer , https://androidguys.com/reviews/pi-music-player-its-all-the-small-things-that-matter-review/
- Oto Music: https://alternativeto.net/software/oto-music/about , https://www.apkmirror.com/apk/piyush-m/oto-music/oto-music-3-8-6-release/ , https://www.producthunt.com/products/oto-music/reviews
- Botões de fone (referência de 1, 2 e 3 cliques): https://docs.symfonium.app/wiki/settings/settings-playback-headset-buttons/ , https://podcastaddict.com/faq/650
