# Gera mundo.html: o app inteiro de app.html com os eventos do mundo vivo por cima.
# Roda depois de montar_app.py. A parte nova está em mundo.modelo.js.
import os

os.chdir(os.path.dirname(os.path.abspath(__file__)))


def ler(nome):
    return open(nome, encoding='utf-8').read()


def troca(texto, de, para):
    assert de in texto, de
    return texto.replace(de, para, 1)


app = ler('app.html')
app = troca(app, '<title>Musisol: o app inteiro</title>', '<title>Musisol: o mundo vivo</title>')
app = troca(app, '<h1>O app inteiro</h1>', '<h1>O mundo vivo</h1>')
app = troca(app, '</style>', '''#mundo{width:300px;max-height:801px;overflow:auto;background:#1a171d;box-shadow:0 0 0 3px #000,0 0 0 6px #2b282f;padding:14px 16px;box-sizing:border-box}
#mundo h2{font:700 20px Titulo,serif;color:var(--claro);margin:0 0 4px}
#mundo h3{font:700 13px Titulo,serif;color:var(--ouro);margin:14px 0 6px;letter-spacing:.06em}
#mundo .sub{color:var(--cinza);font-size:14px;line-height:1.3;margin:4px 0}
#mundo button{font:inherit;font-size:15px;color:var(--osso);background:#000;border:2px solid var(--ouro);padding:5px 9px;margin:0 6px 6px 0;cursor:pointer;text-align:left}
#mundo button[aria-pressed=true]{background:var(--ouro);color:#000}
#mundo .linhaMundo{display:flex;align-items:center;justify-content:space-between;gap:8px;margin:6px 0;font-size:15px}
#mundo .grupo button{margin:0 0 0 4px;padding:3px 8px}
#mundo .agora{min-height:58px;background:#000;border:2px solid #3a3440;padding:8px 10px;font-size:15px;line-height:1.3}
#mundo .agora b{color:var(--claro)}
#mBarra{height:6px;background:#000;margin-top:4px}#mBarra u{display:block;height:100%;width:0;background:var(--ouro);text-decoration:none}
#mFila{margin:0;padding-left:20px;font-size:15px;color:var(--cinza)}
#mFila .feito{text-decoration:line-through;opacity:.55}#mFila .agora{color:var(--claro);font-weight:700}
#abas button.acontece::after{content:"";position:absolute;right:6px;top:4px;width:7px;height:7px;background:#e8603a;box-shadow:0 0 0 1px #000}
#abas button{position:relative}
</style>''')
js = ler('mundo.modelo.js')
app = troca(app, 'niveis();lista(true);icones();pintar();miudezas();', js + '\nniveis();lista(true);icones();pintar();miudezas();')
open('mundo.html', 'w', encoding='utf-8', newline='').write(app)
print(len(app))
