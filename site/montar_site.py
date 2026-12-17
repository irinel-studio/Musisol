# Gera site/index.html: a página do Musisol, no mesmo estilo do app.
# Os cenários animados vêm do mesmo código das amostras aprovadas (docs/mockups/cancoes.modelo.html e cenas.js).
import base64
import os
import sys

aqui = os.path.dirname(os.path.abspath(__file__))
amostras = os.path.join(aqui, '..', 'docs', 'mockups')


def linhas(nome, de, ate):
    todas = open(os.path.join(amostras, nome), encoding='utf-8').read().split('\n')
    return '\n'.join(todas[de - 1:ate])


nucleo = linhas('cancoes.modelo.html', 90, 273)   # pincel, mapa do castelo e a cena de Canções
cenarios = linhas('cenas.js', 1, 834)            # galeria, salão, biblioteca e tesouro

pagina = open(os.path.join(aqui, 'pagina.modelo.html'), encoding='utf-8').read()
script = nucleo + '\nconst lista=()=>{};\n' + cenarios + '\n'
pagina = pagina.replace('/*CENARIOS*/', script.replace('</', '<\\/'), 1)
open(os.path.join(aqui, 'index.html'), 'w', encoding='utf-8', newline='').write(pagina)
print(len(pagina))

# Com --previa, gera previa.html com as fontes dentro, para abrir fora de um servidor (não vai para o GitHub).
if '--previa' in sys.argv:
    for arq in ('Cinzel', 'EBGaramond'):
        dados = base64.b64encode(open(os.path.join(aqui, 'fontes', arq + '.ttf'), 'rb').read()).decode()
        pagina = pagina.replace('url(fontes/%s.ttf)' % arq, 'url(data:font/ttf;base64,%s)' % dados)
    open(os.path.join(aqui, 'previa.html'), 'w', encoding='utf-8', newline='').write(pagina)
