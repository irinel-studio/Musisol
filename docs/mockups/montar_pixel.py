# Gera pixel.html: junta o modelo e as fontes aprovadas.
import base64
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))
fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
modelo = open('pixel.modelo.html', encoding='utf-8').read()
assert '/*FONTES*/' in modelo
open('pixel.html', 'w', encoding='utf-8', newline='').write(modelo.replace('/*FONTES*/', fontes, 1))
