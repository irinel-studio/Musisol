# Gera grimorio.html: junta o modelo, as fontes e a paisagem e os vitrais da amostra anterior.
import base64
s=open('grimorio.modelo.html',encoding='utf-8').read()
old=open('gravura.html',encoding='utf-8').read()
def cut(a,b): return old[old.index(a):old.index(b)]
css=''.join("@font-face{font-family:%s;font-weight:%s;src:url(data:font/ttf;base64,%s)}"%(n,w,base64.b64encode(open('fontes/'+f,'rb').read()).decode()) for n,w,f in (('Titulo','400 900','Cinzel.ttf'),('Texto','400 800','EBGaramond.ttf')))
for mark,text in (('/*FONTES*/',css),('/*CAPAS*/',cut('/* Capas: vitrais','const clone=')),('/*PAISAGEM*/',cut('/* ---------- paisagem','/* ---------- grimório'))):
    assert mark in s
    s=s.replace(mark,text,1)
open('grimorio.html','w',encoding='utf-8',newline='').write(s)
