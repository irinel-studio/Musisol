# Gera o ícone do app (opção C de logos.html, o eclipse) como vetores de 36x36 pontos.
import io
import math
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))
N = 36
BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]


def pontilha(x, y, f):
    return f > (BAYER[(y & 3) * 4 + (x & 3)] + .5) / 16


ceu = {(x, y): 'C4573A' if pontilha(x, y, (y - 8) / 18) else '2A1840' for y in range(N) for x in range(N)}

cena, mono = {}, {}
for y in range(N):
    for x in range(N):
        dx, dy = x - 17.5, y - 14
        d, a = math.hypot(dx, dy), math.atan2(dy, dx)
        r = 6.6 + 2 * abs(math.sin(a * 6))
        if d <= 5:
            cena[x, y] = 'FFF0C4' if d > 4 else '0A0608'
        elif d < r:
            cena[x, y] = 'FFD08C' if d < 6.2 else 'F2793A' if pontilha(x, y, 1 - (d - 6) / 4) else '8A2F3A'
        if 4 < d < min(r, 7.2):
            mono[x, y] = 'FFFFFF'


def bloco(x0, y0, w, h, cor, telas):
    for y in range(y0, min(y0 + h, N)):
        for x in range(x0, x0 + w):
            for tela in telas:
                tela[x, y] = cor


# O castelo na frente; no monocromático ele é a mesma silhueta em branco.
castelo = [(10, 22, 3, 5), (11, 21, 1, 1), (11, 20, 1, 1), (14, 23, 8, 3)]
castelo += [(x, 22, 1, 1) for x in (14, 16, 18, 20)]
castelo += [(23, 21, 3, 5), (24, 20, 1, 1), (24, 19, 1, 1)]
for x in range(N):
    chao = math.floor(27 - 2 * math.sin(x / 35 * math.pi) + .5)
    bloco(x, chao, 1, 12, '0F0A10', [cena])
    bloco(x, chao, 1, 2, 'FFFFFF', [mono])
for x, y, w, h in castelo:
    bloco(x, y, w, h, '0F0A10', [cena])
    bloco(x, y, w, h, 'FFFFFF', [mono])
for ponto in ((11, 23), (17, 24), (18, 24), (24, 22)):
    cena[ponto] = 'F2B24E'
    del mono[ponto]  # janelas vazadas


def vetor(tela, nome):
    cores = {}
    for y in range(N):
        x = 0
        while x < N:
            cor = tela.get((x, y))
            fim = x + 1
            while fim < N and tela.get((fim, y)) == cor:
                fim += 1
            if cor:
                largura = (fim - x) * 3
                cores.setdefault(cor, []).append('M%d,%dh%dv3h-%dz' % (x * 3, y * 3, largura, largura))
            x = fim
    xml = ['<?xml version="1.0" encoding="utf-8"?>',
           '<!-- Gerado por docs/mockups/montar_icone.py. -->',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="108dp"', '    android:height="108dp"',
           '    android:viewportWidth="108"', '    android:viewportHeight="108">']
    for cor, trechos in cores.items():
        xml += ['    <path', '        android:fillColor="#FF%s"' % cor,
                '        android:pathData="%s" />' % ''.join(trechos)]
    xml.append('</vector>\n')
    io.open('../../app/src/main/res/drawable/%s.xml' % nome, 'w', encoding='utf-8', newline='\r\n').write('\n'.join(xml))


vetor(ceu, 'ic_launcher_background')
vetor(cena, 'ic_launcher_foreground')
vetor(mono, 'ic_launcher_monochrome')
