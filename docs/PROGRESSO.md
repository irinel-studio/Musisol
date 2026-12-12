# Progresso do redesenho (Musisol)

## Branch `liquid-glass` (guardada em 12/12/2026)
Versão 0.13.0: hora dourada editorial, Newsreader, sol no canto e sol em arco no player, desfoque só na
barra de baixo e no mini player, sem a transição compartilhada (ela fechava o app). Ajustes não foram
redesenhados. O redesenho novo acontece em outra branch. O texto abaixo é da 0.9.0.

Versão 0.9.0. Build verde no GitHub: run 48871958204 (commit ce4bbea).
Commits do redesenho: b6d7353 (integração) e ce4bbea (correção de dois imports).

## Feito
- Pesquisa de configurações e pesquisa técnica: docs/research/.
- Designers (Haiku): sistema de design, biblioteca/busca, player/painéis, ajustes e reprodução.
- Críticos (Haiku): usabilidade (corrigiu alvos de toque, estado vazio da fila) e compilação (corrigiu PlayerApp e Segmented).
- Animações (Haiku): molas, troca de ícone, transição compartilhada, entrada escalonada.
- Build no GitHub: primeira falha em awaitClose e setValue, corrigida; segunda passou.

## Deixado para depois (anotado pelos agentes)
- Ajustes: "Pausa ao tirar o fone" é informativa e pode parecer quebrada; campo de busca sem lupa.
- Equalizador: contentDescription do slider substituiria o valor; usar stateDescription.
- Ordenação de listas ainda vale só na sessão de tela (não gravada).
- Reprodução sem botões ±s (o passo vale para seekBack/seekForward).
- Visualizador não corrigido para velocidade diferente de 1.
- Crossfade de ArtBackdrop com tween(700): pode virar mola.
- Fila sem animateItem (conflita com arraste manual).
- Não testado em aparelho: tudo foi validado só por compilação e testes unitários.

## Regras que valem
- Build só no GitHub Actions. Nada de instalar ferramentas no PC.
- Chave de assinatura única, fora do repositório.
- Não mudar applicationId. Se mudar UserDatabase.kt, subir versão e escrever Migration.
- Subir versionName em app/build.gradle.kts a cada entrega.
- Responder em português do Brasil.
