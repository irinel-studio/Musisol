# Musisol: ajustes técnicos e de usuário avançado

Pesquisa B do redesenho. Para cada opção: **o que é**, **valor padrão recomendado**, **API exata**
(conferida no código do `androidx/media` na tag `1.11.1`, a versão do `libs.versions.toml`, ou em
developer.android.com), **riscos/limitações** e **esforço**. Nenhum código foi alterado.

> Estado atual relevante (lido em `PlaybackService.kt`, `AudioLevels.kt`, `AppSettings.kt`):
> `ExoPlayer.Builder(this, LevelsRenderersFactory(this))` com `setAudioAttributes(music, true)`,
> `setHandleAudioBecomingNoisy(true)` e `WAKE_MODE_LOCAL`. O `LevelsRenderersFactory` sobrescreve
> `buildAudioSink` e põe o `LevelsProcessor` (visualizador) em `DefaultAudioSink.Builder.setAudioProcessors`.
> O fade atual escreve direto em `player.volume` (e volta para `1f`). A contagem de reprodução é feita em
> `onMediaItemTransition`, ou seja, conta também músicas puladas.

---

## 0. Descoberta que condiciona várias opções: o caminho do áudio no `DefaultAudioSink` 1.11.1

Trecho de `DefaultAudioSink.configure()` (1.11.1):

```java
pipelineProcessors.addAll(availableAudioProcessors);          // trimming + channelMapping
if (shouldUseFloatOutput(inputFormat.pcmEncoding)) {
  pipelineProcessors.add(toFloatPcmAudioProcessor);           // SÓ conversão para float
} else {
  pipelineProcessors.add(toInt16PcmAudioProcessor);
  pipelineProcessors.add(audioProcessorChain.getAudioProcessors()); // nossos + SilenceSkipping + Sonic
}
...
} else {
  // Audio processing is not supported in offload or passthrough mode.
```

- `shouldUseFloatOutput(enc) = enableFloatOutput && Util.isEncodingHighResolutionPcm(enc)`.
- `MediaCodecAudioRenderer.getMediaFormat()` pede `KEY_PCM_ENCODING = ENCODING_PCM_FLOAT` ao decodificador
  sempre que o sink aceita float diretamente (API 24+). Ou seja, **com saída float ligada, praticamente
  toda faixa (MP3, AAC, FLAC) chega como float e pula a cadeia inteira**: o `LevelsProcessor` (ondas e
  capa pulsando), o `SilenceSkippingAudioProcessor` e o `SonicAudioProcessor` (velocidade/tom), além de
  qualquer processador de ReplayGain, mono ou balanço que formos criar.
- `DefaultAudioProcessorChain` = processadores do app **antes** de `SilenceSkippingAudioProcessor` e
  `SonicAudioProcessor`. Todo processador novo deve entrar no mesmo array que o `LevelsProcessor`.
- Em **offload** (formato não-PCM entregue ao hardware) não roda nenhum processador. A página de bateria do
  Media3 confirma que offload "limits the ability to apply audio effects, like speed changes and silence
  skipping".
- Nossos processadores recebem sempre PCM 16 bits (vêm depois do `ToInt16PcmAudioProcessor`), o que é
  coerente com o `LevelsProcessor`, que hoje recusa qualquer outra codificação.

Consequência: **saída float/hi-res e offload são mutuamente exclusivos com visualizador, ReplayGain por
processador, mono/balanço, pular silêncio e velocidade.** Se forem oferecidos, devem ser opções
"Avançado" com aviso claro.

---

## 1. Som

### 1.1 ReplayGain (faixa/álbum, pré-amplificação, evitar clipping)

| Campo | Conteúdo |
|---|---|
| O que é | Normaliza o volume percebido usando ganhos gravados nas tags (`REPLAYGAIN_TRACK_GAIN`, `REPLAYGAIN_ALBUM_GAIN`, `*_PEAK`). Modo **Faixa** iguala todas as músicas; **Álbum** preserva a dinâmica entre faixas do mesmo álbum; **Automático** usa Álbum quando a fila é um álbum em ordem e Faixa no aleatório. |
| Padrão recomendado | Desligado na primeira versão (sem tags, não faz nada). Ao ligar: modo **Automático**, pré-amplificação **0 dB** para faixas com tag, **-6 dB** para faixas sem tag (opcional), **Evitar clipping ligado**. |
| Leitura das tags | **TagLib (`io.github.kyant0:taglib` 1.0.6, já no projeto):** `TagLib.getMetadata(fd, readPictures = false)?.propertyMap` (tipo `PropertyMap`, `HashMap<String, Array<String>>`) ou `TagLib.getMetadataPropertyValues(fd, "REPLAYGAIN_TRACK_GAIN")`. O TagLib normaliza `TXXX:REPLAYGAIN_*` (ID3v2), comentários Vorbis (FLAC/Ogg) e átomos livres `----:com.apple.iTunes:replaygain_*` (MP4) para chaves de propriedade; comparar sem diferenciar maiúsculas. Valor vem como texto `"-7.32 dB"`: extrair o número com regex. Opus: ler também `R128_TRACK_GAIN`/`R128_ALBUM_GAIN` (inteiro Q7.8 em 1/256 dB, referência -23 LUFS; somar +5 dB para equivaler a RG). Fazer na varredura e guardar em `library.db` (é cache, pode mudar sem Migration). **Alternativa sem I/O extra:** em `Player.Listener.onTracksChanged`, ler `Format.metadata` da faixa de áudio: entradas `TextInformationFrame` (id `TXXX`, `description`), `VorbisComment` (`key`/`value`) e, para MP3 com cabeçalho LAME, o Media3 1.11 já analisa o ReplayGain do Xing/Info (`Mp3InfoReplayGain`). |
| Aplicação | **Opção A (simples):** ganho linear `g = 10^((gain + preamp)/20)`, limitado por `1/peak` se "evitar clipping"; aplicar em `Player.setVolume(g * fade)` em `onMediaItemTransition`. `setVolume` só aceita 0..1, então **só atenua** (ganho positivo vira 1.0). **Opção B (completa):** um `BaseAudioProcessor` próprio (`GainProcessor`) no mesmo array do `LevelsProcessor` em `DefaultAudioSink.Builder.setAudioProcessors(...)`, multiplicando amostras 16 bits com saturação (ou limitador suave) e permitindo ganho positivo. |
| Riscos/limitações | (1) **Conflito com o fade atual**, que faz `player.volume = 1f`: o volume final precisa ser `rgGain * fadeGain` num único lugar. (2) Com gapless, `onMediaItemTransition` chega quando a nova faixa já começa a tocar; a troca de volume pode ficar alguns ms fora do limite (inaudível na maioria dos casos). No processador, o ganho precisa trocar exatamente no limite da faixa; `onFlush(StreamMetadata)` traz `timeline`/`periodUid`, mas só em flush, não na transição gapless. Por isso a Opção A é o caminho de partida. (3) Opção B some com saída float e offload (seção 0). (4) Muitas bibliotecas não têm tags: calcular RG no aparelho (EBU R128) é caro e foge do escopo. |
| Esforço | A: **fácil/médio** (leitura na varredura + volume). B: **médio**. |

### 1.2 Normalização de volume sem tags

| Campo | Conteúdo |
|---|---|
| O que é | Igualar volume mesmo sem ReplayGain. |
| Padrão | Não oferecer como opção separada; usar ReplayGain + "pré-amplificação para faixas sem tag". |
| API | `android.media.audiofx.LoudnessEnhancer(audioSessionId)` com `setTargetGain(mB)` (só aumenta, ganho fixo, não analisa). `android.media.audiofx.DynamicsProcessing` (API 28+) permite limitador/compressor por canal no `audioSessionId` (`player.audioSessionId`, já usado pelo equalizador). Media3 1.11 também configura automaticamente metadados de loudness CTA-2075 no codec quando presentes (notas de versão). |
| Riscos | Efeitos `audiofx` dependem do fabricante (mesmo risco do equalizador, já listado no SPEC); compressor muda o som; `DynamicsProcessing` mal ajustado causa "bombeamento". |
| Esforço | **médio**; valor baixo. |

### 1.3 Velocidade e tom

| Campo | Conteúdo |
|---|---|
| O que é | Tocar mais rápido/lento (0,5×–2×) e, separado, ajustar o tom (semitons). |
| Padrão | 1,0× e tom 1,0; **não persistir entre músicas** por padrão (música), com opção "lembrar". |
| API | `player.setPlaybackParameters(PlaybackParameters(speed, pitch))` ou `player.setPlaybackSpeed(speed)`; `PlaybackParameters.withSpeed()/withPitch()`. Tom em semitons: `pitch = 2^(n/12)`. Processado pelo `SonicAudioProcessor` dentro de `DefaultAudioProcessorChain`. Botões prontos para notificação: `CommandButton.ICON_PLAYBACK_SPEED_0_5 … _2_0` com `setPlayerCommand(Player.COMMAND_SET_SPEED_AND_PITCH, speed)`. |
| Riscos | Não funciona em offload nem com saída float (Sonic fica fora da cadeia; com `setEnableAudioOutputPlaybackParameters(true)` a velocidade passa para o `AudioTrack`, mas o tom fica atrelado). O `LevelsProcessor` fica **antes** do Sonic: a análise vê o áudio em velocidade original e o tempo do visualizador desalinha quando a velocidade ≠ 1. Corrigir movendo o processador para depois (cadeia própria com `setAudioProcessorChain`) ou escalando o tempo pela velocidade. |
| Esforço | **fácil** (UI + 1 chamada); **médio** se for corrigir o visualizador. |

### 1.4 Pular silêncio

| Campo | Conteúdo |
|---|---|
| O que é | Remove trechos silenciosos (útil para audiolivro/podcast, ruim para música com pausas). |
| Padrão | Desligado. |
| API | `ExoPlayer.setSkipSilenceEnabled(boolean)` / `ExoPlayer.Builder.setSkipSilenceEnabled` (`@UnstableApi`). Implementado pelo `SilenceSkippingAudioProcessor` (com rampa de volume desde o Media3 1.2). `Player.Listener.onSkipSilenceEnabledChanged`. |
| Riscos | Quebra gapless/álbuns conceituais e transições do fade; não roda com float/offload; a posição exibida avança "aos saltos". |
| Esforço | **fácil**. |

### 1.5 Gapless

| Campo | Conteúdo |
|---|---|
| O que é | Sem pausa entre faixas contíguas (álbuns ao vivo, mixados). |
| Padrão | Sempre ligado, sem opção (já funciona). |
| API | Automático no ExoPlayer: `TrimmingAudioProcessor` usa `Format.encoderDelay/encoderPadding` (LAME/Xing em MP3, `iTunSMPB` em AAC/M4A); Media3 1.11 usa durações gapless do cabeçalho Xing/Info. Em offload, exige `AudioOffloadPreferences.Builder.setIsGaplessSupportRequired(true)`. |
| Riscos | MP3 sem cabeçalho LAME tem pequenos vãos (limitação do arquivo). Notas do 1.11.x corrigem travamentos de gapless em offload: mais um motivo para manter offload desligado por padrão. |
| Esforço | Nenhum. |

### 1.6 Crossfade x fade

| Campo | Conteúdo |
|---|---|
| O que é | **Fade** (atual): volume desce no fim e sobe no começo, sem sobreposição. **Crossfade**: as duas faixas tocam ao mesmo tempo durante N s. |
| Padrão | Fade desligado (0 s) como hoje; manter fade de 2–8 s. **Nunca** aplicar em faixas consecutivas do mesmo álbum quando "gapless" importa (sugestão: opção "Não aplicar dentro do mesmo álbum", padrão ligada). |
| API | Fade: `Player.setVolume` (atual). Crossfade real **não existe no ExoPlayer**: exige dois `ExoPlayer` com o mesmo `audioSessionId` (ou dois sinks) alternando, com a fila espelhada e a `MediaSession` apontando para um `ForwardingSimpleBasePlayer` que esconde a troca; ou um `AudioProcessor` que mistura dois fluxos (o Media3 tem `DefaultAudioMixer` no módulo de transformação, não ligado ao player). |
| Riscos | Crossfade com dois players: dobra decodificação e bateria, complica sessão, notificação, equalizador (`audioSessionId`), visualizador e retomada; muitos bugs relatados em apps que tentaram. O fade atual também precisa respeitar o ReplayGain (1.1). |
| Esforço | Fade: feito. Crossfade: **difícil**. |

### 1.7 Áudio mono e balanço L/R

| Campo | Conteúdo |
|---|---|
| O que é | Misturar os canais em mono (um fone só, deficiência auditiva) e deslocar o balanço. |
| Padrão | Mono desligado, balanço centro. Antes de criar, verificar o ajuste de acessibilidade do sistema (Android já tem "Áudio mono" e "Balanço do áudio" em Acessibilidade); talvez bastar um atalho. |
| API | `androidx.media3.common.audio.ChannelMixingAudioProcessor` (`@UnstableApi`) + `putChannelMixingMatrix(ChannelMixingMatrix(2, 2, floatArrayOf(.5f,.5f,.5f,.5f)))` para mono; balanço com coeficientes `(l,0,0,r)`. `ChannelMixingMatrix.createForConstantGain/createForConstantPower(in, out)`. Atalho para o ajuste do sistema: `Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)`. |
| Riscos | A matriz é lida só no `configure()`: mudar ao vivo só vale após flush/troca de faixa. Para resposta imediata, escrever um processador próprio com coeficiente `@Volatile`. Sem efeito com float/offload. Lançar `UnhandledAudioFormatException` se não houver matriz para 1 canal: registrar matrizes para 1 e 2 canais. |
| Esforço | **médio**. |

### 1.8 Saída float / alta resolução e offload

| Campo | Conteúdo |
|---|---|
| O que é | **Float**: manter 24/32 bits até o `AudioTrack` em vez de reduzir a 16 bits. **Offload**: mandar o áudio comprimido ao DSP e deixar a CPU dormir com a tela apagada (economia de bateria). |
| Padrão | **Ambos desligados.** Oferecer em "Avançado" com aviso: "Desativa ondas, velocidade, pular silêncio e ReplayGain avançado". |
| API | Float: `DefaultRenderersFactory.setEnableAudioFloatOutput(true)` (ou `DefaultAudioSink.Builder.setEnableFloatOutput`, já repassado em `LevelsRenderersFactory.buildAudioSink`). Velocidade no AudioTrack: `DefaultRenderersFactory.setEnableAudioOutputPlaybackParameters(true)`. Offload: `player.trackSelectionParameters = …buildUpon().setAudioOffloadPreferences(AudioOffloadPreferences.Builder().setAudioOffloadMode(AUDIO_OFFLOAD_MODE_ENABLED).setIsGaplessSupportRequired(true).setIsSpeedChangeSupportRequired(false).build())`. Saber se está ativo: `ExoPlayer.AudioOffloadListener.onOffloadedPlayback(isOffloadedPlayback)` via `ExoPlayer.addAudioOffloadListener`. Bit-perfect/USB DAC (API 34+): `AudioManager.setPreferredMixerAttributes` com `AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT` (exige `AudioDeviceInfo` USB). |
| Riscos | Ver seção 0: float leva quase todas as faixas para fora da cadeia de processadores (o codec passa a entregar float), então o visualizador para silenciosamente. Offload: suporte varia por aparelho/formato, equalizador `audiofx` pode deixar de valer, e o Media3 1.11.x ainda corrige travamentos de offload em gapless. Ganho audível de float é nulo para MP3/AAC e mínimo para FLAC 24 bits no caminho padrão do Android (o mixer reamostra). Possível solução híbrida: ligar offload só com a tela apagada e o app em segundo plano (quando o visualizador já está parado), trocando `trackSelectionParameters` em `onStop`/`ACTION_SCREEN_OFF`; a troca causa reconfiguração do áudio (pequeno corte). |
| Esforço | Float: **fácil** de ligar, **difícil** de fazer conviver. Offload híbrido: **médio** + testes no POCO. |

### 1.9 Equalizador (já existe) — só observação

`android.media.audiofx.Equalizer` no `audioSessionId`. Considerar acrescentar pré-amplificação/limitador via
`DynamicsProcessing` (API 28+) para evitar clipping quando bandas sobem. Esforço **médio**.

---

## 2. Foco de áudio, chamadas e notificações

### 2.1 Abaixar x pausar em notificações (duck)

| Campo | Conteúdo |
|---|---|
| O que é | Quando chega notificação/navegação por voz: abaixar o volume (duck) ou pausar. |
| Padrão | **Abaixar** (comportamento atual). |
| API | Com `setAudioAttributes(attrs, handleAudioFocus = true)` o `AudioFocusManager` (1.11 em `androidx.media3.common.audio`) só pausa no duck se `contentType == C.AUDIO_CONTENT_TYPE_SPEECH` (`setWillPauseWhenDucked`); para música o sistema faz o "automatic ducking" sozinho (Android 8+) e, se o callback chegar, o Media3 aplica `VOLUME_MULTIPLIER_DUCK = 0.2`. Para oferecer "Pausar", trocar ao vivo para `AudioAttributes.Builder().setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)` com `player.setAudioAttributes(attrs, true)`. |
| Riscos | Conteúdo "fala" também desliga o fade-out do Android 12 e muda a forma como Auto/Assistente tratam o app. Opção de valor baixo. |
| Esforço | **fácil**, prioridade baixa. |

### 2.2 Retomar depois de chamada / interrupção curta

| Campo | Conteúdo |
|---|---|
| O que é | Voltar a tocar sozinho quando a chamada ou o áudio temporário de outro app termina. |
| Padrão | Ligado (já é o comportamento do ExoPlayer). |
| API | `AUDIOFOCUS_LOSS_TRANSIENT` → `PLAYER_COMMAND_WAIT_FOR_CALLBACK` (`getPlaybackSuppressionReason() == PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS`) e, no `AUDIOFOCUS_GAIN`, `PLAY_WHEN_READY`. Para a opção "não retomar", ouvir `onPlaybackSuppressionReasonChanged` e chamar `pause()` ao entrar em suspensão transitória. |
| Riscos | Se a suspensão durar muito (ex.: chamada de 1 h), retomar pode surpreender; sugerir "Retomar só se a interrupção durar menos de N min" (padrão 5 min) com timestamp no listener. |
| Esforço | **fácil**. |

### 2.3 "Não pausar quando outro app tocar" (mixar)

| Campo | Conteúdo |
|---|---|
| O que é | Continuar tocando junto com outro app (ex.: vídeo sem som, jogo). |
| Padrão | Desligado. |
| API | Única forma: `setAudioAttributes(attrs, handleAudioFocus = false)` (não pedir foco). Ignorar `AUDIOFOCUS_LOSS` mantendo o foco **não funciona no Android 12+**: o sistema faz fade-out do app e o mantém mudo "until the app requests audio focus again" (doc de foco de áudio). |
| Riscos | Sem foco, o Android **não silencia o app em chamadas recebidas** (o recurso exige foco), não há ducking automático, e a pausa ao tirar o fone continua (é `ACTION_AUDIO_BECOMING_NOISY`, independente). Muita reclamação potencial. |
| Esforço | Fácil tecnicamente; **não vale a pena** (ver lista final). |

---

## 3. Fones, Bluetooth e botões

### 3.1 Pausar ao desconectar (já existe)

`ExoPlayer.Builder.setHandleAudioBecomingNoisy(true)`. Manter fixo. Pode-se somar
`setSuppressPlaybackOnUnsuitableOutput(true)` (`@UnstableApi`), mas o efeito é voltado a Wear OS.

### 3.2 Tocar ao conectar fone / retomar ao reconectar

| Campo | Conteúdo |
|---|---|
| O que é | Ao conectar fone com fio ou Bluetooth, começar a tocar (ou só retomar se a pausa foi causada pela desconexão). |
| Padrão | **"Retomar se pausou ao desconectar" ligado com janela de 10 min**; "Tocar sempre ao conectar" desligado. |
| API | `AudioManager.registerAudioDeviceCallback(AudioDeviceCallback, handler)`; em `onAudioDevicesAdded` filtrar `AudioDeviceInfo.type` ∈ {`TYPE_BLUETOOTH_A2DP`, `TYPE_BLE_HEADSET`, `TYPE_WIRED_HEADSET`, `TYPE_WIRED_HEADPHONES`, `TYPE_USB_HEADSET`} e `isSink`. Registrar no `PlaybackService` enquanto ele existe. Marcar a causa da pausa em `onPlayWhenReadyChanged(…, PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY)`. |
| Riscos | Só funciona com o serviço vivo. Com o app morto, `BluetoothDevice.ACTION_ACL_CONNECTED` num receiver do manifesto exige `BLUETOOTH_CONNECT` (API 31+) e **iniciar serviço em primeiro plano a partir de segundo plano é bloqueado** no Android 12+ (`ForegroundServiceStartNotAllowedException`). Para o caso "app morto", o caminho oficial é o botão play do fone → `MediaSession.Callback.onPlaybackResumption` (já implementado). HyperOS pode matar o serviço pausado. Atraso do A2DP: o roteamento leva ~1–2 s, então dar `play()` com pequeno atraso. |
| Esforço | **médio**. |

### 3.3 Duplo/triplo toque e toque longo no botão do fone

| Campo | Conteúdo |
|---|---|
| O que é | Mapear 2×/3× toque e pressão longa do botão único (fones com fio e alguns BT) para próxima/anterior/favoritar. |
| Padrão | 1× play/pausa, 2× próxima (já é o padrão do Media3), 3× anterior, longo: nada. |
| API | O Media3 1.11 já detecta duplo toque em `KEYCODE_MEDIA_PLAY_PAUSE`/`KEYCODE_HEADSETHOOK` vindos de fora e converte em `KEYCODE_MEDIA_NEXT` (`MediaSessionImpl.onMediaButtonEvent`, só em celular, só controlador legado e `repeatCount == 0`). Para personalizar, sobrescrever `MediaSession.Callback.onMediaButtonEvent(session, controllerInfo, intent)` (`@UnstableApi`), ler `intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)` e contar toques com `Handler.postDelayed` (~350 ms); retornar `true` para consumir. Toque longo: `KeyEvent.repeatCount > 0`/`isLongPress` no `ACTION_DOWN` (o Media3 ignora repetições). |
| Riscos | Muitos fones BT enviam `MEDIA_NEXT`/`PREVIOUS` prontos e não passam por aqui; toque longo costuma ser capturado pelo fone/assistente (Gemini). Tratar `ACTION_UP` também (retornar `true`), senão o padrão age duas vezes. |
| Esforço | **médio**. |

### 3.4 Botões da notificação e da tela de bloqueio

| Campo | Conteúdo |
|---|---|
| O que é | Escolher quais botões extras aparecem (favoritar, aleatório, repetir, ±10 s, velocidade). |
| Padrão | Anterior / Play / Próxima + **Favoritar** (atual) + **Aleatório** no overflow. Para audiolivro/faixas longas: −10 s/+30 s nos slots de navegação. |
| API | `MediaSession.setMediaButtonPreferences(List<CommandButton>)` (já usado). `CommandButton.Builder(icon).setPlayerCommand(...)` ou `.setSessionCommand(...)`, `.setSlots(CommandButton.SLOT_BACK / SLOT_FORWARD / SLOT_OVERFLOW / SLOT_BACK_SECONDARY / SLOT_FORWARD_SECONDARY / SLOT_CENTRAL)`. Ícones: `ICON_SHUFFLE_ON/OFF`, `ICON_REPEAT_ALL/ONE/OFF`, `ICON_HEART_FILLED/UNFILLED`, `ICON_SKIP_BACK_10`, `ICON_SKIP_FORWARD_30`, `ICON_PLAYBACK_SPEED_*`. Comandos: `Player.COMMAND_SET_SHUFFLE_MODE`, `COMMAND_SET_REPEAT_MODE` (com parâmetro), `COMMAND_SEEK_BACK/FORWARD`. Para pré-visualizar a resolução: `CommandButton.DisplayConstraints`. |
| Riscos | Cada controlador (System UI, Auto, Wear) decide quantos mostra; a UI do Android 13+ mostra ~2 extras. Botões que trocam estado (aleatório/repetir) precisam ser republicados em `onShuffleModeEnabledChanged`/`onRepeatModeChanged`. |
| Esforço | **fácil**. |

---

## 4. Navegação dentro da faixa

### 4.1 Passo de voltar/avançar

| Campo | Conteúdo |
|---|---|
| Padrão | Voltar **10 s**, avançar **30 s** (defaults do Media3 são 5 s/15 s: `C.DEFAULT_SEEK_BACK_INCREMENT_MS = 5_000`, `DEFAULT_SEEK_FORWARD_INCREMENT_MS = 15_000`). Opções 5/10/15/30 s. |
| API | `ExoPlayer.setSeekBackIncrementMs(long)` / `setSeekForwardIncrementMs(long)` (também no Builder); `player.seekBack()`/`seekForward()`. Fica refletido nos ícones `ICON_SKIP_BACK_10` etc. |
| Riscos | Nenhum relevante. |
| Esforço | **fácil**. |

### 4.2 "Anterior" reinicia a faixa depois de N segundos

| Campo | Conteúdo |
|---|---|
| Padrão | **3 s** (`C.DEFAULT_MAX_SEEK_TO_PREVIOUS_POSITION_MS = 3_000`); opções 0 (sempre vai para a anterior), 3, 5, 10 s. |
| API | `ExoPlayer.setMaxSeekToPreviousPositionMs(long)` (`@UnstableApi`); o `NowPlayingScreen` já chama `seekToPrevious()`, que respeita o valor. |
| Riscos | Nenhum. |
| Esforço | **fácil**. |

### 4.3 Lembrar posição em faixas longas / audiolivros

| Campo | Conteúdo |
|---|---|
| O que é | Ao voltar a uma faixa longa (≥ 20 min, ou gênero "Audiobook/Podcast", ou pasta marcada), continuar de onde parou; opcionalmente voltar 5 s ao retomar. |
| Padrão | Ligado para faixas **≥ 20 min**; recuo de 5 s; esquecer a posição quando faltar < 1 % ou < 30 s. |
| API | Gravar `trackId → positionMs` em `user.db` (tabela nova, **exige subir versão e Migration**) em `onIsPlayingChanged(false)`, `onMediaItemTransition` e periodicamente (o `ResumeStore` só guarda a posição da fila atual). Ao tocar: `MediaItem.Builder()…` + `player.setMediaItems(items, startIndex, startPositionMs)` ou `seekTo(index, pos)` em `onMediaItemTransition`. Marcar como audiolivro: `MediaMetadata.Builder.setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER)`. |
| Riscos | Seek no início da faixa durante gapless quebra a continuidade (aplicar só quando a faixa não foi alcançada por transição automática, `MEDIA_ITEM_TRANSITION_REASON_AUTO`). |
| Esforço | **médio**. |

---

## 5. Gestos e estatísticas

### 5.1 Chacoalhar para pular

| Campo | Conteúdo |
|---|---|
| Padrão | Desligado; sensibilidade média; só com a música tocando. |
| API | `SensorManager.registerListener(listener, getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SENSOR_DELAY_UI)` no `PlaybackService` entre `onIsPlayingChanged(true/false)`; detectar pico de `sqrt(x²+y²+z²) - g` acima do limiar 2× em 500 ms; `seekToNext()` + `VibrationEffect.createPredefined(EFFECT_CLICK)`. Sem permissão. |
| Riscos | Gasto de bateria contínuo; falsos positivos correndo/na bolsa; alguns aparelhos agrupam/adiam sensores com a tela apagada (HyperOS). |
| Esforço | **médio**. |

### 5.2 Estatísticas locais (sem scrobbling)

| Campo | Conteúdo |
|---|---|
| O que é | Mais tocadas, tempo ouvido, puladas, artistas do mês, sem enviar nada. |
| Padrão | Ligado; contar reprodução só após **50 % ou 4 min** (regra usual de scrobble); contar "pulada" se < 30 s. |
| API | Hoje `countPlay` roda em `onMediaItemTransition` e **conta até faixas puladas**. Corrigir: acumular tempo ouvido por faixa (tempo de relógio entre `onIsPlayingChanged`), avaliar em `onMediaItemTransition`/`onPositionDiscontinuity`. Nova tabela de eventos (`trackId`, `startedAt`, `listenedMs`, `skipped`) em `user.db` (**Migration**). Agregações com consultas Room. |
| Riscos | Crescimento do banco (≈ 50 B/evento; 10 mil eventos/ano é irrelevante). Migrar `PlayStat` sem perder contagens. |
| Esforço | **médio**. |

---

## 6. Dados e biblioteca

### 6.1 Backup e restauração (playlists, favoritas, contagens, correções, ajustes)

| Campo | Conteúdo |
|---|---|
| Padrão | Manual ("Exportar"/"Importar"), arquivo único `.json` (ou `.zip` com `.m3u` + `user.json` + `settings.json`). |
| API | `ActivityResultContracts.CreateDocument("application/json")` / `OpenDocument()` (SAF, sem permissão). Serializar com `kotlinx.serialization`. Identificar faixas por **caminho relativo + nome + duração**, não pelo `_ID` do MediaStore (que muda em outro aparelho/reindexação). Backup automático do Android: `android:fullBackupContent`/`android:dataExtractionRules` (API 31+) incluindo `user.db` e DataStore, excluindo `library.db` e capas. |
| Riscos | Restaurar por cima do `user.db` aberto: fechar o Room ou importar por inserção. Versão do formato no arquivo. |
| Esforço | **médio**. |

### 6.2 Varredura da biblioteca

| Campo | Conteúdo |
|---|---|
| O que é | Ignorar curtos (já existe), incluir/excluir pastas (excluir já existe), reconhecer arquivos novos sozinho. |
| Padrão | Ignorar < 30 s; ocultar pastas de voz; **atualizar automaticamente ligado**. |
| API | Com o app aberto/serviço vivo: `contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)` com *debounce* de 2–5 s. Varredura incremental (API 30+): `MediaStore.getVersion(context)` + `MediaStore.getGeneration(context, MediaStore.VOLUME_EXTERNAL)` e consulta com `MediaStore.MediaColumns.GENERATION_MODIFIED > última`. Com o app fechado: `WorkManager` com `Constraints.Builder().addContentUriTrigger(uri, true)` (dispara uma vez por registro; reagendar). "Incluir só estas pastas": filtro por `RELATIVE_PATH LIKE ?`. Arquivos que o MediaStore ainda não viu: `MediaScannerConnection.scanFile(context, paths, null, callback)` (só para caminhos acessíveis). Opção "incluir não-música": remover o filtro `IS_MUSIC != 0` (hoje fixo) e usar `IS_AUDIOBOOK`/`IS_PODCAST`. |
| Riscos | `onChange` dispara em rajadas (cada arquivo copiado): sempre usar *debounce*. Se `getVersion` mudar, refazer a varredura completa. Gravar nas tags dispara o observador do próprio app: ignorar mudanças originadas por nós. |
| Esforço | Observador: **fácil**. Incremental por geração: **médio**. |

### 6.3 Ordenação por lista e grade x lista

| Campo | Conteúdo |
|---|---|
| Padrão | Músicas: título A–Z; Álbuns: artista do álbum + ano; Artistas: nome; Recentes: data de adição desc.; ordem lembrada **por tela**. Álbuns e Artistas em **grade**, o resto em lista; tamanho da grade 2/3 colunas. |
| API | DataStore com chave por tela (`sort_<tela>`, `layout_<tela>`); ordenação na função pura `Library.kt` (testável), com `Collator.getInstance(Locale("pt","BR"))` e ignorando artigos opcionais ("The", "O/A"). Campos extras disponíveis no MediaStore: `DATE_ADDED`, `YEAR`, `TRACK` (disco×1000+faixa), `DURATION`, `ALBUM_ARTIST` (API 30+), `NUM_TRACKS`. Compose: `LazyVerticalGrid(GridCells.Adaptive(160.dp))` x `LazyColumn`, mesmas `key`s para animar a troca. |
| Riscos | Ordenação feita na UI em listas grandes: manter em `Dispatchers.Default` no ViewModel. |
| Esforço | **fácil/médio**. |

---

## 7. Acessibilidade

| Opção | Padrão | API | Riscos | Esforço |
|---|---|---|---|---|
| Texto maior | Seguir a escala do sistema (não travar `sp`) | Usar só `sp` em `MaterialTheme.typography`; testar `fontScale` 2.0 (Android 14 escala não linear). Opcional: escala própria multiplicando `LocalDensity` (`Density(density, fontScale * fator)`). | Vidro/pílulas com altura fixa cortam texto; usar `heightIn(min=…)`. | médio |
| Reduzir movimento | Seguir o sistema e oferecer opção "Reduzir animações" (padrão: automático) | Ler `Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f` (o Android não tem API "reduce motion" própria; "Remover animações" da acessibilidade zera essa escala); quando ligado: `Effects.Off`, sol AGSL estático, molas trocadas por `snap()`/`tween(0)` via `Motion3`. | Já existe `Effects` (Desligado/Sutil/Intenso): integrar em vez de duplicar. | fácil |
| Leitor de tela | Sempre | `Modifier.semantics { contentDescription; stateDescription }`, `role = Role.Button` no `pressable`, `customActions` na fila (mover/remover sem arrastar), `liveRegion` para "Tocando agora". | O `pressable` sem ripple pode perder semântica de clique: conferir com TalkBack. | médio |
| Alto contraste sobre vidro | Ligado automaticamente se "Texto de alto contraste" do sistema | Fundo `frost` mais opaco; checar contraste 4.5:1 do texto sobre a capa desfocada. | Estética do liquid glass. | médio |
| Alvos de toque | Sempre ≥ 48 dp | `Modifier.minimumInteractiveComponentSize()`. | — | fácil |

---

## 8. Prioridades

### Fazer agora (alto valor, baixo risco, não briga com o visualizador)
1. **Passos de voltar/avançar** e **"Anterior" reinicia após N s** (`setSeekBack/ForwardIncrementMs`, `setMaxSeekToPreviousPositionMs`). Fácil.
2. **Botões da notificação/tela de bloqueio configuráveis** (aleatório, repetir, ±s) com `setMediaButtonPreferences` + slots. Fácil.
3. **Velocidade (e tom)** com `PlaybackParameters`, não persistente por padrão. Fácil.
4. **ReplayGain Opção A** (tags lidas na varredura via TagLib/`Format.metadata`, aplicado por `setVolume`, unificado com o fade). Médio, maior ganho de qualidade percebida.
5. **Atualização automática da biblioteca** com `ContentObserver` + *debounce*. Fácil.
6. **Corrigir a contagem de reproduções** (50 %/4 min, puladas) e base para estatísticas. Médio (Migration).
7. **Ordenação por tela e grade/lista**. Fácil/médio.
8. **Reduzir movimento** ligado ao `ANIMATOR_DURATION_SCALE` + `Effects`. Fácil.

### Depois
- Lembrar posição em faixas longas/audiolivros (Migration).
- Backup/restauração em JSON pelo SAF + regras de backup do Android.
- Retomar ao reconectar fone (serviço vivo) e duplo/triplo toque personalizado (`onMediaButtonEvent`).
- "Não retomar após interrupção longa" (> N min).
- ReplayGain Opção B (processador com ganho positivo e limitador).
- Pular silêncio (sem destaque; útil para audiolivros).
- Mono/balanço com processador próprio (ou só atalho para o ajuste do sistema).
- Varredura incremental por `GENERATION_MODIFIED`; "incluir só estas pastas".
- Offload **híbrido** só com tela apagada (testar no POCO/HyperOS antes).
- Chacoalhar para pular.

### Não vale a pena (agora)
- **Crossfade com sobreposição**: dois players, sessão e equalizador complicados; o fade atual cobre 90 % do uso.
- **Saída float/"hi-res" como opção comum**: desliga visualizador, velocidade, pular silêncio e ReplayGain por processador, com ganho audível praticamente nulo no mixer do Android. No máximo um modo "bit-perfect USB" futuro (API 34+).
- **"Não pausar quando outro app tocar"**: exige abrir mão do foco; perde o silenciamento em chamadas e o ducking.
- **Normalização sem tags por `LoudnessEnhancer`/compressor**: depende do fabricante e muda o som.
- **Tocar ao conectar com o app fechado**: bloqueado pelas regras de serviço em primeiro plano do Android 12+; o `onPlaybackResumption` já cobre o caso pelo botão play.
- **Pausar (em vez de abaixar) em notificações**: exige fingir conteúdo de fala; pouco pedido.

---

## Fontes

- Código do Media3 na tag 1.11.1 (conferido nesta pesquisa):
  - https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/audio/DefaultAudioSink.java (`configure`, `shouldUseFloatOutput`, `DefaultAudioProcessorChain`)
  - https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/audio/MediaCodecAudioRenderer.java (pedido de `KEY_PCM_ENCODING` float)
  - https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/DefaultRenderersFactory.java (`setEnableAudioFloatOutput`, `setEnableAudioOutputPlaybackParameters`)
  - https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/ExoPlayer.java (`setSkipSilenceEnabled`, `setSeekBack/ForwardIncrementMs`, `setMaxSeekToPreviousPositionMs`, `setSuppressPlaybackOnUnsuitableOutput`, `setAudioAttributes`)
  - https://github.com/androidx/media/blob/1.11.1/libraries/common/src/main/java/androidx/media3/common/C.java (defaults 5 s / 15 s / 3 s)
  - https://github.com/androidx/media/blob/1.11.1/libraries/common/src/main/java/androidx/media3/common/audio/AudioFocusManager.java (duck 0,2, pausa só para fala)
  - https://github.com/androidx/media/blob/1.11.1/libraries/common/src/main/java/androidx/media3/common/TrackSelectionParameters.java (`AudioOffloadPreferences`)
  - https://github.com/androidx/media/blob/1.11.1/libraries/common/src/main/java/androidx/media3/common/PlaybackParameters.java
  - https://github.com/androidx/media/blob/1.11.1/libraries/common/src/main/java/androidx/media3/common/audio/ChannelMixingAudioProcessor.java e `ChannelMixingMatrix.java`
  - https://github.com/androidx/media/blob/1.11.1/libraries/session/src/main/java/androidx/media3/session/MediaSessionImpl.java (duplo toque → próxima)
  - https://github.com/androidx/media/blob/1.11.1/libraries/session/src/main/java/androidx/media3/session/CommandButton.java (ícones e slots)
  - https://github.com/androidx/media/blob/1.11.1/libraries/extractor/src/main/java/androidx/media3/extractor/mp3/Mp3InfoReplayGain.java
  - https://github.com/androidx/media/blob/1.11.1/RELEASENOTES.md
- https://developer.android.com/media/optimize/audio-focus
- https://developer.android.com/media/media3/session/control-playback (media button preferences, `onMediaButtonEvent`)
- https://developer.android.com/media/media3/exoplayer/track-selection (Audio Offload)
- https://developer.android.com/media/media3/exoplayer/battery-consumption
- https://github.com/Kyant0/taglib (e `src/androidTest/kotlin/Tests.kt`: `getMetadata`, `propertyMap`, `getMetadataPropertyValues`)
- https://wiki.hydrogenaud.io/index.php?title=ReplayGain_2.0_specification (tags, pico, pré-amplificação)
- https://datatracker.ietf.org/doc/html/rfc7845#section-5.2.1 (`R128_TRACK_GAIN` no Opus)
- https://developer.android.com/reference/android/provider/MediaStore#getGeneration(android.content.Context,%20java.lang.String)
- https://developer.android.com/reference/androidx/work/Constraints.Builder#addContentUriTrigger(android.net.Uri,boolean)
- https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- https://developer.android.com/reference/android/media/AudioManager#setPreferredMixerAttributes(android.media.AudioAttributes,%20android.media.AudioDeviceInfo,%20android.media.AudioMixerAttributes)
