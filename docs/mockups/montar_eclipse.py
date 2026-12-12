# Gera eclipse.html: junta o modelo, as fontes e a paisagem aprovada do player (gravura.html).
import base64
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))
fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
velha = open('gravura.html', encoding='utf-8').read()
inicio = velha.index('/* ---------- paisagem')
paisagem = velha[inicio:velha.index('/* ---------- grim', inicio)]
saida = open('eclipse.modelo.html', encoding='utf-8').read()
for marca, texto in (('/*FONTES*/', fontes), ('/*PAISAGEM*/', paisagem)):
    assert marca in saida, marca
    saida = saida.replace(marca, texto, 1)
open('eclipse.html', 'w', encoding='utf-8', newline='').write(saida)
