/* ---- as telas das novidades ---- */
const seta='<span style="color:var(--ouro)">›</span>';
const secao=t=>`<div class="secao">${t}</div>`;
const paraFila=(sel,extra='')=>`<div class="fichas" style="padding:0 20px 10px">${['Principal','Treino','Noite'].map((o,i)=>`<button class="ficha" aria-pressed="${i===sel}">${o}</button>`).join('')}${extra}</div>`;
const fila=()=>MUS.map((m,i)=>linha(capa(i),m[0],m[1],{fim:i===1?icone('tocar',22,'#f4d993'):'≡ ✕',toca:i===1,n:i})).join('');

const TELAS={
listas:['Listas: onde ficam','Na aba Listas, o cenário da coruja continua igual. As inteligentes entram numa parte própria, logo abaixo das três que já existem.',()=>
  `<div class="topo"><h2>Listas<small>o cenário da coruja fica acima</small></h2></div><div class="rola">`+
  linha(emQuadro('coracao'),'Favoritas','23 músicas',{n:0})+linha(emQuadro('tocar'),'Mais tocadas','50 músicas',{n:1})+linha(emQuadro('livro'),'Recentes','50 músicas',{n:2})+
  secao('LISTAS INTELIGENTES')+
  linha(emQuadro('lua'),'Esquecidas','não ouço há um mês',{fim:'18',ir:'aberta',n:3})+
  linha(emQuadro('olho'),'Nunca ouvidas','esperando a vez',{fim:'41',ir:'aberta',n:4})+
  linha(emQuadro('mais'),'Nova lista inteligente','você escolhe a regra',{ir:'regra',n:5})+'</div>'],
regra:['Criar uma lista por regra','Você toca nas fichas e a lista se monta sozinha. Ela se atualiza quando chega música nova ou quando você ouve.',()=>
  topo('Nova lista inteligente','18 músicas se encaixam','listas')+
  `<div class="campo moldura"><input value="Esquecidas" aria-label="Nome"></div><div class="rola">`+
  fichas('Não ouço há','',['Tanto faz','1 semana','1 mês','3 meses'],2)+
  fichas('Quantas vezes já ouvi','',['Tanto faz','Nenhuma','Poucas','Muitas'],0)+
  fichas('Chegou ao celular','',['Tanto faz','Nesta semana','Neste mês'],0)+
  fichas('Gênero','',['Todos','Folk','Rock','Clássica'],0)+
  fichas('Só favoritas','',['Não','Sim'],0)+
  fichas('Ordem','',['Ao acaso','Título','Mais novas','Menos ouvidas'],0)+
  fichas('Tamanho','',['25','50','100','Todas'],1)+
  `<div class="acoes" style="padding:0 20px 16px"><button class="acao" data-ir="aberta">Guardar lista</button></div></div>`],
aberta:['Lista inteligente aberta','Igual às listas de hoje, com a regra escrita embaixo do nome.',()=>
  topo('Esquecidas','não ouço há um mês · 18 músicas','listas',botao('lapis','Mudar a regra','regra'))+
  `<div style="display:flex;gap:18px;align-items:center;padding:6px 22px 14px">${capa(2,128)}<div style="display:flex;flex-direction:column;gap:12px"><button class="acao" data-ir="filas">Tocar tudo</button><button class="acao fraca">Ao acaso</button></div></div><div class="rola">${musicas(2,9)}</div>`],
filas:['Várias filas','As fichas no alto trocam de fila. Cada uma lembra a música e o ponto onde parou. Proposta: até 5 filas.',()=>
  topo('Fila','Principal · 9 músicas','listas',botao('lapis','Gerenciar filas','gerir'))+
  paraFila(0,'<button class="ficha" data-ir="novafila">+ Nova</button>')+`<div class="rola">${fila()}</div>`],
novafila:['Criar uma fila','Só o nome. A fila nasce vazia e você põe músicas nela.',()=>
  topo('Fila','','filas')+paraFila(0)+`<div class="rola">${fila()}</div><div class="veu"></div><div class="caixa moldura"><h3>Nova fila</h3><label>Nome</label><input class="moldura" value="Estrada" aria-label="Nome"><div class="acoes"><button class="acao fraca" data-ir="filas">Cancelar</button><button class="acao" data-ir="filas">Criar</button></div></div>`],
gerir:['Gerenciar a fila','Renomear, guardar como lista, esvaziar ou apagar.',()=>
  topo('Fila','Treino · 12 músicas','filas')+paraFila(1)+`<div class="rola">${fila()}</div><div class="veu"></div><div class="folha">${secao('FILA TREINO')}`+
  [['lapis','Mudar o nome'],['mais','Guardar como lista'],['fila','Esvaziar'],['voltar','Apagar fila']].map((a,i)=>linha(`<span class="bt">${icone(a[0],24)}</span>`,a[1],'',{ir:'filas',n:i})).join('')+'</div>'],
menu:['Pôr em qual fila?','Ao segurar uma música e escolher "Pôr na fila". Se só existir uma fila, a pergunta não aparece.',()=>
  topo('Canções','214 músicas')+`<div class="rola">${musicas(0,9)}</div><div class="veu"></div><div class="folha">${secao('PÔR EM QUAL FILA?')}`+
  [['Principal','9 músicas · tocando agora'],['Treino','12 músicas'],['Noite','7 músicas']].map((a,i)=>linha(emQuadro('fila'),a[0],a[1],{ir:'filas',n:i})).join('')+'</div>'],
saida:['Equalizador por saída','Cada saída guarda o seu desenho de som. O app troca sozinho ao conectar. O carro por Bluetooth usa o mesmo ajuste dos fones Bluetooth.',()=>
  topo('Som')+'<div class="rola">'+chave('Equalizador','',true)+
  chave('Um ajuste para cada saída','Troca sozinho quando você conecta ou tira o fone.',true)+
  fichas('Ajustando agora','Tocando no alto-falante.',['Alto-falante','Fone com fio','Bluetooth'],0)+
  '<div class="ajuste"><div class="eq">'+[['60',70],['230',58],['910',45],['3k',55],['14k',66]].map(f=>`<div><input type="range" value="${f[1]}" aria-label="${f[0]} Hz">${f[0]}</div>`).join('')+'</div></div>'+
  fichas('Ajuste pronto','Na tela do app são dez faixas; aqui aparecem cinco.',['Normal','Grave','Voz','Meu'],0)+'</div>'],
passagem:['Crossfade','"Cruzada" é o crossfade: a próxima começa enquanto a atual ainda está acabando. "Suave" é o que o app já faz hoje.',()=>
  topo('Reprodução')+'<div class="rola">'+
  fichas('Passagem entre músicas','A próxima começa antes de a atual acabar.',['Direta','Suave','Cruzada'],2)+
  `<div class="ajuste"><canvas class="moldura" id="cruz" width="84" height="30" style="width:336px;height:120px;max-width:100%"></canvas></div>`+
  fichas('Duração','',['2 s','4 s','6 s','8 s','12 s'],2)+
  chave('Não cruzar músicas do mesmo álbum','Discos ao vivo continuam emendados.',true)+'</div>']
};

let atual='listas',q=0;
function ir(k){if(!TELAS[k])return;atual=k;$('nota').textContent=TELAS[k][1];
  const t=$('tela');t.style.animation='none';t.innerHTML=TELAS[k][2]();t.offsetWidth;t.style.animation='';
  pintarIcones();pintarCapas();quadro();
  [...$('menu').children].forEach(b=>b.setAttribute('aria-pressed',b.dataset.k===k))}
$('menu').innerHTML=Object.keys(TELAS).map(k=>`<button data-k="${k}">${TELAS[k][0]}</button>`).join('');
$('menu').onclick=e=>{const b=e.target.closest('button');if(b)ir(b.dataset.k)};
$('fone').onclick=e=>{
  const c=e.target.closest('.chave');if(c){c.setAttribute('aria-pressed',c.getAttribute('aria-pressed')!=='true');return}
  const b=e.target.closest('[data-ir]');if(b&&b.dataset.ir){ir(b.dataset.ir);return}
  const f=e.target.closest('.ficha');if(f)[...f.parentNode.children].forEach(x=>x.setAttribute('aria-pressed',x===f))};
function quadro(){
  const g=$('cruz');if(!g)return;const x=g.getContext('2d'),R=(k,a,b,l=1,h=1)=>{x.fillStyle=k;x.fillRect(a,b,l,h)};
  R('#0c0a10',0,0,84,30);
  for(let i=0;i<84;i+=2){const t=Math.min(1,Math.max(0,(i-28)/28)),a=Math.round(22*(1-t)),b=Math.round(22*t);
    if(a)R('#c9a45c',i,27-a,1,a);if(b)R('#7d1c24',i+1,27-b,1,b)}
  R('#f4d993',(q*2)%84,2,1,26)}
ir('listas');
if(!matchMedia('(prefers-reduced-motion:reduce)').matches)setInterval(()=>{q++;quadro()},100);
</script>
</body>
</html>
