/* ---- escolher músicas para uma lista ---- */
let marcadas=new Set([0,2]);
const caixa=on=>`<span class="quadro moldura" style="width:30px;height:30px;background:${on?'var(--rubro)':'#1d1a24'};color:var(--claro);font:700 18px Titulo,serif">${on?'✓':''}</span>`;
const escolha=()=>MUS.map((m,i)=>`<button class="linha" data-m="${i}">${capa(i)}<span class="nome"><b>${m[0]}</b><i>${m[1]}</i></span>${caixa(marcadas.has(i))}</button>`).join('');

const TELAS={
vazia:['1. Lista recém-criada','Criada em Listas ou em Gerenciar listas. O botão novo fica no alto da lista.',()=>
  topo('Para a estrada','0 músicas','vazia')+`<div style="padding:30px 26px;text-align:center"><p style="color:var(--cinza);font-style:italic;margin-bottom:20px">Nenhuma música aqui ainda.</p><button class="acao" data-ir="escolher">Adicionar músicas</button></div>`],
escolher:['2. Escolher as músicas','Toque para marcar. A busca procura por nome ou artista. São as músicas do seu celular.',()=>
  topo('Adicionar músicas','Para a estrada','vazia')+
  `<div class="campo moldura">${icone('busca',22)}<input placeholder="Procurar música ou artista" aria-label="Procurar"></div><div class="rola">${escolha()}</div>`+
  `<div style="padding:12px 20px;display:flex"><button class="acao" data-ir="cheia" style="flex:1" ${marcadas.size?'':'disabled'}>${marcadas.size?`Adicionar ${marcadas.size===1?'1 música':marcadas.size+' músicas'}`:'Toque nas músicas'}</button></div>`],
cheia:['3. Lista com músicas','O mesmo botão continua ali para pôr mais. As que já estão na lista não aparecem de novo.',()=>{
  const l=[...marcadas].sort((a,b)=>a-b);
  return topo('Para a estrada',l.length===1?'1 música':l.length+' músicas','vazia')+
  `<div style="display:flex;gap:18px;align-items:center;padding:6px 22px 14px">${capa(l[0]||0,128)}<div style="display:flex;flex-direction:column;gap:12px"><button class="acao">Tocar tudo</button><button class="acao fraca">Ao acaso</button></div></div>`+
  `<div style="padding:0 22px 10px;display:flex"><button class="acao fraca" data-ir="escolher" style="flex:1">Adicionar músicas</button></div><div class="rola">${l.map((i,n)=>linha(capa(i),MUS[i][0],MUS[i][1],{fim:MUS[i][2],n})).join('')}</div>`}]
};

let atual='vazia';
function ir(k){if(!TELAS[k])return;atual=k;$('nota').textContent=TELAS[k][1];
  $('tela').innerHTML=TELAS[k][2]();pintarIcones();pintarCapas();
  [...$('menu').children].forEach(b=>b.setAttribute('aria-pressed',b.dataset.k===k))}
$('menu').innerHTML=Object.keys(TELAS).map(k=>`<button data-k="${k}">${TELAS[k][0]}</button>`).join('');
$('menu').onclick=e=>{const b=e.target.closest('button');if(b)ir(b.dataset.k)};
$('fone').onclick=e=>{
  const m=e.target.closest('[data-m]');
  if(m){const i=+m.dataset.m;marcadas.has(i)?marcadas.delete(i):marcadas.add(i);const y=$('tela').querySelector('.rola').scrollTop;ir('escolher');$('tela').querySelector('.rola').scrollTop=y;return}
  const b=e.target.closest('[data-ir]');if(b&&b.dataset.ir)ir(b.dataset.ir)};
ir('vazia');
</script>
</body>
</html>
