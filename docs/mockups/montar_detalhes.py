# Gera detalhes.html: junta o modelo, as fontes e os desenhos já aprovados das outras amostras.
import base64
import io
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))


def ler(nome):
    return io.open(nome, encoding='utf-8').read()


def trecho(texto, de, ate):
    inicio = texto.index(de)
    return texto[inicio:texto.index(ate, inicio)]


botoes, grimorio = (ler(n + '.html') for n in ('botoes', 'grimorio'))
fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
partes = {
    '/*FONTES*/': fontes,
    '/*ARMAS*/': 'const bayer=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5];const pontilha=(x,y,f)=>f>(bayer[(y&3)*4+(x&3)]+.5)/16;'
    + trecho(botoes, '/* Uma grade', '/* ── Como está hoje')
    + trecho(botoes, '/* ── Espada nova', 'const modelos=['),
    '/*PAISAGEM*/': trecho(grimorio, 'const W=130', '/* fogueira do mini player').replace('$("scene")', 'document.getElementById("scene")'),
}
# A lua entra por trás da moldura, em vez de brotar no céu: começa escondida e desacelera até o sol.
for de, para in (
    ('const e=clamp((p-.68)/.32),mx=sx+lerp(46,0,e),my=sy-lerp(20,0,e)',
     'const e=clamp((p-.62)/.38),f=(1-e)*(1-e),mx=sx+70*f,my=sy-30*f'),
    ('if(p>.68&&', 'if(p>.62&&'),
):
    assert de in partes['/*PAISAGEM*/'], de
    partes['/*PAISAGEM*/'] = partes['/*PAISAGEM*/'].replace(de, para)
saida = ler('detalhes.modelo.html')
for marca, texto in partes.items():
    assert marca in saida, marca
    saida = saida.replace(marca, texto, 1)
io.open('detalhes.html', 'w', encoding='utf-8', newline='').write(saida)
print(len(saida))
