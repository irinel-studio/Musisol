# Gera o ícone do app (opção B de coruja.html, a coruja nos livros) como vetores de 36x36 pontos.
import io
import math
import os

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


def cena_nos_livros():
    """A coruja inteira, pousada nos livros, de noite: só o que fica na frente do céu."""
    tela = {}
    oval(tela, 23.5, 12, 3.2, 3.2, 'FFF0C4')
    oval(tela, 25, 11, 2.8, 2.8, '1B1436')
    for ponto in [p for p, c in tela.items() if c == '1B1436']:
        del tela[ponto]  # a sombra da lua deixa o céu aparecer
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


cena = cena_nos_livros()
# No monocromático, a silhueta em branco; o contorno e o amarelo dos olhos ficam vazados.
mono = {p: 'FFFFFF' for p, c in cena.items() if c not in (CONTORNO, OLHO, BRANCO)}
vetor(ceu('141030', '45264C'), 'ic_launcher_background')
vetor(cena, 'ic_launcher_foreground')
vetor(mono, 'ic_launcher_monochrome')
