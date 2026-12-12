# Gera castelo.html: modelo + fontes + paisagem do player (gravura.html) + estandartes aprovados (fitas.html).
import base64
import json
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))


def ler(nome):
    return open(nome, encoding='utf-8').read()


def trecho(texto, de, ate):
    inicio = texto.index(de)
    return texto[inicio:texto.index(ate, inicio)]


fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
fitas = ler('fitas.html')
partes = {
    '/*FONTES*/': fontes,
    '/*PAISAGEM*/': trecho(ler('gravura.html'), '/* ---------- paisagem', '/* ---------- grim'),
    '/*ESTANDARTES*/': trecho(fitas, 'const caps=[', '/* A: fita') + trecho(fitas, '/* B: estandartes', '/* C: tira'),
}
# O player grande é o que está no app (amostra aprovada detalhes.html), sem o painel de opções ao lado.
estilo = ('<style>h1,.painel{display:none}body{margin:0;padding:0;overflow:hidden;background:#121015}'
          '.palco{display:block;margin:0}.tela{margin:0 auto;border:0;transform:scale(1.054);transform-origin:top center}</style>')
player = ler('detalhes.html').replace('</head>', estilo + '</head>', 1)
# As fontes já estão nesta página: o player as recebe na hora de abrir, para o arquivo não dobrar de tamanho.
assert fontes in player
player = player.replace(fontes, '/*FONTES_DA_PAGINA*/', 1)
partes["/*PLAYER*/''"] = json.dumps(player).replace('</', '<\\/')
saida = ler('castelo.modelo.html')
for marca, texto in partes.items():
    assert marca in saida, marca
    saida = saida.replace(marca, texto, 1)
open('castelo.html', 'w', encoding='utf-8', newline='').write(saida)
