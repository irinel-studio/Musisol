# Mundo vivo: os cinco cenários ligados por eventos

Data: 2026-12-17. Estado: **desenho para aprovar** (nada programado). Pedido do usuário: "tudo tem que ser
interligado"; coisas aleatórias e easter eggs; cada evento com começo, meio e fim; o gato derruba algo, alguém
da banda que não fica lá o tempo todo vem arrumar; tocar no gato deixa ele bravo; a sequência recomeça no fim.

## Por quê

O app deve parecer um lugar vivo, e não cinco animações soltas. Hoje cada cenário só olha o próprio relógio
(`Cena.t`); o gato segue um roteiro fixo que repete igual (`Gato.VOLTA`); nada é sorteado e uma aba não sabe da outra.

## Objetivos

- Um **mundo único** que lembra o que aconteceu, para o que o gato derruba na galeria continuar derrubado
  quando o usuário sair e voltar.
- **Eventos sorteados** com começo, meio e fim, que passam de um cenário para outro.
- **Toque** nos bichos, com reação (o gato fica bravo) e **easter eggs** escondidos.
- Mesma pixel art, mesma paleta, mesmo estilo de hoje. Nenhum estilo novo.

## Fora do escopo e o que não pode acontecer

- Nada de internet, nada gravado no aparelho (o mundo recomeça a cada abertura do app).
- O dragão **dorme sempre** (regra do projeto): ele ronca, sonha e solta moedas, mas não acorda.
- Nada pesado: continua cerca de 20 quadros por segundo, parado com o app em segundo plano ou a música pausada.
- Respeitar "Animações": **Completas** = tudo; **Poucas** = só eventos curtos e sem toque especial;
  **Nenhuma** = quadro parado, sem eventos.
- Evento nunca atrapalha a leitura da lista nem cobre botões.

## Como funciona

1. **Relógio do mundo** `T`: soma o tempo real em que há música tocando (qualquer aba). Parado, o mundo congela.
2. **Diretor**: sorteia o próximo evento a cada **30 a 60 segundos** (minha escolha; o usuário disse "39",
   entendido como uns 30 e poucos). Os eventos saem em **ordem embaralhada, como uma playlist**: nenhum repete
   até todos passarem; no fim, embaralha de novo e recomeça. Um sorteio à parte, raro, escolhe um easter egg.
3. **Evento** = lista de fases com hora e cenário: `começo → meio → fim`. Cada cenário pergunta ao mundo
   "em que fase está o evento X em `T`?" e desenha o que é dele. Como a fase vem só de `T`, trocar de aba
   mostra sempre o estado certo (a bagunça continua lá, a cadeira continua vazia), e dá para testar sem tela.
4. **Toque**: o desenho da cena recebe o ponto tocado em coordenadas do cenário (195×150). Cada bicho tem uma
   caixa de toque, com mínimo de 40 dp na tela. Um toque vira um evento de reação que o mundo encaixa na agenda.
5. **Memória das coisas** (vaso no chão, livro aberto, cadeira vazia, gato emburrado) fica num pequeno
   estado do mundo, limpo ao fim do evento que a arruma.

## Eventos propostos (para aprovar ou cortar na amostra)

Os bichos são os já existentes: gato (galeria), raposa, gato músico, sapo, coruja, urso e coelho (salão),
coruja (estudo), dragão (tesouro). O castelo é a primeira aba.

| Evento | Começo | Meio | Fim |
|---|---|---|---|
| Vaso caído | Gato, na galeria, empurra um vaso com a pata | O vaso quebra; gato foge; **uma cadeira do salão fica vazia** | Um músico (sorteado) chega, junta os cacos, volta ao lugar |
| Gato bravo (toque) | Toque: gato arrepia o pelo e mia | Fica de costas, emburrado, por ~20 s | Volta ao roteiro, se apressando; 3 toques seguidos: ele sai do cenário e volta depois |
| Coruja mensageira | Coruja do estudo sai voando com uma carta | Cruza a tela do castelo | Pousa no salão e entrega ao urso, que lê |
| Ronco do dragão | Dragão ronca e o monte de moedas treme | Uma moeda rola para fora | O gato (galeria) aparece depois para espiar a moeda |
| Ensaio improvisado | Sapo bate o pé no ritmo | Dois ou três músicos se juntam | Todos erram a nota, riem e voltam |
| Livro fugitivo | Um livro cai da pilha no estudo | A coruja desce, procura | Coloca de volta ou o gato o leva embora |
| Chuva de vela | Vela do castelo apaga com o vento | Fica escuro por um instante | Alguém a reacende |
| Estrela cadente | Passa na cena do castelo à noite | | Some; quem estiver olhando pode tocar e ela "dá" um brilho |

**Easter eggs** (raros ou por toque, escondidos de propósito): tocar na lua 5 vezes (a coruja faz uma careta);
o gato dormindo no teclado do salão; o dragão sonha com uma nota musical; os músicos tocando por uns segundos
a música que o usuário está ouvindo (só no ritmo, sem som novo); o coelho dormindo quando a lista é de pasta
vazia. A lista final sai da amostra aprovada.

## Abordagens consideradas

- **A. Sorteio solto em cada cenário.** Simples, mas não liga nada: descartada.
- **B. Mundo único com eventos em fases, guiado por `T` (escolhida).** Interliga os cenários, é determinístico
  (testável no CI como `CenasTest`) e não precisa gravar nada.
- **C. Simulação completa dos bichos (cada um decide sozinho).** Mais "viva", mas imprevisível, difícil de
  testar e pesada em aparelho fraco: descartada.

## Para o construtor decidir

- Onde fica o `Mundo` (sugestão: `ui/pixel/Mundo.kt`, uma instância por tela de biblioteca, passada às cenas).
- Novos quadros de pixel art: músico andando entre cenas, gato derrubando, gato bravo, cacos, carta.
- Testes: ordem embaralhada sem repetir; mesma semente = mesmos eventos; fase por `T`; abas dão o mesmo estado.
- Entrega em partes, uma por versão: (1) mundo e diretor com o evento Vaso caído, (2) toque e gato bravo,
  (3) demais eventos, (4) easter eggs.

## Pedido de amostra

Antes de programar, uma amostra em `docs/mockups/mundo.html` mostrando cada evento nos cenários, no estilo
atual, para o usuário aprovar ou cortar.
