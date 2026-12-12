# Gera app.html (as cinco abas + o player) e player.html (player de hoje ao lado do proposto).
# Fontes das peças: cancoes.modelo.html, cenas.js e a amostra aprovada do player, detalhes.html.
import base64
import json
import os
import re

os.chdir(os.path.dirname(os.path.abspath(__file__)))


def ler(nome):
    return open(nome, encoding='utf-8').read()


def gravar(nome, texto):
    open(nome, 'w', encoding='utf-8', newline='').write(texto)


def troca(texto, de, para):
    assert de in texto, de
    return texto.replace(de, para, 1)


fontes = ''.join(
    '@font-face{font-family:%s;font-weight:400 800;src:url(data:font/ttf;base64,%s)}'
    % (nome, base64.b64encode(open('fontes/' + arquivo, 'rb').read()).decode())
    for nome, arquivo in (('Titulo', 'Cinzel.ttf'), ('Texto', 'EBGaramond.ttf'))
)

# ---- o player de hoje, sem o painel de opções e sem as fontes (a página de fora as entrega)
estilo = ('<style>h1,.painel{display:none}body{margin:0;padding:0;overflow:hidden;background:#121015}'
          '.palco{display:block;margin:0}.tela{margin:0 auto;border:0;transform:scale(1.054);transform-origin:top center}</style>')
hoje = troca(ler('detalhes.html'), fontes, '/*FONTES_DA_PAGINA*/')
hoje = troca(hoje, '</head>', estilo + '</head>')

# ---- o proposto: mesmos controles; o sol cruza o céu, a lua o encontra no alto e o dia segue
novo = hoje
a = novo.index('const arrive=')
b = novo.index('const beat=', a)
novo = novo[:a] + """const ease=(a,b,v)=>{const k=clamp((v-a)/(b-a));return k*k*(3-2*k)};
 const us=p<.74?lerp(.04,.5,p/.74):p<.86?lerp(.5,.56,(p-.74)/.12):lerp(.56,1.04,(p-.86)/.14);
 const arco=u=>[lerp(8,122,u),170-Math.sin(Math.PI*clamp(u))*102];
 const [sx,sy]=arco(us),R=15;
 const gap=p<.8?us*(1-ease(.52,.8,p)):-.34*ease(.86,1,p);
 const [mx,my]=arco(us-gap),total=ease(.765,.8,p)*(1-ease(.86,.885,p));
 """ + novo[b:]
novo = troca(novo, 'if(p>.62&&', 'if(p>.52&&')
a = novo.index('const day=[')
b = novo.index('.map(d=>[d[0]', a)
novo = novo[:a] + '''const day=[[0,"#1b1638","#c4666a","#ffb37a","#5a3c5c","#38283f","#1f1726"],
 [.36,"#2b4a78","#d9bd84","#ffe9a3","#57607a","#343a4d","#1d1f2b"],
 [.68,"#3a1530","#d2562c","#ffb347","#5c2433","#381622","#1d0c13"],
 [.81,"#040308","#4a0d12","#0a0608","#22090e","#14060a","#0a0305"],
 [.87,"#040308","#4a0d12","#0a0608","#22090e","#14060a","#0a0305"],
 [.97,"#1b1638","#c4666a","#ffb37a","#5a3c5c","#38283f","#1f1726"],
 [1,"#1b1638","#c4666a","#ffb37a","#5a3c5c","#38283f","#1f1726"]]''' + novo[b:]
novo = troca(novo, 'const vis=clamp((p-.8)/.2)+(p<.1?1-p*10:0)',
             'const vis=clamp((p-.74)/.08)*(1-clamp((p-.9)/.06))+(p<.1?1-p*10:0)')
novo = troca(novo, 'X0+Math.round(L*.9)', 'X0+Math.round(L*.83)')
novo = troca(novo, "const perto=clamp((p-.8)/.1)", "const perto=p>.89?0:clamp((p-.72)/.08)") if "const perto=clamp((p-.8)/.1)" in novo else troca(novo, 'perto=clamp((p-.8)/.1),total=p>=.9', 'perto=p>.89?0:clamp((p-.72)/.08),total=p>=.8&&p<.88')
novo = troca(novo, "a.textContent=p>=.9?", "a.textContent=p>=.8?")
novo = troca(novo, "a.style.opacity=clamp((p-.8)/.03)", "a.style.opacity=p>.89?0:clamp((p-.72)/.03)")

pegar_fontes = "(document.querySelector('style').textContent.match(/@font-face\\{[^}]*\\}/g)||[]).join('')"
injeta = ".replace('/*FONTES_DA_'+'PAGINA*/',()=>%s)" % pegar_fontes
como_js = lambda html: json.dumps(html).replace('</', '<\\/')

# ---- o arco desce até a ponta caber inteira abaixo da faixa preta do relógio e da bateria
novo = troca(novo, 'const SP=122,', 'const SP=142,')
novo = troca(novo, '</head>', '<style>.status{background:#000;height:30px;box-sizing:border-box;color:#fff}</style></head>')

# ---- app.html
app = troca(ler('cancoes.modelo.html'), '/*FONTES*/', fontes)
app = troca(app, '<title>Canções: três níveis de capricho</title>', '<title>Musisol: o app inteiro</title>')
app = troca(app, '<h1>A aba Canções em três níveis</h1>', '<h1>O app inteiro</h1><p>Toque nas abas. Cada lugar tem a sua história: <span id="nota"></span></p>')
app = re.sub(r'<div class="niveis" id="niveis">.*?</div>', '<div class="niveis" id="niveis" hidden><button data-n="3"></button></div>', app, count=1, flags=re.S)
app = troca(app, '  <div id="janela">', '  <div id="sistema"><span>9:41</span><span>▮▮▮ 82%</span></div>\n  <div id="janela">')
app = troca(app, '</style>', '#sistema{flex:none;display:flex;justify-content:space-between;align-items:center;height:30px;padding:0 16px;background:#000;color:#fff;font:12px sans-serif}\n</style>')
app = troca(app, '  <div id="mini">', '  <div id="cheio"><iframe id="grande" title="Player grande"></iframe></div>\n  <div id="mini">')
app = troca(app, '</style>', '''#cheio{position:absolute;inset:0;z-index:6;background:#121015;transform:translateY(100%);visibility:hidden;transition:transform .45s cubic-bezier(.3,.7,.3,1),visibility .45s}
#cheio.aberto{transform:none;visibility:visible}
#grande{display:block;width:100%;height:100%;border:0}
.niveis[hidden]{display:none}
#fone{overflow:clip}
#fone.rolou[data-aba="3"] #cena{transform:translateY(-100px)}
#fone.rolou[data-aba="4"] #cena{transform:translateY(-128px)}
.grade{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:20px 16px;padding:8px 20px 10px}
.album{min-width:0;text-align:left}
.album .caixa{position:relative;display:block;width:160px;height:160px;margin:0 auto 12px}
.album .capaz{display:block;width:160px;height:160px;box-shadow:0 0 0 3px #000,0 0 0 5px var(--ouro)}
.album.aberto .capaz{box-shadow:0 0 0 2px var(--claro),0 0 0 4px #000,0 0 0 6px var(--claro),0 0 0 8px #000}
.album b,.album i{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.album b{font-weight:600;font-size:19px}.album i{color:var(--cinza);font-size:15px}
.album.aberto b{color:var(--claro)}
.selo{position:absolute;right:4px;bottom:4px;display:flex;align-items:flex-end;gap:3px;width:30px;height:26px;padding:4px 5px;background:#000;box-shadow:inset 0 0 0 2px var(--ouro)}
.selo u{width:4px;height:16px;background:var(--claro);text-decoration:none;transform-origin:bottom;animation:barra .9s steps(4,end) infinite alternate}
.selo u:nth-child(2){animation-duration:.6s;animation-delay:-.3s}
.selo u:nth-child(3){animation-duration:.75s;animation-delay:-.5s}
@keyframes barra{from{transform:scaleY(.25)}to{transform:scaleY(1)}}
#fone.pausado .selo u{animation-play-state:paused}
@media (prefers-reduced-motion:reduce){.selo u{animation:none}}
.retrato{width:58px;height:58px;flex:none}
.peca{width:44px;height:auto;flex:none;transition:transform .25s cubic-bezier(.3,1.8,.4,1)}
.linha.toca .peca{transform:translateY(-4px) scale(1.12)}
</style>''')
app = troca(app, 'niveis();lista(true);icones();',
            '$(\'grande\').srcdoc=(%s)%s;\n%s\nniveis();lista(true);icones();' % (como_js(novo), injeta, ler('cenas.js')))
gravar('app.html', app)

# ---- player.html: os dois lado a lado, com a mesma barra
gravar('player.html', '''<!DOCTYPE html>
<html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Player: hoje e proposto</title>
<style>%s
body{margin:0;background:#151318;color:#eae0c8;font:17px/1.3 Texto,serif;text-align:center;padding:14px 8px 30px}
h1{font:700 21px Titulo,serif;color:#f4d993;margin:0 0 8px}h2{font:700 16px Titulo,serif;margin:0}
p{color:#968d9c;margin:2px 0 8px}input{width:min(420px,90%%);accent-color:#c9a45c}
.lado{display:flex;flex-wrap:wrap;gap:24px;justify-content:center;margin-top:10px}
iframe{width:390px;height:801px;border:0;box-shadow:0 0 0 3px #000}
button{font:inherit;color:inherit;background:none;border:2px solid #c9a45c;padding:6px 16px;margin-bottom:6px;cursor:pointer}
</style></head><body>
<h1>Player: como está e como ficaria</h1>
<p>A barra move os dois. No proposto o sol nasce à esquerda, a lua o encontra no alto e os dois seguem até se pôr.</p>
<button id="b">Pausar</button><br><input id="r" type="range" min="0" max="999" value="0" aria-label="Momento da música">
<div class="lado"><div><h2>Hoje</h2><p>sobe até o meio e para</p><iframe id="a" title="Player de hoje"></iframe></div>
<div><h2>Proposto</h2><p>atravessa o céu inteiro</p><iframe id="n" title="Player proposto"></iframe></div></div>
<script>
const fontes=%s;
const poe=(id,html)=>document.getElementById(id).srcdoc=html.replace('/*FONTES_DA_'+'PAGINA*/',()=>fontes);
poe('a',%s);poe('n',%s);
let p=0,anda=true;const r=document.getElementById('r'),b=document.getElementById('b');
const mostra=()=>['a','n'].forEach(i=>{const w=document.getElementById(i).contentWindow;if(w.ir)w.ir(p)});
r.oninput=()=>{anda=false;b.textContent='Tocar';p=r.value/1000;mostra()};
b.onclick=()=>{anda=!anda;b.textContent=anda?'Pausar':'Tocar'};
setInterval(()=>{if(anda){p+=.0025;if(p>=.999)p=0;r.value=p*1000;mostra()}},100);
</script></body></html>''' % (fontes, pegar_fontes, como_js(hoje), como_js(novo)))
print(len(app))
