# Gera novidades.html (lista inteligente, várias filas, equalizador por saída e crossfade).
# O estilo e as peças vêm de falta.modelo.html; as telas, de novidades.modelo.js.
import base64
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))
fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
base = open('falta.modelo.html', encoding='utf-8').read().split('/* ---- as telas ---- */')[0]
for de, para in (
    ('Musisol: o que ainda falta vestir', 'Musisol: as quatro novidades'),
    ('O que ainda falta vestir', 'As quatro novidades'),
    ('/*FONTES*/', fontes),
):
    assert de in base
    base = base.replace(de, para, 1)
telas = open('novidades.modelo.js', encoding='utf-8').read()
open('novidades.html', 'w', encoding='utf-8', newline='').write(base + telas)
