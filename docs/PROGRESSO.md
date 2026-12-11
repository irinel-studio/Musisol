# Progresso do redesenho (Musisol)

Última versão publicada e verde no GitHub: 0.8.1 (commit bd09532, build 48836439322).
Nada do redesenho foi commitado ainda.

## Feito
- Pesquisa de configurações de apps de música: `docs/research/settings-competitors.md`.
- Pesquisa técnica (APIs Media3, o que fazer agora, o que não vale a pena): `docs/research/settings-tecnicas.md`.

## Interrompido
- As tentativas anteriores de designers foram paradas pelo limite de uso antes de gravar código.
  O `git status` mostrava só `docs/`, então nenhum arquivo do app foi alterado.

## Pendente, na ordem
1. Quatro designers em Haiku, cada um com arquivos separados:
   - Designer 1: sistema de design e vidro (Theme, Glass, Components, Effects, Artwork).
   - Designer 2: biblioteca, navegação e busca (PlayerApp, LibraryScreen, TrackRows, PlaylistsScreen, SearchScreen).
   - Designer 3: player e painéis (NowPlayingScreen, NowPlaying, MiniPlayer, QueueScreen, LyricsPanel, EqualizerScreen, MetadataDialogs).
   - Designer 4: configurações e opções de reprodução (SettingsScreen, LibraryViewModel, AppSettings, playback/).
2. Dois críticos ("o cara não vai gostar disso, faz de novo") e refazer o que reprovarem.
3. Dois agentes de animação.
4. Integrar, compilar localmente não é possível: commit, push, `gh run watch` e corrigir a build no GitHub.

## Regras que valem
- Build só no GitHub Actions. Nada de instalar ferramentas no PC.
- Chave de assinatura única, fora do repositório.
- Não mudar `applicationId`. Se mudar `UserDatabase.kt`, subir versão e escrever Migration.
- Subir `versionName` em `app/build.gradle.kts` a cada entrega.
- Responder em português do Brasil.
