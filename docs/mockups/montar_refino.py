# Gera refino.html: junta o modelo, as fontes e os desenhos já aprovados das outras amostras.
import base64
import io
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))


def ler(nome):
    return io.open(nome, encoding='utf-8').read()


def trecho(texto, de, ate):
    inicio = texto.index(de)
    return texto[inicio:texto.index(ate, inicio)]


fitas, botoes, fogo, grimorio = (ler(n + '.html') for n in ('fitas', 'botoes', 'fogueira', 'grimorio'))
fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
partes = {
    '/*FONTES*/': fontes,
    '/*ESTANDARTES*/': trecho(fitas, 'const caps=[', '/* A: fita') + trecho(fitas, '/* B: estandartes', '/* C: tira'),
    '/*ARMAS*/': 'const bayer=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5];const pontilha=(x,y,f)=>f>(bayer[(y&3)*4+(x&3)]+.5)/16;'
    + trecho(botoes, '/* Uma grade', '/* ── Como está hoje')
    + trecho(botoes, '/* ── Espada nova', 'const modelos=['),
    '/*FOGO*/': trecho(fogo, 'const acaso', 'const modelos=['),
    '/*PAISAGEM*/': trecho(grimorio, 'const W=130', '/* fogueira do mini player').replace('$("scene")', 'document.getElementById("scene")'),
}
saida = ler('refino.modelo.html')
for marca, texto in partes.items():
    assert marca in saida, marca
    saida = saida.replace(marca, texto, 1)
io.open('refino.html', 'w', encoding='utf-8', newline='').write(saida)
print(len(saida))
