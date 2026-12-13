# Gera coruja.html: amostras do ícone com a coruja da biblioteca, ao lado do ícone atual.
# Grade de 36x36 como em montar_icone.py; o celular só mostra os 24x24 do meio (e recorta em círculo).
import math
import os
import re

os.chdir(os.path.dirname(os.path.abspath(__file__)))
N = 36
BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]

CONTORNO, PENA, ESCURA, CLARA = '150C10', '8C5A36', '603826', 'B8824C'
CREME, CREME2, OLHO, BICO = 'F0DAAA', 'D6B482', 'FFC446', 'E8AA46'
BRANCO, PRETO = 'FFF6DC', '0A0608'


def pontilha(x, y, f):
    return f > (BAYER[(y & 3) * 4 + (x & 3)] + .5) / 16


def ceu(alto, baixo, de=8, ate=26):
    return {(x, y): baixo if pontilha(x, y, (y - de) / (ate - de)) else alto for y in range(N) for x in range(N)}


def oval(t, cx, cy, rx, ry, cor):
    for y in range(N):
        for x in range(N):
            u, v = (x - cx) / rx, (y - cy) / ry
            if u * u + v * v <= 1:
                t[x, y] = cor(x, y, u, v) if callable(cor) else cor


def poli(t, pontos, cor):
    for y in range(N):
        for x in range(N):
            dentro = False
            for (ax, ay), (bx, by) in zip(pontos, pontos[1:] + pontos[:1]):
                if (ay > y) != (by > y) and x < ax + (y - ay) * (bx - ax) / (by - ay):
                    dentro = not dentro
            if dentro:
                t[x, y] = cor(x, y) if callable(cor) else cor


def ret(t, x, y, w, h, cor):
    for j in range(y, y + h):
        for i in range(x, x + w):
            t[i, j] = cor


def colar(tela, figura):
    """Põe a figura sobre a tela com um contorno escuro de um ponto."""
    for x, y in figura:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in figura:
                tela[x + dx, y + dy] = CONTORNO
    tela.update(figura)


def tufos(t, cx, topo, meia):
    for s in (-1, 1):
        poli(t, [(cx + s * (meia + .6), topo - .6), (cx + s * 2, topo + 3), (cx + s * meia, topo + 7)], ESCURA)


def olho(t, x, y, lado, pupila):
    """Um olho quadrado de cantos cortados, com aro claro e pupila no meio."""
    for borda, cor in ((1, CREME), (0, OLHO)):
        n = lado + 2 * borda
        for j in range(n):
            for i in range(n):
                if not (i in (0, n - 1) and j in (0, n - 1)):
                    t[x - borda + i, y - borda + j] = cor
    meio = (lado - pupila) // 2
    ret(t, x + meio, y + meio, pupila, pupila, PRETO)
    if pupila > 1:
        t[x + meio, y + meio] = BRANCO


def bico(t, cx, y):
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
        t[int(cx - .5) + dx, y + dy] = BICO
    t[int(cx - .5), y + 2] = ESCURA


def penas(x, y, u, v):
    return CLARA if v < -.6 and x % 3 == 0 else ESCURA if u > .66 else CLARA if u < -.66 else PENA


def peito(x, y, u, v):
    if (x + (y >> 1) * 2) % 4 == 0 and y % 3 == 0:
        return ESCURA
    return CREME2 if (x + y) % 2 == 0 and y % 3 == 1 else CREME


def opcao_a():
    """O rosto de perto, com a lua atrás."""
    tela = ceu('2A1840', '6A2F50')
    oval(tela, 17.5, 16, 9.6, 9.6, lambda x, y, u, v: 'FFD08C' if u * u + v * v < .7 else 'F2793A')
    f = {}
    tufos(f, 17.5, 8.6, 7)
    oval(f, 17.5, 19, 8.2, 7.2, penas)
    olho(f, 12, 15, 4, 2)
    olho(f, 20, 15, 4, 2)
    ret(f, 16, 19, 4, 1, BICO)
    ret(f, 17, 20, 2, 2, BICO)
    ret(f, 17, 22, 2, 1, ESCURA)
    oval(f, 17.5, 29, 8, 5, peito)
    colar(tela, f)
    return tela


def opcao_b():
    """A coruja inteira, pousada nos livros, de noite."""
    tela = ceu('141030', '45264C')
    oval(tela, 23.5, 12, 3.2, 3.2, 'FFF0C4')
    oval(tela, 25, 11, 2.8, 2.8, '1B1436')
    for x, y in ((11, 12), (13, 9), (25, 19), (9, 18)):
        tela[x, y] = 'D8D0F4'
    f = {}
    tufos(f, 17, 10, 5)
    oval(f, 17, 20, 5.6, 5.2, penas)
    oval(f, 17, 21, 3.2, 3.8, peito)
    oval(f, 17, 14.5, 5.8, 4.6, penas)
    olho(f, 13, 13, 3, 1)
    olho(f, 19, 13, 3, 1)
    bico(f, 17, 16)
    colar(tela, f)
    livros = {}
    for x, y, w, cor in ((11, 25, 13, '7D1C24'), (12, 27, 12, '23463A')):
        ret(livros, x, y, w, 2, cor)
        ret(livros, x + 3, y, 1, 2, 'E8C46E')
        ret(livros, x + w - 2, y + 1, 2, 1, 'E4D6B4')
    colar(tela, livros)
    for x in (14, 15, 19, 20):
        tela[x, 25] = BICO
    return tela


def opcao_c():
    """O eclipse de hoje, com a coruja no lugar do castelo."""
    tela = ceu('2A1840', 'C4573A')
    for y in range(N):
        for x in range(N):
            dx, dy = x - 17.5, y - 14
            d, a = math.hypot(dx, dy), math.atan2(dy, dx)
            r = 6.6 + 2 * abs(math.sin(a * 6))
            if d <= 5:
                tela[x, y] = 'FFF0C4' if d > 4 else PRETO
            elif d < r:
                tela[x, y] = 'FFD08C' if d < 6.2 else 'F2793A' if pontilha(x, y, 1 - (d - 6) / 4) else '8A2F3A'
    f = {}
    tufos(f, 17.5, 16, 4.8)
    oval(f, 17.5, 24, 5.8, 4.6, penas)
    oval(f, 17.5, 25, 3.4, 3.4, peito)
    oval(f, 17.5, 20.5, 5.6, 4.2, penas)
    olho(f, 14, 19, 3, 1)
    olho(f, 19, 19, 3, 1)
    bico(f, 17.5, 22)
    colar(tela, f)
    ret(tela, 6, 28, 24, 1, '8A6038')
    ret(tela, 6, 29, 24, 7, '0F0A10')
    for x in (14, 15, 20, 21):
        tela[x, 28] = BICO
    return tela


def atual():
    """Lê o ícone que está no app."""
    tela = {}
    for nome in ('ic_launcher_background', 'ic_launcher_foreground'):
        xml = open('../../app/src/main/res/drawable/%s.xml' % nome, encoding='utf-8').read()
        for cor, dados in re.findall(r'fillColor="#FF(\w{6})"\s+android:pathData="([^"]+)"', xml):
            for x, y, w in re.findall(r'M(\d+),(\d+)h(\d+)', dados):
                for i in range(int(w) // 3):
                    tela[int(x) // 3 + i, int(y) // 3] = cor
    return tela


def svg(tela, lado, raio):
    pontos = ''.join('<rect x="%d" y="%d" width="1.04" height="1.04" fill="#%s"/>' % (x, y, c)
                     for (x, y), c in tela.items() if 6 <= x < 30 and 6 <= y < 30)
    return ('<svg width="%d" height="%d" viewBox="6 6 24 24" style="border-radius:%s">%s</svg>'
            % (lado, lado, raio, pontos))


def cartao(tela, nome, texto):
    return ('<section><h2>%s</h2><p>%s</p>%s<div>%s%s<figure>%s<figcaption>Musisol</figcaption></figure></div></section>'
            % (nome, texto, svg(tela, 240, '22%'), svg(tela, 72, '50%'), svg(tela, 48, '22%'), svg(tela, 56, '50%')))


pagina = '''<!DOCTYPE html><html lang="pt-BR"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1"><title>Musisol: o ícone com a coruja</title>
<style>body{margin:0;padding:20px;background:#151318;color:#eae0c8;font:16px/1.4 Georgia,serif;
display:flex;flex-wrap:wrap;gap:20px;justify-content:center}h1{width:100%%;text-align:center;color:#f4d993;margin:0}
section{width:260px;background:#0c0a10;border:3px solid #000;box-shadow:0 0 0 2px #c9a45c;padding:14px;text-align:center}
h2{color:#f4d993;font-size:19px;margin:0}p{color:#968d9c;margin:4px 0 12px;min-height:44px;font-style:italic}
svg{shape-rendering:crispEdges}div{display:flex;gap:16px;justify-content:center;align-items:center;margin-top:14px}
figure{margin:0}figcaption{font:12px sans-serif;color:#fff}</style></head><body>
<h1>O ícone com a coruja</h1>%s</body></html>''' % ''.join((
    cartao(atual(), 'Hoje', 'O eclipse sobre o castelo.'),
    cartao(opcao_a(), 'A: de perto', 'O rosto da coruja com a lua atrás. É a que melhor se lê pequena.'),
    cartao(opcao_b(), 'B: nos livros', 'A coruja inteira, pousada nos livros, numa noite de lua.'),
    cartao(opcao_c(), 'C: no eclipse', 'Guarda o eclipse de hoje e troca o castelo pela coruja.'),
))
open('coruja.html', 'w', encoding='utf-8', newline='').write(pagina)
