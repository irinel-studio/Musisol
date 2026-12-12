# Gera biblioteca.html: junta o modelo, as fontes e os desenhos já aprovados das outras amostras.
import base64
import io
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))


def ler(nome):
    return io.open(nome, encoding='utf-8').read()


def trecho(texto, de, ate):
    inicio = texto.index(de)
    return texto[inicio:texto.index(ate, inicio)]


fitas = ler('fitas.html')
fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)
partes = {
    '/*FONTES*/': fontes,
    '/*ESTANDARTES*/': trecho(fitas, 'const caps=[', '/* A: fita') + trecho(fitas, '/* B: estandartes', '/* C: tira'),
}
saida = ler('biblioteca.modelo.html')
for marca, texto in partes.items():
    assert marca in saida, marca
    saida = saida.replace(marca, texto, 1)
io.open('biblioteca.html', 'w', encoding='utf-8', newline='').write(saida)
print(len(saida))
