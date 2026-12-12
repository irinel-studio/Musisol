# Gera falta.html (amostras das telas que ainda não mudaram) a partir de falta.modelo.html.
import base64
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))
fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
modelo = open('falta.modelo.html', encoding='utf-8').read()
assert '/*FONTES*/' in modelo
open('falta.html', 'w', encoding='utf-8', newline='').write(modelo.replace('/*FONTES*/', fontes, 1))
