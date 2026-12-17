/* ================= as outras quatro abas: um lugar e uma história para cada ================= */
let aba=0,escolha=-1;
const fora=(x,y,w,h,f)=>{for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)f(i,j)};
const tom=(c,k)=>c.map(v=>Math.max(0,Math.min(255,v*k)));
const mistura=(a,b,k)=>a.map((v,i)=>lerp(v,b[i],k));
const ponto=(x,y,f)=>f>BAYER[((y&3)*4)+(x&3)];
const batidaDe=()=>tocando&&nivel>1?Math.pow(Math.max(0,Math.sin(t*Math.PI*1.9)),6):0;
const noiteDe=()=>suave(.42,.58,p)*(1-suave(.9,.99,p));
const augeDe=()=>suave(.72,.8,p)*(1-suave(.87,.93,p));
function disco2(cx,cy,r,cor,a=1){for(let j=-r;j<=r;j++)for(let i=-r;i<=r;i++)if(i*i+j*j<=r*r+r*.8)px(cx+i,cy+j,cor,a)}
function elipse(cx,cy,rx,ry,cor,a=1){for(let j=-Math.ceil(ry);j<=ry;j++)for(let i=-Math.ceil(rx);i<=rx;i++)if((i/rx)**2+(j/ry)**2<=1)px(cx+i,cy+j,cor,a)}
function parede(y1,base,luz,junta){fora(0,0,W,y1,(x,y)=>{const l=y/9|0,bx=(x+(l%2)*11)%22;let c=base;
  if(y%9===0||bx===0)c=junta;else if(y%9===1)c=luz;else if(acaso(x*7+y*13+l)<.05)c=junta;else if(acaso(((x+(l%2)*11)/22|0)*5+l*11)<.3)c=tom(base,.88);px(x,y,c)})}
/* um pedaço de céu de verdade: a mesma hora, o mesmo sol e a mesma lua de Canções */
function ceuEm(x0,y0,w,h,dentro){const c=paleta(p),[alto,meio,horiz]=c,noite=noiteDe();
  const vale=(x,y)=>x>=x0&&x<x0+w&&y>=y0&&y<y0+h&&dentro(x,y);
  fora(x0,y0,w,h,(x,y)=>{if(!dentro(x,y))return;const k=clamp((y-y0)/h)*2;px(x,y,k<1?mistura(alto,meio,Math.floor(k*6+BAYER[(y&3)*4+(x&3)])/6):mistura(meio,horiz,Math.floor((k-1)*6+BAYER[(y&3)*4+(x&3)])/6))});
  for(let i=0;i<30;i++){const x=x0+acaso(i*3)*w|0,y=y0+acaso(i*5)*h*.7|0;if(noite>.3&&vale(x,y))px(x,y,[236,232,255],noite*Math.abs(Math.sin(t+i)))}
  const astro=(u,r,cor)=>{const cx=x0-r+u*(w+2*r),cy=y0+h+r-Math.sin(Math.PI*u)*h*.9;fora(cx-r|0,cy-r|0,2*r+2,2*r+2,(x,y)=>{if(Math.hypot(x-cx,y-cy)<=r&&vale(x,y))px(x,y,cor)})};
  const s=(p+.03)/.53,l=(p-.45)/.55;if(s<1)astro(s,6,[255,222,150]);if(l>0)astro(l,5,mistura([232,236,250],[255,170,140],augeDe()))}
function velaDe(x,y,alt,aceso,s){ret(x,y-alt,3,alt,[232,222,198]);ret(x+2,y-alt,1,alt,[168,152,128]);
  if(!aceso){px(x+1,y-alt-1,[50,36,30]);return}const h=3+(acaso(q+s)*2|0);lume(x+1,y-alt-2,13+batidaDe()*4,OURO,.45,true);
  ret(x,y-alt-h+1,3,h-1,BRASA);ret(x+1,y-alt-h,1,h,OURO);ret(x+1,y-alt-2,1,2,CLARO)}

/* ---------- bichos músicos: desenhados em camadas, com contorno automático ---------- */
const BICHOS=[
 {n:'raposa',pelo:'#e0712f',claro:'#f7e3c2',roupa:'#2f6b52',orelha:'ponta',som:'alaude'},
 {n:'gato',pelo:'#55506a',claro:'#d9d2e0',roupa:'#a82f45',orelha:'ponta',som:'flauta'},
 {n:'sapo',pelo:'#5da04a',claro:'#d9e89a',roupa:'#c8862a',orelha:'olhos',som:'tambor'},
 {n:'coruja',pelo:'#8a5a3c',claro:'#ecd6ae',roupa:'#3f4f9a',orelha:'tufo',som:'sino'},
 {n:'urso',pelo:'#a06a44',claro:'#ebc99c',roupa:'#6a3a7c',orelha:'redonda',som:'alaude'},
 {n:'coelho',pelo:'#e8e2da',claro:'#ffffff',roupa:'#2c6a8a',orelha:'longa',som:'flauta'}];
function bicho(i,passo,so){const B=BICHOS[i%6],S=32,g=Array(S*S).fill(null);
  const p1=(x,y,c)=>{x=Math.round(x);y=Math.round(y);if(x>=0&&x<S&&y>=0&&y<S)g[y*S+x]=c};
  const el=(cx,cy,rx,ry,c,sombra=true)=>{for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const u=(x-cx)/rx,v=(y-cy)/ry;if(u*u+v*v<=1)p1(x,y,sombra&&u*.7+v*.8>.55?tom(c,.74):sombra&&u*.7+v*.8<-.75?tom(c,1.18):c)}};
  const rt=(x,y,w,h,c)=>{for(let j=0;j<h;j++)for(let k=0;k<w;k++)p1(x+k,y+j,c)};
  const pelo=hex(B.pelo),claro=hex(B.claro),roupa=hex(B.roupa),b=passo?1:0,ouro=[240,194,80],tinta=[34,20,30];
  if(B.orelha==='ponta')for(let k=0;k<8;k++){const w=1+k*.75|0;rt(8-(w>>1),3+b+k,w,1,pelo);rt(23-(w>>1),3+b+k,w,1,pelo);if(k>2){rt(8-((w-3)>>1),3+b+k,Math.max(0,w-3),1,[236,150,160]);rt(23-((w-3)>>1),3+b+k,Math.max(0,w-3),1,[236,150,160])}}
  if(B.orelha==='redonda'){el(8,8+b,4,4,pelo);el(23,8+b,4,4,pelo);el(8,8+b,2,2,claro,false);el(23,8+b,2,2,claro,false)}
  if(B.orelha==='longa'){el(11,5+b,2.4,7,pelo);el(20,5+b,2.4,7,pelo);el(11,5+b,.9,5,[240,160,175],false);el(20,5+b,.9,5,[240,160,175],false)}
  if(B.orelha==='tufo'){for(let k=0;k<5;k++){rt(6+k,6+b+k,3,1,pelo);rt(23-k,6+b+k,3,1,pelo)}}
  if(!so){el(16,26,7.5,6,roupa);rt(10,29,4,3,tom(pelo,.8));rt(18,29,4,3,tom(pelo,.8))}
  el(16,15+b,10.5,8.5,pelo);
  if(B.orelha==='olhos'){el(10,8+b,4,4,pelo);el(22,8+b,4,4,pelo)}
  if(B.n==='coruja'){el(12,15+b,4.6,4.6,claro,false);el(20,15+b,4.6,4.6,claro,false)}else el(16,19+b,7,4.2,claro,false);
  const oy=B.orelha==='olhos'?8:14;
  [[11,oy],[20,B.orelha==='olhos'?8:14]].forEach(([x,y],k)=>{if(B.orelha==='olhos')x=k?21:9;
    if(q%34<2){rt(x,y+1+b,2,1,tinta)}else{rt(x,y-1+b,2,3,tinta);p1(x,y-1+b,[255,255,255])}});
  rt(8,18+b,2,1,[238,128,128]);rt(22,18+b,2,1,[238,128,128]);
  if(B.n==='coruja'){rt(15,18+b,2,2,ouro);p1(15,20+b,ouro)}
  else if(B.n==='sapo'){rt(12,20+b,8,1,tinta);p1(11,19+b,tinta);p1(20,19+b,tinta)}
  else{rt(15,17+b,2,1,tinta);p1(15,19+b,tinta);p1(16,19+b,tinta);p1(14,20+b,tinta);p1(17,20+b,tinta)}
  if(!so&&B.som==='alaude'){el(12,27,4.5,3.8,[206,132,62]);el(12,27,1.3,1.3,tinta,false);for(let k=0;k<11;k++)rt(15+k,26-(k>>1),1,2,[110,70,40]);rt(25,19,2,3,[80,50,30]);el(13+b,25,1.8,1.6,pelo);el(21,23,1.8,1.6,pelo)}
  if(!so&&B.som==='flauta'){rt(9,23,15,2,[214,220,232]);for(let k=12;k<22;k+=3)p1(k,23,tinta);el(12,25+b,2,1.6,pelo);el(20,25-b,2,1.6,pelo)}
  if(!so&&B.som==='tambor'){el(16,27,7,4,[170,44,48]);el(16,24.5,7,1.6,[240,228,200],false);for(let k=10;k<23;k+=4)rt(k,27,1,3,ouro);el(9,21+b*3,1.8,1.8,pelo);el(23,24-b*3,1.8,1.8,pelo)}
  if(!so&&B.som==='sino'){for(let k=0;k<6;k++)rt(14-(k>>1),22+k+b,5+(k>>1)*2,1,ouro);rt(11,28+b,11,1,tom(ouro,.7));rt(16,29+b,2,2,tom(ouro,.7));el(16,22+b,2,1.6,pelo)}
  const s=g.slice();for(let y=0;y<S;y++)for(let x=0;x<S;x++)if(!g[y*S+x]&&[[1,0],[-1,0],[0,1],[0,-1]].some(([a,c])=>x+a>=0&&x+a<S&&y+c>=0&&y+c<S&&g[(y+c)*S+x+a]))s[y*S+x]=[20,12,22];
  return s}
function carimba(s,x,y,luz=1){for(let j=0;j<32;j++)for(let i=0;i<32;i++){const c=s[j*32+i];if(c)px(x+i,y+j,tom(c,luz))}}
function retratoDe(i){const cv=document.createElement('canvas');cv.width=cv.height=34;const x=cv.getContext('2d'),fundo=['#24503f','#5c1e30','#6b4a17','#2c3668','#46265a','#1d4a60'][i%6];
  for(let j=-16;j<=16;j++){const m=Math.floor(Math.sqrt(272-j*j));x.fillStyle=fundo;x.fillRect(17-m,17+j,m*2,1)}
  bicho(i,tocando&&((q/3|0)+i)%2).forEach((c,k)=>{if(c){x.fillStyle=`rgb(${c.map(v=>v|0)})`;x.fillRect(1+k%32,1+(k/32|0),1,1)}});
  for(let j=-17;j<17;j++)for(let i=-17;i<17;i++){const r=Math.hypot(i+.5,j+.5);if(r>14.4&&r<17){x.fillStyle=r>16||r<15?'#1a0a10':j<0?'#f4d993':'#a67c34';x.fillRect(17+i,17+j,1,1)}}return cv}

/* ---------- álbuns: a galeria ---------- */
const misto=(c,k)=>`rgb(${c.map(v=>v*k|0)})`;
/* degradê pontilhado entre várias cores, de cima para baixo */
function faixas(x,y,w,h,cores){for(let j=0;j<h;j++)for(let i=0;i<w;i++){const k=j/Math.max(1,h-1)*(cores.length-1),n=Math.min(cores.length-2,k|0);px(x+i,y+j,ponto(x+i,y+j,k-n)?cores[n+1]:cores[n])}}

/* a moldura entalhada: sombra na parede, cordão, chanfro, contas, cantos, coroa e plaqueta */
function moldura(x,y,w,h,pintura){const L=[252,224,140],M=[196,152,72],E=[124,88,40],T=[22,12,16];
  const X=x-6,Y=y-6,A=w+12,B=h+12,cx=x+(w>>1);
  ret(X+3,Y+4,A,B,[8,4,12],.45);
  linha(cx-1,21,X+4,Y,[120,100,70]);linha(cx,21,X+A-5,Y,[120,100,70]);ret(cx-1,20,3,3,L);px(cx,21,E);
  ret(X,Y,A,B,T);
  for(let k=1;k<=4;k++){const cima=[M,L,M,E][k-1],baixo=[E,M,E,M][k-1];
    ret(X+k,Y+k,A-2*k,1,cima);ret(X+k,Y+k,1,B-2*k,cima);ret(X+k,Y+B-1-k,A-2*k,1,baixo);ret(X+A-1-k,Y+k,1,B-2*k,baixo)}
  for(let i=X+7;i<X+A-7;i+=3){px(i,Y+2,L);px(i,Y+B-3,M)}
  for(let j=Y+7;j<Y+B-7;j+=3){px(X+2,j,L);px(X+A-3,j,M)}
  ret(x-1,y-1,w+2,h+2,T);pintura(x,y,w,h);ret(x,y,w,1,[10,6,12],.45);ret(x,y,1,h,[10,6,12],.35);
  [[X-1,Y-1],[X+A-4,Y-1],[X-1,Y+B-4],[X+A-4,Y+B-4]].forEach(([a,e])=>{ret(a+1,e,3,5,T);ret(a,e+1,5,3,T);ret(a+1,e+1,3,3,L);px(a+2,e+2,[160,40,44]);px(a+3,e+3,E)});
  ret(cx-4,Y-2,9,3,T);ret(cx-3,Y-1,7,2,M);ret(cx-2,Y-2,5,1,L);ret(cx-1,Y-3,3,1,L);px(cx,Y-1,[160,40,44]);
  ret(cx-6,Y+B+2,12,5,T);ret(cx-5,Y+B+3,10,3,M);ret(cx-5,Y+B+3,10,1,L);for(let i=-3;i<4;i+=2)px(cx+i,Y+B+4,E)}

/* quadro 1: o vale do castelo ao entardecer */
function pVale(x,y,w,h){const R=(a,b,l,e,c)=>ret(x+a,y+b,l,e,c);
  faixas(x,y,w,22,[[58,52,100],[132,70,112],[216,104,96],[250,168,104],[255,214,140]]);
  disco2(x+31,y+15,4,[255,238,180]);R(2,5,11,1,[196,110,120]);R(5,4,6,1,[222,134,124]);R(27,8,13,1,[232,140,110]);R(31,7,6,1,[250,172,120]);
  for(let i=0;i<w;i++){const a=Math.round(19-Math.max(0,9-Math.abs(i-10)*.7)-Math.max(0,6-Math.abs(i-41)*.6));R(i,a,1,24-a,[140,82,122]);if(i<=10||(i>=36&&i<=41))px(x+i,y+a,[232,150,130])}
  for(let i=0;i<w;i++){const a=Math.round(24-Math.max(0,8-Math.abs(i-18)*.55)+Math.sin(i*.5));R(i,a,1,h-a,[82,52,90]);px(x+i,y+a,[134,80,108])}
  const k=[44,26,52];R(15,11,7,7,k);R(13,8,3,11,k);R(21,6,4,13,k);tri([x+12,y+8],[x+14,y+4],[x+16,y+8],k);tri([x+20,y+6],[x+22,y+1],[x+25,y+6],k);R(16,10,1,1,k);R(18,10,1,1,k);
  [[14,11],[18,14],[22,9],[23,13]].forEach(([a,b])=>R(a,b,1,2,[255,214,110]));
  for(let j=25;j<h;j++){const m=1+(j-25)*.9,c=27+Math.sin((j-25)*.55)*4;for(let i=c-m|0;i<c+m;i++)if(i>=0&&i<w)px(x+i,y+j,j%3===0&&Math.abs(i-c)<m*.5?[255,206,136]:[198,110,112])}
  R(0,31,15,h-31,[48,42,58]);R(36,30,w-36,h-30,[48,42,58]);
  [[3,21,13],[8,25,10],[40,20,14],[35,26,8]].forEach(([a,b,c])=>{for(let j=0;j<c;j++){const m=(j*.34+(j%3)*.5)|0;R(a-m,b+j,m*2+1,1,[24,28,38]);if(m>1)px(x+a-m,y+b+j,[60,66,70])}R(a,b+c,1,2,[24,18,24])});
  [[18,6],[37,4]].forEach(([a,b])=>{px(x+a,y+b,k);px(x+a-1,y+b-1,k);px(x+a+1,y+b-1,k)})}

/* quadro 2: o retrato do cavaleiro */
function pCavaleiro(x,y,w,h){const R=(a,b,l,e,c)=>ret(x+a,y+b,l,e,c),aco=[150,160,182],luz=[220,228,240],som=[86,92,120],T=[24,18,28],ouro=[232,188,90];
  R(0,0,w,h,[30,52,50]);disco2(x+12,y+12,11,[44,72,66]);disco2(x+12,y+11,7,[58,90,78]);R(0,30,w,h-30,[24,40,40]);
  tri([x+9,y+7],[x+3,y+1],[x+17,y+2],[176,38,46]);R(3,2,3,9,[176,38,46]);R(2,7,2,7,[132,24,38]);R(8,2,6,2,[222,70,62]);R(4,3,2,4,[222,70,62]);
  tri([x+1,y+h-1],[x+6,y+22],[x+10,y+h-1],[132,24,38]);tri([x+23,y+h-1],[x+18,y+22],[x+14,y+h-1],[132,24,38]);
  elipse(x+12,y+13,6,7,aco);R(6,13,13,8,aco);R(16,9,3,12,som);R(8,8,2,5,luz);R(12,6,1,8,luz);
  R(6,13,13,1,ouro);R(7,15,11,2,T);R(12,14,1,8,ouro);px(x+9,y+15,[255,214,120]);for(let i=8;i<17;i+=2){px(x+i,y+19,T);px(x+i,y+21,som)}
  R(8,22,9,2,som);R(5,24,15,h-24,aco);R(16,24,4,h-24,som);
  elipse(x+4,y+27,4,4,aco);elipse(x+20,y+27,4,4,som);R(2,24,4,1,luz);px(x+3,y+27,ouro);px(x+20,y+27,ouro);
  R(5,24,15,1,ouro);tri([x+9,y+25],[x+15,y+25],[x+12,y+h-1],[176,38,46]);R(11,27,3,1,ouro);R(12,26,1,4,ouro);R(7,25,1,h-25,luz)}

/* quadro 3: o corvo e a lua */
function pCorvo(x,y,w,h){const R=(a,b,l,e,c)=>ret(x+a,y+b,l,e,c),k=[14,10,22];
  faixas(x,y,w,h,[[22,26,56],[38,48,92],[62,78,122]]);disco2(x+8,y+7,5,[228,230,214]);disco2(x+6,y+5,1,[190,196,190]);px(x+10,y+9,[190,196,190]);
  [[1,2],[12,1],[2,11],[13,13]].forEach(([a,b])=>px(x+a,y+b,[240,236,255]));
  elipse(x+7,y+10,3,3,k);disco2(x+9,y+7,2,k);R(11,7,2,1,[240,190,80]);px(x+9,y+6,[255,80,60]);tri([x+6,y+9],[x+1,y+15],[x+6,y+13],k);R(5,9,3,1,[70,70,120]);
  R(7,13,1,2,k);R(9,13,1,2,k);R(0,15,w,1,k);R(3,16,4,1,k);R(10,14,4,1,k);px(x+13,y+13,k);R(0,h-1,w,1,[20,18,34])}

/* ---------- o gato: um boneco de juntas; cada pose é uma lista de pontos, e as passagens interpolam ---------- */
const GC={base:[234,142,60],claro:[252,218,166],lista:[172,80,34],luz:[255,180,96],longe:[160,82,44],fora:[30,12,20],rosa:[236,128,132],olho:[176,236,110]};
const GL=64,GA=52,CHAO_GATO=132;
const misturaPose=(a,b,k)=>typeof a==='number'?a+(b-a)*k:Array.isArray(a)?a.map((v,i)=>misturaPose(v,b[i],k)):Object.fromEntries(Object.keys(a).map(n=>[n,misturaPose(a[n],b[n],k)]));
/* pernas, na ordem: traseira de lá, dianteira de lá, traseira de cá, dianteira de cá; [joelho x,y, pata x,y].
   pf: pata na frente da cabeça (lamber); rf: rabo na frente de tudo; esc: pernas escondidas sob o corpo */
const emPe=()=>({h:[16,22,6.6,6],c:[30,21.5,6.6,6],H:[38,14],L:[[21,29,18.5,33],[35,29,35.5,33],[16,29,13.5,33],[30,29,30.5,33]],T:[[11,20],[2,17],[5,4]],o:1,boca:0,lingua:0,rf:0,pf:0,esc:0});
/* passo de 16 desenhos: 11 no chão (a pata recua 1 px por desenho, o mesmo que o corpo avança) e 5 no ar */
const passoDe=k=>k<=10?[5-k,0]:[[-4,2],[-2,3],[0,4],[2,3],[4,1]][k-11];
function andando(f){const P=emPe(),sobe=(f%8>=2&&f%8<6)?-1:0;
  [8,12,0,4].forEach((fase,i)=>{const [dx,alto]=passoDe((f+fase)%16),tras=i%2===0,L=P.L[i],bx=L[2];
    L[2]=bx+dx;L[3]=33-alto;L[0]=bx+Math.round(dx/2)+(tras?3:-.5)+(alto?1:0);L[1]=29-Math.round(alto*.6)});
  P.h[1]+=sobe;P.c[1]+=((f+2)%8>=2&&(f+2)%8<6)?-1:0;P.H[1]+=((f+6)%8>=2&&(f+6)%8<6)?-1:0;
  const s=k=>Math.sin(f/16*2*Math.PI-k);P.T=[[11,20+sobe],[2+Math.round(s(0)*2),17+sobe],[5+Math.round(s(1.3)*4),4+Math.round(s(1.3))]];return P}
/* parado: o peito enche 1 px e o rabo balança de vez em quando */
const folego=T=>(T/3.2)%1<.45?1:0;
const abana=T=>{const k=(T%4.6)/1.4;return k<1?Math.round(Math.sin(k*2*Math.PI)*4):0};
function respira(P,b){P.h[1]-=b/2;P.h[3]+=b/2;P.c[1]-=b/2;P.c[3]+=b/2;P.H[1]-=b;return P}
const pisca=(T,n)=>(T*10|0)%n<2?0:1;
const POSES={
  passo0:()=>andando(0),
  pe:T=>{const P=emPe(),a=abana(T);P.T=[[11,20],[2,17],[5+a,4+Math.abs(a)/2]];P.o=pisca(T,37);return respira(P,folego(T))},
  senta:T=>{const a=abana(T);return respira({h:[19,25.5,8.4,7.4],c:[29,20.5,5.6,8],H:[33,9],L:[[28,29,27.5,33],[34,28,35.5,33],[25,28,22.5,33],[29,28,30.5,33]],
    T:[[13,29],[1,36],[11+a,32-Math.abs(a)]],o:pisca(T,41),boca:0,lingua:0,rf:0,pf:0,esc:0},folego(T))},
  lambe:T=>{const P=POSES.senta(T),sobe=(T*10|0)%8<4?0:2;P.H=[33,12+sobe];P.L[3]=[39,29,42.5,19+sobe];P.o=0;P.lingua=sobe?0:1;P.pf=1;return P},
  espreguica:T=>({h:[15,17,6.4,6],c:[30,26,7.2,4.8],H:[38,22],L:[[22,25,18.5,33],[41,31,47.5,33],[17,25,13.5,33],[37,31,43.5,33]],T:[[10,14],[3,8],[9+abana(T),1]],o:0,boca:1,lingua:0,rf:0,pf:0,esc:0}),
  /* deitado: esfinge, cabeça erguida, olhos abertos, patas da frente esticadas e rabo para trás */
  deitado:T=>{const a=abana(T);return respira({h:[18,27,8.6,6],c:[29,25.5,7,7],H:[36,13],L:[[22,31,27.5,33],[37,31,47.5,33],[14,29,22.5,33],[34,31,43.5,33]],
    T:[[11,30],[5,34],[1,32-Math.abs(a)*2]],o:pisca(T,43),boca:0,lingua:0,rf:0,pf:0,esc:0},folego(T))},
  /* dormindo: enrolado numa bola, cabeça baixa e o rabo dando a volta até cobrir o focinho */
  dorme:T=>{const a=abana(T*.6)/3;return respira({h:[20,24,10.4,9],c:[29,26,9,7],H:[35,25],L:[[24,30,26,32],[32,30,34,32],[22,30,24,32],[30,30,32,32]],
    T:[[11,27],[31,43],[43,23-Math.round(a)]],o:0,boca:0,lingua:0,rf:1,pf:0,esc:1},folego(T*.8))}
};
/* de uma pose para outra: cada pata fica plantada até a sua vez e então dá um passo, levantando do chão */
function passagem(A,B,k){const P=misturaPose(A,B,suave(0,1,k));
  P.L.forEach((l,i)=>{const a=A.L[i],b=B.L[i];if(Math.abs(b[2]-a[2])<=1.5)return;const v=clamp((k-[0,.3,.15,.45][i])/.55);
    l[0]=lerp(a[0],b[0],v);l[1]=lerp(a[1],b[1],v);l[2]=Math.round(lerp(a[2],b[2],v)-.5)+.5;l[3]=Math.round(lerp(a[3],b[3],v)-(v>0&&v<1?Math.sin(Math.PI*v)*3:0))});return P}
function carimbaGato(g,X,dir){for(let j=0;j<GA;j++)for(let i=0;i<GL;i++){const c=g[j*GL+i];if(c){const x=i-6;px(X-26+(dir>0?x:51-x),CHAO_GATO-33+j-8,c)}}}
function novaFolha(){const g=Array(GL*GA).fill(null);
  const p1=(x,y,c)=>{x=Math.round(x)+6;y=Math.round(y)+8;if(x>=0&&x<GL&&y>=0&&y<GA)g[y*GL+x]=c};
  const oval=(cx,cy,rx,ry,cor)=>{for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const u=(x-cx)/rx,v=(y-cy)/ry;if(u*u+v*v<=1.05)p1(x,y,typeof cor==='function'?cor(x,y,u,v):cor)}};
  const osso=(ax,ay,bx,by,r0,r1,cor)=>{const m=Math.max(r0,r1),dx=bx-ax,dy=by-ay,n=dx*dx+dy*dy||1;
    for(let y=Math.floor(Math.min(ay,by)-m);y<=Math.max(ay,by)+m;y++)for(let x=Math.floor(Math.min(ax,bx)-m);x<=Math.max(ax,bx)+m;x++){const k=clamp(((x-ax)*dx+(y-ay)*dy)/n);if(Math.hypot(x-ax-k*dx,y-ay-k*dy)<=lerp(r0,r1,k))p1(x,y,cor)}};
  const rabo=([a,b,c],cor)=>{let ant=a;for(let i=1;i<=18;i++){const k=i/18,q1=[0,1].map(n=>(1-k)*(1-k)*a[n]+2*(1-k)*k*b[n]+k*k*c[n]);osso(ant[0],ant[1],q1[0],q1[1],1.8,1.6,i>15?GC.claro:(i%4===0?GC.lista:cor));ant=q1}};
  const contorna=()=>{const s=g.slice();for(let y=0;y<GA;y++)for(let x=0;x<GL;x++)if(!s[y*GL+x]&&[[1,0],[-1,0],[0,1],[0,-1]].some(([a,b])=>x+a>=0&&x+a<GL&&y+b>=0&&y+b<GA&&s[(y+b)*GL+x+a]))g[y*GL+x]=GC.fora};
  const risco=(x,y)=>{const i=Math.round(x)+6,j=Math.round(y)+8;if(i>=0&&i<GL&&j>=0&&j<GA&&g[j*GL+i]&&g[j*GL+i]!==GC.fora)g[j*GL+i]=GC.fora};
  const junta=o=>o.g.forEach((c,i)=>{if(c)g[i]=c});
  return{g,p1,oval,osso,rabo,contorna,risco,junta}}
/* de lado, olhando para a direita */
function gatoDeLado(P){const F=novaFolha(),{p1,oval,osso,rabo}=F,[hx,hy,hrx,hry]=P.h,[cx,cy,crx,cry]=P.c,[Hx,Hy]=P.H,enrolado=P.esc>.5;
  const perna=(i,cor,pata)=>{const [jx,jy,x,y]=P.L[i],tras=i%2===0,ax=tras?hx+1:cx+.5,ay=tras?hy+1:cy+1;
    osso(ax,ay,jx,jy,tras?3.2:2.3,1.35,cor);osso(jx,jy,x,y-.8,1.25,1.1,cor);for(let k=-.5;k<3;k++){p1(x+k,y,pata);if(k<2)p1(x+k,y-1,pata)}};
  if(!enrolado){perna(0,GC.longe,GC.longe);perna(1,GC.longe,GC.longe)}F.contorna();
  if(P.rf<=.5)rabo(P.T,GC.base);
  const pelo=(x,y,u,v)=>{const l=(x-Math.round(hx)+50)%5;return v>.55?GC.claro:v<-.66?(l<2?GC.lista:GC.luz):v<.05&&l===0?GC.lista:GC.base};
  osso(hx,hy,cx,cy,Math.min(hry,cry)-.4,Math.min(hry,cry)-.4,GC.base);oval(hx,hy,hrx,hry,pelo);oval(cx,cy,crx,cry,pelo);
  if(!enrolado){osso(cx+1,cy-1,Hx-1,Hy+1,3.8,3.3,GC.base);oval(cx+2.5,cy+2,3.4,3,GC.claro)}
  F.contorna();
  if(!enrolado){const antes=F.g.slice();perna(2,GC.base,GC.claro);perna(3,GC.base,GC.claro);
    /* risco escuro em volta das pernas da frente, para separar das de trás e desenhar a coxa */
    for(let j=1;j<GA-1;j++)for(let i=1;i<GL-1;i++)if(antes[j*GL+i]===GC.longe&&F.g[j*GL+i]===GC.longe&&[1,-1].some(s=>F.g[j*GL+i+s]!==antes[j*GL+i+s]))F.g[j*GL+i]=GC.fora;
    for(let a=.5;a<2.7;a+=.17)F.risco(hx+Math.cos(a+1.1)*4.6,hy+Math.sin(a+1.1)*4)}
  else for(let a=-1.9;a<1.25;a+=.1)F.risco(hx+Math.cos(a)*7,hy+1+Math.sin(a)*6.4);
  /* cabeça por cima, com o próprio contorno */
  const cab=novaFolha(),X=Math.round(Hx),Y=Math.round(Hy);
  const orelha=(x,y)=>{for(let k=0;k<5;k++)for(let i=0;i<=k;i++)cab.p1(x+i-Math.floor(k/2),y+k,k>1&&i>0&&i<k?GC.rosa:GC.base)};
  orelha(X-3,Y-9);orelha(X+4,Y-9);
  cab.oval(X,Y,6.5,5.4,(x,y,u,v)=>v<-.55&&(x-X+40)%3===0?GC.lista:v<-.75?GC.luz:GC.base);
  cab.oval(X-5,Y+1,2,2.6,GC.base);cab.oval(X+4,Y+2,3.4,2.2,GC.claro);cab.contorna();
  if(P.o>.5){for(let j=-2;j<=0;j++){cab.p1(X+1,Y+j,GC.olho);cab.p1(X+2,Y+j,GC.fora);cab.p1(X+3,Y+j,j===-2?GC.fora:GC.olho)}cab.p1(X+1,Y-2,[255,255,230])}
  else{[0,1,2,3].forEach(i=>cab.p1(X+i,Y-(i===0||i===3?1:0),GC.fora))}
  cab.p1(X+6,Y+1,GC.rosa);cab.p1(X+7,Y+1,GC.rosa);cab.p1(X+6,Y+3,GC.fora);cab.p1(X+5,Y+4,GC.fora);
  if(P.boca>.6){[[4,3],[5,3],[4,5],[5,5],[3,4],[6,4]].forEach(([a,b])=>cab.p1(X+a,Y+b,GC.fora));cab.p1(X+4,Y+4,GC.rosa);cab.p1(X+5,Y+4,GC.rosa)}
  F.junta(cab);
  [[8,2],[9,1],[8,4],[9,5]].forEach(([a,b])=>F.p1(X+a,Y+b,[236,222,206]));
  /* o que passa na frente de tudo: o rabo de quem dorme e a pata que se lambe */
  const frente=novaFolha();
  if(P.rf>.5){frente.rabo(P.T,[212,112,44]);frente.contorna()}
  if(P.pf>.5){const [jx,jy,x,y]=P.L[3];frente.osso(cx+2,cy+3,jx,jy,2,1.5,GC.base);frente.osso(jx,jy,x,y,1.5,1.4,GC.base);frente.oval(x,y,2.1,1.9,GC.claro);frente.contorna();if(P.lingua>.5){frente.p1(x-2,y-2,GC.rosa);frente.p1(x-3,y-2,GC.rosa);frente.p1(x-2,y-3,GC.rosa)}}
  F.junta(frente);
  return F.g}
/* de frente, no meio da virada */
function cabecaDeFrente(Hx,Hy){const c=novaFolha();
  [[-5,-1],[5,1]].forEach(([dx,l])=>{for(let k=0;k<5;k++)for(let i=0;i<=k;i++)c.p1(Hx+dx+(l<0?i-Math.floor(k/3):-i+Math.floor(k/3)),Hy-9+k,k>1&&i>0&&i<k?GC.rosa:GC.base)});
  c.oval(Hx,Hy,7.6,5.6,(x,y,u,v)=>v<-.55&&Math.abs(x-Math.round(Hx))%3===0?GC.lista:GC.base);c.oval(Hx,Hy+2.5,3.8,2.4,GC.claro);c.contorna();
  [-4,2].forEach(dx=>{for(let j=-2;j<=0;j++){c.p1(Hx+dx,Hy+j,GC.olho);c.p1(Hx+dx+1,Hy+j,dx<0?GC.fora:GC.fora);c.p1(Hx+dx+2,Hy+j,GC.olho)}c.p1(Hx+dx,Hy-2,[255,255,230])});
  c.p1(Hx,Hy+2,GC.rosa);c.p1(Hx-.6,Hy+2,GC.rosa);c.p1(Hx,Hy+3,GC.fora);c.p1(Hx-2,Hy+4,GC.fora);c.p1(Hx+1,Hy+4,GC.fora);return c.g}
function gatoVirando(passo){ /* 0: três quartos saindo, 1: de frente, 2: três quartos chegando */
  if(passo===1){const F=novaFolha();F.rabo([[30,27],[42,27],[37,9]],GC.base);F.contorna();
    F.oval(25.5,23.5,8,7.2,GC.base);F.oval(25.5,25,4.2,5,GC.claro);
    [19,32].forEach(x=>{F.oval(x,28,2.8,4.2,GC.base);F.osso(x,29,x,32,1.6,1.4,GC.claro);for(let i=-2;i<=2;i++)F.p1(x+i,33,GC.claro)});
    [22.5,28.5].forEach(x=>{F.osso(x,24,x,31.5,1.3,1.2,GC.base);for(let i=-1.5;i<2;i++){F.p1(x+i,32,GC.claro);F.p1(x+i,33,GC.claro)}});F.contorna();
    const c={g:cabecaDeFrente(25.5,14)};F.junta(c);return F.g}
  const P=emPe(),lado=passo?-1:1,aperta=x=>Math.round(25.5+(x-25.5)*.62*lado-.5)+.5;
  P.h[0]=aperta(P.h[0]);P.c[0]=aperta(P.c[0]);P.L.forEach(l=>{l[0]=aperta(l[0]);l[2]=aperta(l[2])});P.T.forEach(v=>v[0]=aperta(v[0]));
  const F=novaFolha();F.rabo(P.T,GC.base);
  P.L.forEach(([jx,jy,x,y],i)=>{const cor=i<2?GC.longe:GC.base;F.osso(i%2?P.c[0]:P.h[0],23,jx,jy,2.5,1.35,cor);F.osso(jx,jy,x,y-.8,1.25,1.1,cor);for(let k=-.5;k<2;k++){F.p1(x+k*lado,y,cor);F.p1(x+k*lado,y-1,cor)}});
  F.osso(P.h[0],P.h[1],P.c[0],P.c[1],5.8,6,GC.base);F.oval(P.c[0],23,4,3.6,GC.claro);F.contorna();
  F.junta({g:cabecaDeFrente(25.5+lado*5,13)});return F.g}
/* o roteiro da música inteira (75 s). Começa e termina dormindo no mesmo lugar, virado para o mesmo lado */
const VELOCIDADE=14; /* px por segundo: um desenho novo a cada pixel */
const ROTEIRO=(()=>{let t=0,x=40,dir=1,pose='dorme';const l=[];
  const poe=(o,d)=>{l.push({t0:t,t1:t+d,x,dir,...o});t+=d};
  const fica=d=>poe({tipo:'fica',pose},d);
  const passa=(para,d=.8)=>{poe({tipo:'passa',de:pose,para},d);pose=para};
  /* antes e depois de andar o corpo se ajeita, para nenhuma pata saltar de lugar; a distância é sempre de passos inteiros */
  const anda=n=>{passa('passo0',.4);poe({tipo:'anda',n},Math.abs(n)/VELOCIDADE);x+=n;pose='passo0';passa('pe',.4)};
  const vira=()=>{poe({tipo:'vira'},.6);dir=-dir};
  fica(3.5);passa('deitado',1);fica(.8);passa('espreguica',1.1);fica(1.1);passa('pe',1);
  anda(112);vira();anda(-64);passa('senta',1);fica(2.2);passa('lambe',.5);fica(4);passa('senta',.5);fica(1.4);passa('pe',.9);
  anda(-48);vira();anda(64);passa('espreguica',1);fica(1.2);passa('pe',1);
  vira();anda(-64);vira();passa('senta',1);fica(1.6);passa('deitado',1);fica(3);passa('dorme',1.4);fica(Math.max(1,75-t));return l})();
function gato(){const T=clamp(p)*75,s=ROTEIRO.find(s=>T<s.t1)||ROTEIRO[ROTEIRO.length-1],k=clamp((T-s.t0)/(s.t1-s.t0));
  let X=s.x,dir=s.dir,g,P=null,dorme=false;
  if(s.tipo==='anda'){const d=Math.min(Math.abs(s.n),Math.floor((T-s.t0)*VELOCIDADE+1e-6));X+=Math.sign(s.n)*d;dir=Math.sign(s.n);P=andando(d%16)}
  else if(s.tipo==='vira')g=gatoVirando(Math.min(2,k*3|0));
  else if(s.tipo==='passa'){const n=Math.round((s.t1-s.t0)*12);P=passagem(POSES[s.de](T),POSES[s.para](T),Math.min(n,Math.floor(k*n)+1)/n)}
  else{P=POSES[s.pose](T);dorme=s.pose==='dorme'}
  elipse(X,CHAO_GATO,dorme?18:17,2,[6,3,10],.62);
  carimbaGato(g||gatoDeLado(P),X,dir);
  if(dorme)for(let i=0;i<3;i++){const v=(T*.3+i/3)%1,n=v<.35?3:v<.7?4:5,a=Math.round(X+dir*(12+v*14)),b=Math.round(115-v*26),c=[232,228,255],al=1-v*.6;
    ret(a+1,b+1,n,1,[20,10,30],al*.6);ret(a,b,n,1,c,al);for(let j=1;j<n-1;j++)px(a+n-1-j,b+j,c,al);ret(a,b+n-1,n,1,c,al)}}

/* ---------- a sala ---------- */
function galeria(){const c=paleta(p),noite=noiteDe(),
  dia=clamp(Math.sin(Math.PI*clamp((p+.03)/.53))),luar=p>.45?Math.sin(Math.PI*clamp((p-.45)/.55)):0,
  amb=mistura([1,1,1],[1.14,1.06,.96],dia).map((v,i)=>v*lerp(1,[.74,.76,.94][i],noite)),
  A=cor=>cor.map((v,i)=>Math.min(255,v*amb[i])),
  sol=p<.5,u=sol?clamp((p+.03)/.53):clamp((p-.45)/.55),forca=sol?.14+dia*.2:.08+luar*.16,feixe=sol?mistura(c[2],[255,236,190],.35):[140,166,236];
  /* parede de pedra: blocos grandes e calmos, mais escuros no alto */
  for(let y=0;y<90;y++){const l=y/11|0,f=y<11?.62:y<22?.82:1,perto=A([66,54,76]),longe=A([56,45,68]);
    for(let x=0;x<W;x++){const bx=(x+(l%2)*14)%28,n=((x+(l%2)*14)/28|0)*5+l*11;let cor=acaso(n)<.3?longe:perto;
      if(y%11===0||bx===0)cor=A([43,33,52]);else if(y%11===1||bx===1)cor=A([72,60,83]);else if(acaso(x*7+y*13)<.02)cor=A([40,31,50]);px(x,y,tom(cor,f))}}
  /* friso e trilho dos quadros */
  ret(0,0,W,5,A([34,24,40]));ret(0,5,W,1,A([112,92,100]));ret(0,6,W,2,[14,8,20],.5);for(let x=3;x<W;x+=8)ret(x,1,4,3,A([48,36,55]));
  ret(0,20,W,1,A([150,116,62]));ret(0,21,W,1,A([80,56,34]));
  /* colunas que emolduram a janela */
  [62,126].forEach(x=>{ret(x+7,8,2,82,[12,6,18],.4);ret(x,8,7,82,A([96,82,104]));ret(x+1,8,2,82,A([132,116,134]));ret(x+5,8,2,82,A([62,50,74]));ret(x+3,14,1,72,A([74,62,86]));
    [[8,4],[84,6]].forEach(([y,h])=>{ret(x-2,y,11,h,A([112,96,116]));ret(x-2,y,11,1,A([168,150,160]));ret(x-2,y+h-1,11,1,A([48,38,60]))})});
  janela(c,noite,A,sol,u);
  /* lambri de madeira e rodapé */
  ret(0,90,W,14,A([84,50,36]));ret(0,90,W,1,A([176,124,82]));ret(0,91,W,1,A([128,84,56]));ret(0,92,W,1,A([40,22,22]));
  for(let x=2;x<W;x+=24){ret(x,94,20,7,A([66,38,30]));ret(x,94,20,1,A([40,22,22]));ret(x,94,1,7,A([40,22,22]));ret(x+1,100,19,1,A([128,82,54]));ret(x+19,95,1,6,A([128,82,54]))}
  ret(0,102,W,2,A([44,26,26]));
  /* chão de mármore em perspectiva, com o mesmo ponto de fuga da janela */
  for(let y=104;y<H;y++){const d0=y-62,lin=Math.floor((1/d0)/.0033),ant=Math.floor((1/(d0-1))/.0033);
    for(let x=0;x<W;x++){const col=Math.floor((x-97.5)/d0/.44+40),colE=Math.floor((x-98.5)/d0/.44+40);
      let cor=(col+lin)&1?[68,58,84]:[44,37,60];if(lin!==ant)cor=[92,80,106];else if(col!==colE)cor=(col+lin)&1?[84,73,100]:[56,48,74];
      px(x,y,A(y<106?tom(cor,.5):y<109?tom(cor,.78):cor))}}
  /* a mancha de luz da janela no chão: anda devagar, como o sol e a lua */
  for(let y=106;y<146;y++){const k=(y-106)/40,cx=97+(.5-u)*(26+k*86),m=15+k*14;if(y>=123&&y<=124)continue;
    for(let x=Math.ceil(cx-m);x<cx+m;x++){const v=(x-cx)/m;if(Math.abs(v)<.06||Math.abs(Math.abs(v)-.5)<.04)continue;px(x,y,feixe,Math.abs(v)>.88||k>.9?forca*.55:forca)}}
  if(sol&&dia>.15)[[-7,[204,60,56]],[0,[232,180,70]],[7,[64,140,180]]].forEach(([dx,cor])=>elipse(Math.round(97+(.5-u)*104+dx*1.4),139,4,2,cor,dia*.3));
  /* o facho no ar e a poeira dentro dele */
  for(let y=50;y<106;y++){const k=(y-50)/56,cx=97+(.5-u)*26*k,m=15+k*3;for(let x=Math.ceil(cx-m);x<cx+m;x++)px(x,y,feixe,forca*.22*k)}
  for(let i=0;i<16;i++){const k=(t*.015+acaso(i))%1;px(84+acaso(i+3)*26+Math.sin(t*.4+i)*3+(.5-u)*24*k,50+k*66,CLARO,.25+forca)}
  /* banco de veludo sob o quadro grande */
  elipse(36,111,23,3,[8,4,14],.5);[17,52].forEach(x=>{ret(x,102,3,9,A([92,58,36]));ret(x,102,1,9,A([168,120,70]))});ret(20,105,32,2,A([66,40,28]));
  ret(14,97,44,6,[40,10,20]);ret(15,97,42,4,A([150,34,46]));ret(15,97,42,1,A([206,70,70]));ret(15,101,42,1,A([214,166,82]));for(let x=19;x<56;x+=7)px(x,99,A([96,20,34]));
  /* pedestal com o vaso de rosas */
  elipse(153,111,13,2,[8,4,14],.5);ret(145,92,16,19,[26,18,32]);ret(147,93,12,17,A([118,104,124]));ret(147,93,3,17,A([162,148,164]));ret(155,93,4,17,A([78,66,90]));ret(143,89,20,4,A([140,124,142]));ret(143,89,20,1,A([196,180,188]));ret(144,108,18,3,A([112,98,118]));
  if(!window.SEM_VASO){elipse(153,84,5,5,A([44,92,108]));ret(151,78,5,3,A([44,92,108]));ret(150,77,7,1,A([214,166,82]));ret(150,81,2,4,A([108,168,180]));ret(149,86,9,1,A([214,166,82]));
  [[148,71],[153,67],[158,72],[154,73]].forEach(([x,y])=>{linha(153,78,x,y+1,A([60,100,60]));disco2(x,y,2,A([168,32,48]));px(x-1,y-1,A([232,92,92]));px(x,y,A([104,16,34]))});px(147,76,A([92,140,76]));px(159,77,A([92,140,76]));}
  /* castiçais: a chama se mexe, a luz na parede fica firme */
  const aceso=p>.36&&p<.95,baixa=Math.round(clamp((p-.36)/.55)*4);
  [68,128].forEach((x,n)=>{elipse(x,111,7,2,[8,4,14],.5);ret(x,82,1,28,[214,166,82]);ret(x+1,82,1,28,[120,86,40]);ret(x-3,109,8,2,[170,128,60]);ret(x-2,108,6,1,[232,190,100]);ret(x-1,95,4,2,[232,190,100]);ret(x-5,84,12,1,[190,146,70]);ret(x-5,81,1,3,[190,146,70]);ret(x+6,81,1,3,[190,146,70]);
    [[-6,0],[0,-3],[5,0]].forEach(([dx,dy],i)=>{const X=x+dx,Y=81+dy;ret(X-1,Y,4,1,[232,190,100]);const alt=8-baixa;ret(X,Y-alt,2,alt,[234,224,200]);ret(X+1,Y-alt,1,alt,[170,154,130]);
      if(!aceso){px(X,Y-alt-1,[60,44,34]);return}const h=(q+i*3+n*5)%7<2?4:3;ret(X,Y-alt-h,2,h,BRASA);ret(X,Y-alt-h+1,1,h-1,OURO);px(X,Y-alt-2,CLARO);px(X+((q+i)%9<3?1:0),Y-alt-h-1,BRASA)});
    if(aceso)lume(x,76-(8-baixa)/2,15,OURO,.3,true)});
  /* os quadros, por último e sempre iguais: nada neles acompanha o tempo */
  moldura(14,36,44,36,pVale);moldura(138,34,24,34,pCavaleiro);moldura(175,42,14,18,pCorvo);
  gato()}
/* o vitral: rosácea de cores e duas lancetas por onde se vê a hora do dia */
function janela(c,noite,A,sol,u){const arco=(x,y,x0,x1,y0,y1)=>{const r=x1-x0;return y>=y0?x>=x0&&x<=x1&&y<=y1:Math.hypot(x-x0,y-y0)<=r&&Math.hypot(x-x1,y-y0)<=r};
  const fora1=(x,y)=>arco(x,y,73,121,42,90),vao=(x,y)=>arco(x,y,77,117,42,88),T=[24,16,28];
  for(let y=0;y<92;y++)for(let x=72;x<=122;x++)if(fora1(x,y)){let cor=[150,134,150];if(!vao(x,y)){if((y>=42&&y%8===0)||(y<42&&(x+y*2)%11===0))cor=[84,70,94];else if(!fora1(x-1,y)||!fora1(x,y-1))cor=[190,174,182];else if(x>115)cor=[104,90,114];px(x,y,A(cor))}}
  ret(71,89,53,4,A([168,150,160]));ret(71,89,53,1,A([212,196,200]));ret(72,93,51,2,[14,8,20],.55);
  /* céu atrás do vidro: sol e lua passam devagar; as estrelas não piscam */
  const ax=72+u*50,ay=58-Math.sin(Math.PI*u)*30,astro=sol?[255,234,170]:mistura([232,236,250],[255,170,140],augeDe());
  for(let y=0;y<=88;y++)for(let x=77;x<=117;x++)if(vao(x,y)){const k=clamp(y/88)*2,n=Math.min(1,k|0),f=Math.floor((k-n)*5+BAYER[(y&3)*4+(x&3)])/5;
    let cor=mistura(c[n],c[n+1],clamp(f));const dd=Math.hypot(x-ax,y-ay);if(dd<=(sol?5.4:4.6))cor=astro;else if(dd<=8)cor=mistura(cor,astro,.3);
    else if(noite>.3&&acaso(x*31+y*17)<.025)cor=mistura(cor,[236,232,255],noite);px(x,y,cor)}
  /* rosácea */
  const claro=.55+.45*Math.max(1-noite,.25),VID=[[204,50,56],[236,184,72],[46,128,168],[80,150,98],[136,74,148],[232,128,50],[46,128,168],[236,184,72]];
  for(let j=-13;j<=13;j++)for(let i=-13;i<=13;i++){const r=Math.hypot(i,j);if(r>13.4)continue;const a=(Math.atan2(j,i)+Math.PI)/(Math.PI/4),n=Math.min(7,a|0),x=97+i,y=25+j;
    let cor=tom(VID[n],claro*(r<9?1.08:.86));if(r>12||Math.abs(r-9)<.6||Math.abs(r-3.6)<.6||(r>3.6&&Math.min(a%1,1-a%1)*r*.785<.6))cor=T;else if(r<3.6)cor=tom([255,214,110],claro);else if(i<0&&j<0&&r>5&&r<7)cor=mistura(cor,[255,255,240],.35);px(x,y,cor)}
  /* lancetas com chumbo em losango e debrum colorido */
  for(let y=34;y<=88;y++)for(let x=77;x<=117;x++){if(!vao(x,y)||Math.hypot(x-97,y-25)<=13.4)continue;
    const esq=x<97,x0=esq?79:99,x1=esq?95:115,dentro=arco(x,y,x0,x1,52,86),borda=dentro&&arco(x,y,x0+3,x1-3,52,83);
    if(!dentro){if(arco(x,y,x0-1,x1+1,52,87)||x===97||y>86)px(x,y,T);else if(y<52&&(x+y)%5===0)px(x,y,T);continue}
    if(!borda){px(x,y,(x+y)%6===0?T:tom(VID[((y/6|0)+(esq?0:3))%8],claro),.92)}
    else if(!arco(x,y,x0+4,x1-4,52,82))px(x,y,T);else if((x+y)%10===0||(x-y+200)%10===0)px(x,y,T,.8)}
  ret(96,38,3,51,T);ret(97,38,1,51,A([130,114,132]))}

/* ---------- artistas: o salão dos bichos músicos ---------- */
/* boneco articulado: rabo, pernas, tronco, cabeça, instrumento e braços, cada um numa camada com contorno.
   A folha mede 72x68, o meio é x=36 e o chão é y=64. Tudo anda em pixel inteiro. */
const PASSO=[[-3,2],[-2,3],[-1,4],[0,4],[1,3],[2,2],[3,1]];
const luzDe=c=>(x,y,u,v)=>u*.6+v*.8>.62?tom(c,.76):u*.6+v*.8<-.78?tom(c,1.16):c;
const junta=(F,G)=>G.g.forEach((c,i)=>{if(c)F.g[i]=c});
const traco=(G,ax,ay,bx,by,r,cor)=>{const n=Math.max(1,Math.ceil(Math.hypot(bx-ax,by-ay)));for(let k=0;k<=n;k++)G.oval(Math.round(lerp(ax,bx,k/n)),Math.round(lerp(ay,by,k/n)),r,r,cor)};
const risco=(G,ax,ay,bx,by,cor)=>{const n=Math.max(1,Math.abs(Math.round(bx-ax)),Math.abs(Math.round(by-ay)));for(let k=0;k<=n;k++)G.p1(lerp(ax,bx,k/n),lerp(ay,by,k/n),cor)};

/* a cabeça: fx vira o rosto (3/4), fy abaixa o rosto na reverência */
function cabecaMusico(H,i,hx,hy,o){const B=BICHOS[i],pelo=hex(B.pelo),claro=hex(B.claro),tinta=[34,20,30],rosa=[236,140,150],ouro=[244,200,86],
    fx=o.fx,y0=hy+o.fy,ex=-Math.round(fx/3),tw=o.orelha;
  if(B.n==='raposa'||B.n==='gato'){
    [[-1,0],[1,tw]].forEach(([s,w])=>{H.poli([[hx+ex+s*12,hy-2],[hx+ex+s*(10+w),hy-15+w*2],[hx+ex+s*2,hy-8]],s<0?tom(pelo,1.08):pelo);
      H.poli([[hx+ex+s*10,hy-5],[hx+ex+s*(9+w),hy-12+w*2],[hx+ex+s*5,hy-7]],rosa);
      if(B.n==='raposa'){H.rt(hx+ex+s*(10+w)-1,hy-15+w*2,3,2,[84,36,30])}})}
  if(B.n==='urso')[[-1,0],[1,tw]].forEach(([s,w])=>{H.oval(hx+ex+s*9,hy-8-w,4.4,4.4,luzDe(pelo));H.oval(hx+ex+s*9,hy-8-w,2,2,claro)});
  if(B.n==='coruja')[[-1,0],[1,tw]].forEach(([s,w])=>H.poli([[hx+ex+s*11,hy-4],[hx+ex+s*(12+w),hy-14-w],[hx+ex+s*4,hy-9]],tom(pelo,.85)));
  if(B.n==='sapo'){[-1,1].forEach(s=>H.oval(hx+s*7+Math.round(fx*.6),hy-6,5,5,luzDe(pelo)));H.oval(hx,hy+1,12.5,8,luzDe(pelo))}
  else H.oval(hx,hy,B.n==='urso'?11.5:11,B.n==='coruja'||B.n==='urso'?10:9.4,luzDe(pelo));
  if(B.n==='raposa'||B.n==='gato')[-1,1].forEach(s=>H.poli([[hx+s*9,hy+1],[hx+s*15,hy+6],[hx+s*6,hy+8]],B.n==='raposa'?claro:pelo));
  let olhos=[[hx-5+fx,y0-1],[hx+4+fx,y0-1]],boca=[hx+fx,y0+7];
  if(B.n==='raposa'){[-1,1].forEach(s=>H.oval(hx+s*5+fx,y0+5,5.4,3.6,claro));H.oval(hx+fx,y0+5,4,4,claro);H.rt(hx-1+fx,y0+2,3,2,tinta);H.p1(hx+fx,y0+4,tinta);boca=[hx+fx,y0+7];
    /* chapeuzinho com pena */
    traco(H,hx+3+ex,hy-10,hx+10+ex,hy-17-tw,1,[214,62,62]);H.p1(hx+10+ex,hy-18-tw,[255,150,120]);
    H.oval(hx+ex,hy-9,6,2.6,[47,107,82]);H.rt(hx-4+ex,hy-12,8,3,[58,130,98]);H.rt(hx-6+ex,hy-8,13,1,ouro)}
  if(B.n==='gato'){H.oval(hx+fx,y0+5,5.5,3.4,claro);H.rt(hx-1+fx,y0+3,3,1,rosa);H.p1(hx+fx,y0+4,rosa);boca=[hx+fx,y0+7];
    [-1,1].forEach(s=>{H.rt(hx+fx+(s<0?-14:11),y0+3,4,1,[232,226,240]);H.rt(hx+fx+(s<0?-13:10),y0+6,4,1,[232,226,240])});
    H.poli([[hx-9+ex,hy-9],[hx-14+ex,hy-12],[hx-13+ex,hy-6]],[220,60,90]);H.poli([[hx-9+ex,hy-9],[hx-5+ex,hy-13],[hx-4+ex,hy-8]],[220,60,90]);H.rt(hx-10+ex,hy-10,2,2,ouro)}
  if(B.n==='sapo'){olhos=[];[-1,1].forEach(s=>{const x=hx+s*7+Math.round(fx*.6);H.oval(x,hy-7,3.4,3.4,[246,244,226]);
      if(o.olhos==='a'){H.rt(x-1+Math.sign(fx),hy-8,2,3,tinta);H.p1(x-1+Math.sign(fx),hy-8,[255,255,255])}else if(o.olhos==='h'){H.p1(x-2,hy-6,tinta);H.rt(x-1,hy-7,3,1,tinta);H.p1(x+2,hy-6,tinta)}else{H.oval(x,hy-7,3.4,3.4,tom(pelo,1.06));H.rt(x-2,hy-6,5,1,tinta)}});
    H.oval(hx+fx,y0+6,8,3,claro);if(o.boca!=='o'){H.rt(hx-6+fx,y0+3,13,1,tinta);H.p1(hx-7+fx,y0+2,tinta);H.p1(hx+7+fx,y0+2,tinta)}boca=[hx+fx,y0+3];
    H.p1(hx-2+fx,y0-1,tinta);H.p1(hx+2+fx,y0-1,tinta)}
  if(B.n==='coruja'){[-1,1].forEach(s=>H.oval(hx+s*5+fx,y0,5.6,5.8,claro));olhos=[[hx-5+fx,y0-1],[hx+4+fx,y0-1]];boca=null;
    H.poli([[hx-2+fx,y0+2],[hx+3+fx,y0+2],[hx+fx,y0+(o.boca==='o'?5:7)]],ouro);if(o.boca==='o')H.rt(hx-1+fx,y0+7,3,1,tom(ouro,.7));
    [-4,0,4].forEach(d=>{H.p1(hx+d,hy-8,claro);H.p1(hx+d,hy-7,tom(claro,.8))})}
  if(B.n==='urso'){H.oval(hx+fx,y0+4,6.4,4.6,claro);H.rt(hx-2+fx,y0+1,5,2,tinta);H.p1(hx-1+fx,y0+1,[150,120,130]);H.p1(hx+fx,y0+3,tinta);boca=[hx+fx,y0+6];
    H.rt(hx-4+ex,hy-14,8,5,[152,36,56]);H.rt(hx-4+ex,hy-14,8,1,[210,74,84]);H.rt(hx-4+ex,hy-10,8,1,ouro);H.p1(hx+4+ex,hy-14,ouro);H.rt(hx+5+ex,hy-13,1,4+tw,ouro)}
  const g=B.n==='coruja';
  olhos.forEach(([x,y])=>{
    if(o.olhos==='a'){H.rt(x,y-1,g?3:2,g?4:3,tinta);if(g){x--;H.p1(x+1,y-1,[255,255,255]);H.p1(x+1,y,tom(ouro,.9));H.p1(x+1,y+1,tom(ouro,.9));H.p1(x+4,y,ouro);H.p1(x+4,y+1,ouro)}else H.p1(x,y-1,[255,255,255])}
    else if(o.olhos==='h'){H.p1(x-1,y+1,tinta);H.rt(x,y,2,1,tinta);H.p1(x+2,y+1,tinta)}
    else{H.p1(x-1,y,tinta);H.rt(x,y+1,2,1,tinta);H.p1(x+2,y,tinta)}});
  if(B.n!=='sapo'){H.rt(hx-9+fx,y0+2,2,1,rosa);H.rt(hx+8+fx,y0+2,2,1,rosa)}
  if(boca){const[x,y]=boca;if(o.boca==='o'){H.oval(x,y+1,B.n==='sapo'?4:1.6,2,[110,26,40]);H.p1(x,y+2,rosa)}
    else if(B.n!=='sapo'){H.p1(x-1,y,tinta);H.p1(x+1,y,tinta);H.p1(x,y-1,tinta);if(o.boca==='s'){H.p1(x-2,y-1,tinta);H.p1(x+2,y-1,tinta)}}}}

/* o músico inteiro numa pose */
function artista(i,P){const B=BICHOS[i],F=folhaDe(72,68),pelo=hex(B.pelo),claro=hex(B.claro),roupa=hex(B.roupa),ouro=[244,200,86],tinta=[34,20,30],
    bicoPe=[232,160,60],bota=[78,44,38],urso=B.n==='urso',cx=36+(urso?3:0),d=P.d,
    hy=28+P.bob+P.curva,topo=37+P.bob+Math.round(P.curva*.6),vira=[-1,-1,1,1,1][i],dobra=P.curva/10,sh=Math.round(dobra*5)*vira,hx=cx+P.inc+Math.round(dobra*7)*vira,q_=P.prep;
  const vai=(a,b)=>[Math.round(lerp(a[0],b[0],q_)),Math.round(lerp(a[1],b[1],q_))];
  /* rabo */
  const lado=-d,w=P.cauda;
  if(B.n==='raposa'){const n=16;for(let k=0;k<=n;k++){const s=k/n,r=2+Math.sin(s*3)*3.4;F.oval(Math.round(cx+lado*(7+s*13)+w*s*s*.4),Math.round(56-s*s*19-Math.round(w*s*.5)),r,r,s>.72?claro:luzDe(pelo))}}
  if(B.n==='gato'){const n=22;for(let k=0;k<=n;k++){const s=k/n;F.oval(Math.round(cx+lado*(8+Math.sin(s*2.6)*13)+w*s*s*1.3),Math.round(56-s*24+Math.max(0,s-.8)*16),1.6,1.6,k>n-3?claro:pelo)}}
  if(urso)F.oval(cx+lado*10,53,3.6,3.6,luzDe(pelo));
  if(B.n==='coruja')F.poli([[cx+lado*5,52],[cx+lado*15,59+(w>0?1:0)],[cx+lado*11,61],[cx+lado*3,58]],tom(pelo,.75));
  if(P.curva){const s=F.g.slice(),sobe=Math.round(dobra*6);F.g.fill(null);s.forEach((c,k)=>{if(c)F.p1(k%72,(k/72|0)-sobe,c)})}
  F.contorna();
  /* pernas e pés */
  P.pes.forEach(([off,l],n)=>{const s=n?1:-1,x=cx+off,y=64-l,ponta=P.face?d:s,q=P.face?d*l:0;
    if(B.n==='coruja'){traco(F,cx+s*4,54,x,y-3,1,bicoPe);F.rt(x-3,y-2,7,1,bicoPe);[-3,0,3].forEach(k=>F.p1(x+k,y-1,bicoPe))}
    else if(B.n==='sapo'){traco(F,cx+s*5,53,x+s,y-3,2.4,tom(pelo,.86));F.oval(x+ponta,y-2,5,1.8,pelo);[-4,0,4].forEach(k=>F.p1(x+ponta+k,y-1,claro))}
    else{traco(F,cx+s*4,50,x+q,y-4,2.2,n?tom(roupa,1.05):tom(roupa,.42));F.rt(x-2,y-6,5,2,n?[232,186,120]:[120,82,56]);F.oval(x+ponta,y-2,4.4,2.4,luzDe(n?[150,94,58]:bota))}});
  F.contorna();
  /* tronco */
  const T=folhaDe(72,68);
  if(B.n==='coruja'){const cy=Math.round((topo+55)/2),ox=cx+Math.round(sh*.6);T.oval(ox,cy,10.5,(55-topo)/2+1,luzDe(pelo));T.oval(ox,cy+2,6.5,(55-topo)/2-2,claro);
    for(let y=cy-2;y<cy+9;y+=3)for(let x=-4;x<=4;x+=3)T.p1(cx+x+((y>>1)&1),y,tom(claro,.72));
    for(let k=-8;k<=8;k++)T.rt(cx+k,topo+2+(Math.abs(k)%4<2?1:0),1,2,[244,238,224])}
  else{T.poli([[cx+sh-7,topo],[cx+sh+7,topo],[cx+10,51],[cx-10,51]],(x,y)=>x<cx-6?tom(roupa,1.22):x>cx+5?tom(roupa,.72):roupa);
    T.poli([[cx+sh-4,topo],[cx+sh+4,topo],[cx+sh,topo+8]],claro);T.rt(cx-9,47,19,2,[70,40,30]);T.rt(cx-2,47,4,2,ouro);T.rt(cx,topo+10,2,2,ouro);T.rt(cx-10,50,21,1,ouro);
    if(B.n==='sapo'||urso){T.poli([[cx,topo+4],[cx-5,topo+1],[cx-5,topo+7]],ouro);T.poli([[cx,topo+4],[cx+5,topo+1],[cx+5,topo+7]],ouro);T.rt(cx-1,topo+3,2,3,[150,100,40])}}
  T.contorna();junta(F,T);
  /* cabeça */
  const H=folhaDe(72,68);cabecaMusico(H,i,hx,hy,{fx:P.face*d,fy:Math.round(P.curva*.2),olhos:P.olhos,boca:P.boca,orelha:P.orelha});
  if(B.n==='sapo'&&P.papo)H.oval(hx,hy+9,4+P.papo*2,2+P.papo,luzDe(claro));
  H.contorna();if(!P.curva)junta(F,H);
  /* instrumento e braços */
  const I=folhaDe(72,68),A=folhaDe(72,68),omE=[cx+sh-8,topo+3+Math.round(dobra*4)],omD=[cx+sh+8,topo+3+Math.round(dobra*4)];
  const pata=(x,y)=>{A.oval(x,y,2.4,2.2,pelo);A.p1(x-1,y-1,tom(pelo,1.3))};
  const braco=(o,m)=>{const lad=o===omE?-1:1,peito=i===4?0:-1,abre_=i>1?1:0;
    if(P.curva&&i!==4){const alvo=lad===peito?[cx+sh+1,54]:abre_?[cx+lad*19,44]:null;if(alvo)m=[Math.round(lerp(m[0],alvo[0],dobra)),Math.round(lerp(m[1],alvo[1],dobra))]}if(B.n==='coruja'){const n=8;for(let k=0;k<=n;k++){const s=k/n;A.oval(Math.round(lerp(o[0],m[0],s)),Math.round(lerp(o[1],m[1],s)),3.6-s*1.4,3.6-s*1.4,k%3===2?tom(pelo,.7):tom(pelo,.9))}
      [-2,0,2].forEach(k=>A.p1(m[0]+k,m[1]+2,tom(pelo,.7)))}else{traco(A,o[0],o[1],m[0],m[1],2,tom(roupa,1.14));pata(m[0],m[1])}};
  const repE=[cx-11,50+P.bob],repD=[cx+11,50+P.bob];
  if(B.n==='raposa'){const C=vai([cx+9,45+P.bob],[cx-3,49+P.bob]),N=vai([cx+14,29+P.bob],[cx+20,37+P.bob+P.inc]);
    traco(I,C[0],C[1],N[0],N[1],1,[112,70,40]);I.rt(N[0]-1,N[1]-2,4,4,[82,50,30]);I.p1(N[0]-2,N[1]-1,ouro);I.p1(N[0]+3,N[1]+1,ouro);
    I.oval(C[0],C[1],8,6.6,(x,y,u,v)=>u*.5+v<-.6?[240,178,98]:u*.5+v>.55?[148,84,40]:[208,134,62]);I.oval(C[0],C[1],2.4,2.4,[70,36,24]);I.rt(C[0]-6,C[1]+3,5,1,[92,50,26]);
    risco(I,C[0]-3,C[1]+1,N[0],N[1],[248,238,206]);
    const casa=lerp(.62,P.casa,q_);
    braco(omE,vai(repE,[C[0]-1,C[1]-5+P.palheta]));braco(omD,[Math.round(lerp(C[0],N[0],casa)),Math.round(lerp(C[1],N[1],casa))+1])}
  if(B.n==='gato'){const a=vai([cx+11,55+P.bob],[hx-3,hy+8]),b=vai([cx+14,32+P.bob],[hx+21,hy+6]);
    traco(I,a[0],a[1],b[0],b[1],1,[204,212,230]);risco(I,a[0],a[1]-1,b[0],b[1]-1,[252,254,255]);
    [0,1].forEach(k=>{const x=k?b[0]:a[0],y=k?b[1]:a[1];I.rt(x-1,y-1,2,3,ouro)});
    for(let k=5;k<=8;k++)I.p1(lerp(a[0],b[0],k/10),lerp(a[1],b[1],k/10),tinta);
    const m1=vai(repE,[Math.round(lerp(a[0],b[0],.36)),Math.round(lerp(a[1],b[1],.36))+3]),
      m2=[Math.round(lerp(a[0],b[0],lerp(.42,.68,q_))),Math.round(lerp(a[1],b[1],lerp(.42,.68,q_)))+3];
    braco(omE,m1);braco(omD,m2);
    if(q_>.9)[m1,m2].forEach((m,n)=>{for(let k=0;k<2;k++){const alto=P.dedos[n*2+k],x=m[0]-2+k*3;A.rt(x,m[1]-4-alto*2,2,3,claro)}})}
  if(B.n==='sapo'){const na=P.fim?1:q_,ty=Math.round(lerp(40,46,na))+P.bob,dx_=Math.round(lerp(-d*10,0,na));
    I.rt(cx+dx_-11,ty,23,11,[176,44,50]);I.rt(cx+dx_-11,ty,5,11,[214,74,70]);I.rt(cx+dx_+7,ty,5,11,[122,24,38]);
    for(let x=cx+dx_-10;x<cx+dx_+9;x+=6){risco(I,x,ty+2,x+3,ty+9,ouro);risco(I,x+3,ty+9,x+6,ty+2,ouro)}
    I.oval(cx+dx_,ty+11,11.5,2.4,[122,24,38]);I.rt(cx+dx_-11,ty+10,23,1,ouro);I.oval(cx+dx_,ty,11.5,3,[246,234,206]);I.oval(cx+dx_,ty,7,1.6,[224,204,172]);
    [-1,1].forEach((s,n)=>{const h=P.baqueta[n],m=vai([cx+s*13,50+P.bob],[cx+s*14,Math.round(48+P.bob-h*.5)]),
        p=vai([cx+s*13,56],[cx+s*(4+(h>>2)),Math.round(ty-1-h*1.25)]);
      braco(s<0?omE:omD,m);
      risco(A,m[0],m[1],p[0],p[1],[244,206,140]);risco(A,m[0],m[1]+1,p[0],p[1]+1,[140,92,50]);A.oval(p[0],p[1],1.6,1.6,[255,250,234]);
      if(P.toca&&h===0){const x=cx+s*4;[[s*4,-2],[s*5,-4],[-s*1,-5]].forEach(([a,b])=>I.p1(x+a,ty+b,[255,240,170]))}})}
  if(B.n==='coruja'){[-1,1].forEach((s,n)=>{const h=P.sino[n],m=vai([cx+s*13,43+P.bob],[cx+s*15,43+P.bob-h]),x=m[0],y=m[1],bal=Math.round(P.badalo*s*q_);
      I.rt(x-1,y+1,3,3,[120,80,46]);for(let k=0;k<7;k++){const dx=Math.round(bal*k/6),meia=2+(k>>1);I.rt(x+dx-meia,y+4+k,meia*2+1,1,k<2?[255,232,150]:ouro);I.p1(x+dx-meia+1,y+4+k,[255,244,190])}
      I.rt(x+bal-5,y+11,11,1,[170,118,44]);I.oval(x+bal*2,y+13,1.6,1.6,[150,100,40]);
      if(P.toca&&h===0)[[-7,8],[-8,6],[7,8],[8,6]].forEach(([a,b])=>I.p1(x+a,y+b,[255,240,170]));
      braco(s<0?omE:omD,m)})}
  if(urso){const bx=cx-Math.round(lerp(15,12,q_)),sb=Math.round(lerp(-7,0,q_));
    const madeira=(x,y,u,v)=>u*.7+v*.4<-.55?[216,138,70]:u*.7+v*.5>.5?[118,58,30]:[168,92,44];
    I.rt(bx-1,24+sb,3,22,[74,40,28]);I.oval(bx,23+sb,2.6,2.6,[168,92,44]);I.p1(bx,23+sb,[74,40,28]);[26,29].forEach(y=>I.rt(bx-3,y+sb,7,1,ouro));
    I.oval(bx,46+sb,6.4,5,madeira);I.oval(bx,55+sb,8.6,7,madeira);I.rt(bx-4,49+sb,9,3,[168,92,44]);
    [-4,4].forEach(k=>{I.rt(bx+k,52+sb,1,5,[60,28,18]);I.p1(bx+k-Math.sign(k),52+sb,[60,28,18])});I.rt(bx-3,56+sb,7,1,[244,220,170]);I.rt(bx-1,58+sb,3,4,[60,32,22]);
    for(const k of [-1,1])risco(I,bx+k,27+sb,bx+k,58+sb,[240,230,200]);I.rt(bx,62+sb,1,2,[180,184,200]);
    let a=vai([cx+14,54],[bx-10+P.arco,50]),b=vai([cx+14,33],[bx+13+P.arco,50]);
    if(P.curva){const mx=Math.round(lerp(cx+14,cx+19,dobra)),my=Math.round(lerp(repD[1],44,dobra));a=[mx,my+4];b=[mx+Math.round(dobra*9),my-Math.round(lerp(17,6,dobra))]}
    risco(I,a[0],a[1],b[0],b[1],[252,246,226]);risco(I,a[0],a[1]-1,b[0],b[1]-1,[124,60,40]);I.rt(a[0]-1,a[1]-1,2,3,ouro);
    const mao=vai(repD,[b[0],b[1]]);
    braco(omE,vai([bx+2,40+P.bob],[bx+1,33+P.corda]));braco(omD,P.curva?a:q_<.02?[cx+13,46+P.bob]:mao)}
  I.contorna();junta(F,I);if(P.curva)junta(F,H);A.contorna();junta(F,A);return F}

/* quem toca, onde fica, de que lado entra, quando e quantos passos (múltiplos de 16, sem escorregar) */
const PALCO=[{x:64,y:113,d:1,t0:3,n:80,v:14},{x:94,y:123,d:-1,t0:8.5,n:112,v:15},{x:130,y:113,d:-1,t0:16,n:80,v:13},{x:35,y:123,d:1,t0:21.5,n:48,v:13},{x:159,y:123,d:-1,t0:26,n:48,v:10}];
const FIM=63;
/* o roteiro de cada um no segundo T: entra andando, vira de frente, cumprimenta, se ajeita, toca, agradece */
function cena(i,T){const E=PALCO[i],tau=T-E.t0;if(tau<0)return null;
  const tw=E.n/E.v,d=E.d,rel=tau-tw,
    pisca=((T+i*1.7)%3.9)<.16||(i===3&&((T+i*1.7)%3.9)>.28&&((T+i*1.7)%3.9)<.42),
    P={d,face:0,pes:[[-5,0],[5,0]],bob:(T*.8+i*.37)%1<.5?0:1,curva:0,prep:0,inc:0,olhos:pisca?'f':'a',boca:'n',orelha:((T+i*2.3)%5.1)<.25?1:0,
      cauda:Math.round(Math.sin(T*1.7+i)*3),toca:false,palheta:0,casa:.62,dedos:[0,0,0,0],baqueta:[0,0],papo:0,sino:[0,0],badalo:0,arco:0,corda:0},
    S={X:E.x,Y:E.y,P,sobe:0};
  if(rel<0){const px_=Math.floor(tau*E.v),k=px_%16;S.X=E.x-d*(E.n-px_);P.face=3;P.bob=k%8>=2&&k%8<=5?-1:0;P.cauda=Math.round(Math.sin(px_*Math.PI/8)*3);
    P.pes=[0,1].map(n=>{const f=(k+n*8)%16,[off,l]=f<=8?[4-f,0]:PASSO[f-9];return[(n?3:-3)+d*off,l]});return S}
  if(rel<.7){const u=rel/.7;P.face=3-Math.min(3,u*4|0);
    P.pes=[0,1].map(n=>{const de=(n?3:-3)+d*(n?-4:4),ate=n?5:-5,v=clamp(u*2-n);return[Math.round(lerp(de,ate,v)),Math.round(Math.sin(v*Math.PI)*2)]});return S}
  const reverencia=(b,dur)=>{P.curva=Math.round(10*clamp(Math.min(b/.45,(dur-b)/.45)));P.bob=0;if(P.curva>1){P.olhos='h';P.boca='s';P.cauda=Math.round(Math.sin(T*7)*2)}};
  const prontoEm=tw+4.1;
  if(T>=FIM){P.fim=1;P.prep=1-suave(FIM,FIM+1.2,T);const b=T-(FIM+1.6+i*.12);P.boca='s';
    if(b>0&&b<1.5)reverencia(b,1.5);else if(b>=1.5){P.olhos=pisca?'f':(T%3<1.4?'h':'a')}
    if(i===4)P.corda=0;return S}
  if(rel<.9)return S;
  if(rel<2.3){reverencia(rel-.9,1.4);return S}
  if(rel<2.8)return S;
  if(tau<prontoEm){P.prep=suave(0,1,(rel-2.8)/1.2);P.inc=rel>3.3&&rel<3.8?d:0;P.boca='s';return S}
  /* tocando: todos no mesmo compasso de meio segundo */
  const b=T*2,n=b|0,f=b%1,seis=f*6|0;P.prep=1;P.toca=true;P.bob=0;
  if(i===0){P.palheta=[0,2,4,6,4,2][seis];const casas=[.55,.74,.46,.66];P.casa=lerp(casas[(n+3)%4],casas[n%4],clamp(f*2.5));
    P.inc=Math.round(Math.sin(b*Math.PI/4)*1.6);P.bob=f<.34?1:0;P.cauda=Math.round(Math.sin(b*Math.PI/2)*4);P.pes=[[-5,0],[5,[0,0,0,1,2,1][seis]]];
    P.olhos=pisca?'f':n%8>=5?'h':'a';P.boca=n%8>=2&&n%8<4&&f<.66?'o':'s'}
  if(i===1){const m=(b*3|0)%8;P.dedos=[[1,0,0,0],[0,1,0,0],[0,0,1,0],[0,1,0,1],[0,0,0,1],[0,0,1,0],[1,0,0,1],[0,0,0,0]][m];
    P.inc=Math.round(Math.sin(b*Math.PI/4)*2);P.bob=Math.sin(b*Math.PI/2)>.3?1:0;P.cauda=Math.round(Math.sin(b*Math.PI/4+1)*4);P.olhos=n%12>=9?(pisca?'f':'a'):'f';P.boca='o';P.pes=[[-5,0],[5,0]]}
  if(i===2){const alt=v=>[0,2,5,8,7,4][v*6|0];P.baqueta=[alt(f),alt((f+.5)%1)];P.papo=f<.34?1:0;P.bob=f<.17||(f>=.5&&f<.67)?1:0;
    if(n%8===7){S.sobe=[0,2,3,3,2,0][seis];if(S.sobe)P.pes=[[-7,0],[7,0]]}
    P.olhos=pisca?'f':n%8>=6?'h':'a';P.boca=n%8===7?'o':'n'}
  if(i===3){const s=Math.sin(b*Math.PI);P.sino=[Math.round(Math.max(0,s)*9),Math.round(Math.max(0,-s)*9)];P.badalo=Math.round(Math.sin(b*Math.PI*2)*2);
    P.inc=Math.round(-s*2);P.bob=f<.25?1:0;P.cauda=n%2?1:-1;P.boca=n%8>=6?'o':'n';
    P.pes=[[-5,s<-.7?1:0],[5,s>.7?1:0]]}
  if(i===4){const s=Math.sin(b*Math.PI/2);P.arco=Math.round(s*6);const c=[0,5,2,7],m=(n>>1)%4;P.corda=Math.round(lerp(c[(m+3)%4],c[m],clamp((b%2)*1.5)));
    P.inc=Math.round(Math.sin(b*Math.PI/4)*2);P.bob=Math.abs(s)>.9?1:0;P.olhos=n%16>=12?(pisca?'f':'a'):n%16>=8?'h':'f';P.boca='s';P.pes=[[-5,0],[5,[0,0,0,1,2,1][n%2?seis:0]]]}
  return S}

/* veludo: dobras com luz de um lado e sombra do outro */
const VELUDO=[[96,14,32],[128,22,40],[164,34,46],[196,52,58],[224,82,74],[186,46,54],[146,28,44],[108,18,36]];
function salao(){const auge=augeDe(),b=batidaDe(),abre=suave(0,.08,p)*(1-suave(.93,.995,p));
  blocos(0,106,[52,38,62],22,10);
  /* o telão: um arco dourado com a noite pintada */
  {const dentro=(x,y,r)=>y>=62?Math.abs(x-97)<=r&&y<106:Math.hypot(x-97,y-62)<=r;
    for(let y=8;y<106;y++)for(let x=38;x<=156;x++){if(!dentro(x,y,56))continue;
      if(!dentro(x,y,50)){px(x,y,!dentro(x,y,54)?[92,62,40]:!dentro(x,y,52)?[232,188,96]:[160,118,58]);continue}
      const k=clamp((y-12)/94);let cor=mistura([26,24,66],[92,56,110],Math.floor(k*6+BAYER[(y&3)*4+(x&3)])/6);
      const serra=88-Math.max(0,16-Math.abs(x-68)*.7)-Math.max(0,12-Math.abs(x-128)*.6)+Math.sin(x*.4);if(y>serra)cor=[54,36,82];if(y>96+Math.sin(x*.2)*2)cor=[36,24,58];
      if(y<serra&&acaso(x*31+y*13)<.012)cor=[232,226,255];px(x,y,cor)}
    disco2(122,34,9,[244,232,200]);disco2(119,31,2,[212,200,176]);disco2(125,38,1,[212,200,176]);
    for(let i=0;i<22;i++){const a=Math.PI+i/21*Math.PI,x=97+Math.cos(a)*53,y=62+Math.sin(a)*53;disco2(Math.round(x),Math.round(y),1,[255,226,140])}
    /* castelo pintado no telão */
    for(const [x,y,l] of [[58,72,7],[66,64,9],[76,74,8]]){ret(x,y,l,104-y,[30,20,48]);tri([x-1,y],[x+l/2,y-9],[x+l,y],[30,20,48]);ret(x+(l>>1),y+6,1,2,[255,204,110])}}
  /* assoalho do palco e a frente entalhada com as velas da ribalta */
  for(let y=104;y<130;y++){const d0=y-70;for(let x=0;x<W;x++){const col=Math.floor((x-97.5)/d0/.3+40),ant=Math.floor((x-98.5)/d0/.3+40);let cor=col&1?[150,98,60]:[134,86,52];if(col!==ant)cor=[82,48,32];px(x,y,y<106?tom(cor,.5):y<109?tom(cor,.75):cor)}}
  ret(0,129,W,1,[240,196,124]);ret(0,130,W,2,[170,116,68]);ret(0,132,W,18,[74,38,30]);ret(0,132,W,1,[34,16,18]);for(let x=3;x<W;x+=32){ret(x,135,27,11,[96,52,36]);ret(x,135,27,1,[40,20,20]);ret(x,135,1,11,[40,20,20]);ret(x+1,145,26,1,[140,86,54]);disco2(x+13,140,2,[214,166,88])}
  /* quem toca: cada um entra no seu tempo, seguido pelo seu facho de luz */
  const T=clamp(p)*75,cores=[[255,214,140],[190,170,255],[140,220,200],[255,150,170],[150,200,255]],lampadas=[64,97,130,35,159],
    gente_=PALCO.map((E,i)=>cena(i,T));
  ret(16,9,163,3,[30,20,26]);ret(16,9,163,1,[150,112,70]);
  lampadas.forEach((lx,i)=>{const S=gente_[i],k=S?suave(0,1.2,T-PALCO[i].t0)*(1-suave(.93,.97,p)):0,cor=cores[i];
    ret(lx-3,11,7,5,[40,30,44]);ret(lx-4,16,9,2,[90,74,100]);if(k<=0)return;const y=PALCO[i].y,X=S.X;
    ret(lx-3,17,7,1,mistura(cor,[255,255,255],.5),k);
    for(let j=18;j<y;j++){const f=(j-18)/(y-18),mx=lerp(lx,X,f),m=3+f*15;for(let h=Math.ceil(mx-m);h<=mx+m;h++)px(h,j,cor,(Math.abs(h-mx)<m*.55?.15:.08)*k*(1+augeDe()*.45))}
    elipse(X,y,19,4,cor,.32*k)});
  [0,2,1,3,4].forEach(i=>{const S=gente_[i];if(!S||p>.985)return;elipse(S.X,S.Y,14-S.sobe,2,[16,6,16],.6);artista(i,S.P).poe(S.X-36,S.Y-63-S.sobe)});
  /* uma nota de cada um, saindo do instrumento */
  gente_.forEach((S,i)=>{if(!S||!S.P.toca)return;const k=(T*.42+i*.23)%1,x=Math.round(S.X+[18,20,12,-18,-19][i]+Math.sin(k*6+i)*3),y=Math.round(S.Y-[30,42,22,28,44][i]-k*24),c=[[255,222,140],[230,226,255],[255,150,120]][i%3],a=1-k*.8;
    ret(x,y+5,3,2,c,a);ret(x+2,y,1,6,c,a);ret(x+3,y,2,1,c,a);px(x+4,y+1,c,a)});
  /* lustres */
  [[46,26],[150,26]].forEach(([x,y],n)=>{ret(x,12,1,y-12,[150,112,60]);ret(x-10,y,21,2,[214,166,88]);ret(x-10,y,21,1,[255,224,150]);ret(x-2,y+2,5,3,[170,124,62]);px(x,y+5,[180,230,255]);
    [-9,0,9].forEach((d,i)=>{ret(x+d,y-4,2,4,[240,232,212]);chama(x+d,y-5,3+(acaso((q>>1)+i+n)*2|0),i*3+n)});lume(x,y-4,22,OURO,.28,true);
    [-7,-3,4,8].forEach(d=>{ret(x+d,y+2,1,2+(d&1),[170,220,250]);px(x+d,y+4+(d&1),[240,252,255])})});
  /* velas da ribalta em conchas */
  const acesas=p>.05&&p<.95;
  for(let x=14;x<W-8;x+=24){ret(x-4,135,11,3,[150,108,56]);ret(x-3,134,9,1,[244,208,130]);[-2,1,4].forEach(d=>ret(x+d,135,1,3,[98,68,36]));ret(x,130,2,4,[240,232,212]);if(acesas){chama(x,129,3+(acaso((q>>1)+x)*2|0),x);lume(x,128,11,OURO,.3,true)}else px(x,129,[50,34,28])}
  /* a plateia, de costas, se levanta */
  const gente=suave(.25,.45,p)*(1-suave(.93,.98,p));
  for(let i=0;i<12;i++){const x=Math.round(9+i*16+acaso(i+4)*4),y=Math.round(158-gente*(14+acaso(i)*6)-(tocando?Math.round(b*2*((i%3)+1)/2):0)),c=[24,12,28],borda=[104,58,80];
    elipse(x,y+13,9,9,borda);elipse(x,y+14,9,9,c);disco2(x,y,5,borda);disco2(x,y+1,5,c);
    if(i%3===0){tri([x-5,y-1],[x-4,y-8],[x,y-3],c);tri([x+5,y-1],[x+4,y-8],[x,y-3],c)}else if(i%3===1){tri([x-9,y-1],[x+9,y-1],[x+2,y-10],c);ret(x-9,y-2,19,2,c);ret(x-8,y-2,17,1,borda)}
  }
  /* cortinas de veludo presas por cordões; fecham no fim e abrem na próxima música */
  const vao=lerp(98,17,abre);
  for(let y=0;y<134;y++){const aperto=abre>.9?Math.max(0,1-Math.abs(y-82)/40)*7:0,larg=Math.round(vao-aperto+(y>100?(y-100)*.12:0));
    for(let i=0;i<larg;i++){const fase=(i/Math.max(1,larg)*(3+4*(1-abre))+(abre>.9?Math.sin(y*.045)*.35:0)+10)%1,c=VELUDO[fase*8|0],s=y<24?.72:y>126?.8:1;px(i,y,tom(c,s));px(W-1-i,y,tom(c,s))}
    px(larg,y,[244,206,110]);px(W-1-larg,y,[244,206,110]);px(larg+1,y,[30,10,20],.5);px(W-2-larg,y,[30,10,20],.5)}
  if(abre>.9)[[1,1],[W-2,-1]].forEach(([x,d])=>{for(let i=0;i<12;i++){ret(x+d*i,81+(i>>2),1,3,[232,190,96]);px(x+d*i,81+(i>>2),CLARO)}ret(x+d*10-1,86,4,4,[232,190,96]);for(let k=0;k<4;k++)ret(x+d*10-1+k,90,1,5+(k&1),[196,146,66])});
  /* bandô com franja e o medalhão da lira */
  for(let x=0;x<W;x++){const s=Math.abs(Math.sin((x+1.5)/32.5*Math.PI)),h=Math.round(5+s*9),c=VELUDO[((x/4|0)%2?2:4)];ret(x,0,1,h,x%8<2?VELUDO[1]:c);ret(x,h,1,2,[232,190,96]);if(x%3===0)ret(x,h+2,1,2,[196,146,66])}
  ret(0,0,W,3,[120,86,46]);ret(0,2,W,1,[232,190,96]);
  disco2(97,9,9,[60,30,20]);disco2(97,9,8,[232,190,96]);disco2(97,9,6,[120,24,42]);for(const d of [-3,3]){ret(97+d,6,1,7,CLARO);px(97+d-Math.sign(d),12,CLARO);px(97+d+Math.sign(d),5,CLARO)}ret(95,13,5,1,CLARO);for(const x of [96,98])ret(x,7,1,6,[232,190,96])}

/* ---------- ferramentas de acabamento das salas: folha em camadas com contorno e blocos de pedra ---------- */
function folhaDe(w,h){const g=Array(w*h).fill(null);
  const p1=(x,y,c)=>{x=Math.round(x);y=Math.round(y);if(x>=0&&x<w&&y>=0&&y<h)g[y*w+x]=c};
  const rt=(x,y,l,a,c)=>{for(let j=0;j<a;j++)for(let i=0;i<l;i++)p1(x+i,y+j,c)};
  const oval=(cx,cy,rx,ry,cor)=>{for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const u=(x-cx)/rx,v=(y-cy)/ry;if(u*u+v*v<=1.04)p1(x,y,typeof cor==='function'?cor(x,y,u,v):cor)}};
  const poli=(pts,cor)=>{const ys=pts.map(v=>v[1]);for(let y=Math.floor(Math.min(...ys));y<=Math.max(...ys);y++){const xs=[];
    pts.forEach((a,i)=>{const b=pts[(i+1)%pts.length];if((a[1]<=y&&b[1]>y)||(b[1]<=y&&a[1]>y))xs.push(a[0]+(y-a[1])/(b[1]-a[1])*(b[0]-a[0]))});xs.sort((a,b)=>a-b);
    for(let k=0;k+1<xs.length;k+=2)for(let x=Math.ceil(xs[k]);x<=xs[k+1];x++)p1(x,y,typeof cor==='function'?cor(x,y):cor)}};
  const CONTORNO=[22,10,18];
  const contorna=(c=CONTORNO)=>{const s=g.slice(),cheio=i=>s[i]&&s[i]!==c;for(let y=0;y<h;y++)for(let x=0;x<w;x++)if(!s[y*w+x]&&((x>0&&cheio(y*w+x-1))||(x<w-1&&cheio(y*w+x+1))||(y>0&&cheio((y-1)*w+x))||(y<h-1&&cheio((y+1)*w+x))))g[y*w+x]=c};
  const poe=(x0=0,y0=0,espelho=false)=>g.forEach((c,i)=>{if(c)px(x0+(espelho?w-1-i%w:i%w),y0+(i/w|0),c)});
  return{g,p1,rt,oval,poli,contorna,poe}}
/* parede de blocos grandes e calmos */
function blocos(y0,y1,base,larg=24,alt=11){for(let y=y0;y<y1;y++){const l=(y-y0)/alt|0,yy=(y-y0)%alt;
  for(let x=0;x<W;x++){const bx=(x+(l%2)*(larg>>1))%larg,n=((x+(l%2)*(larg>>1))/larg|0)*5+l*11;
    let cor=acaso(n)<.32?tom(base,.86):base;if(yy===0||bx===0)cor=tom(base,.62);else if(yy===1||bx===1)cor=tom(base,1.2);else if(acaso(x*7+y*13)<.02)cor=tom(base,.74);px(x,y,cor)}}}
/* chama em três tons que dança */
function chama(x,y,alt,s){const o=((q+s)%9<3?1:0);for(let j=0;j<alt;j++){const k=j/Math.max(1,alt-1),m=k<.35?2:k<.75?1:0,dx=j>=alt-2?o:0;
  ret(x-m+dx,y-j,m*2+1,1,BRASA);if(m>0&&j<alt-2)ret(x-m+1+dx,y-j,m*2-1,1,OURO)}px(x,y-1,CLARO);px(x,y-2,CLARO)}

/* ---------- listas: a biblioteca ---------- */
const COURO=[[168,44,50],[46,108,80],[56,84,160],[152,108,38],[112,54,128],[150,92,56],[40,100,116],[122,40,62]];
const ACESA=[.36,.95]; /* a vela só gasta cera entre estes dois momentos */
const ceraDe=()=>24-Math.round(clamp((p-ACESA[0])/(ACESA[1]-ACESA[0]))*17);
function livroDeLado(x,y,l,a,cor,filete=true){ret(x,y,l,a,cor);ret(x,y,l,1,tom(cor,1.4));ret(x,y+a-1,l,1,tom(cor,.6));ret(x,y,1,a,tom(cor,.75));ret(x+l-2,y+1,2,a-2,[228,214,180]);if(filete){ret(x+3,y,1,a,[232,196,110]);ret(x+l-5,y,1,a,[232,196,110])}}
function estante(x0,w,semente,voa){const M=[92,54,34],C=[158,104,62],E=[52,28,22];
  ret(x0,0,w,124,[26,15,14]);
  for(let l=0;l<5;l++){const base=28+l*23;ret(x0+3,base-20,w-6,3,[16,9,10]);let x=x0+4,i=0;
    while(x<x0+w-6){const k=semente+l*31+i*7,a=acaso(k),cor=COURO[acaso(k+3)*COURO.length|0];
      if(a<.07&&x<x0+w-16){/* pilha deitada */for(let n=0;n<3;n++)livroDeLado(x+(n%2),base-4-n*4,11-n,4,COURO[(k+n*3)%8],false);x+=13}
      else if(a<.12&&x<x0+w-13){/* vidro de poção */ret(x+3,base-13,3,4,[180,200,205]);ret(x+2,base-14,5,1,[120,84,50]);disco2(x+4,base-5,4,[140,190,196]);disco2(x+4,base-4,3,[[86,190,150],[186,92,190],[220,120,60]][(k%3+3)%3]);px(x+2,base-7,[236,252,255]);x+=11}
      else if(a<.16&&x<x0+w-13){/* ampulheta */ret(x+1,base-13,8,2,[170,124,60]);ret(x+1,base-2,8,2,[170,124,60]);for(let j=0;j<9;j++){const m=Math.abs(j-4)*.7+.5;ret(x+5-Math.ceil(m),base-11+j,Math.ceil(m)*2,1,j>5?[232,190,110]:[150,180,196])}x+=12}
      else{const la=3+(acaso(k+1)*3|0),al=12+(acaso(k+2)*7|0),saiu=voa>.05&&acaso(k+5)<.18,torto=a>.93&&x<x0+w-14;
        if(torto){for(let j=0;j<al-2;j++)ret(x+Math.round(j*.4),base-1-j,4,1,j%9===3?[232,196,110]:cor);x+=10}
        else{if(!saiu){ret(x,base-al,la,al,cor);ret(x,base-al,1,al,tom(cor,1.35));ret(x+la-1,base-al,1,al,tom(cor,.62));ret(x,base-al,la,1,tom(cor,1.2));
              ret(x+1,base-al+3,la-2,1,[236,204,124]);ret(x+1,base-5,la-2,1,[236,204,124]);if(la>3)ret(x+1,base-al+6,la-2,3,tom(cor,.72))}x+=la}}
      i++}
    ret(x0,base,w,1,C);ret(x0,base+1,w,2,M);ret(x0,base+3,w,1,E);ret(x0,base+4,w,2,[10,6,8],.45)}
  /* montantes entalhados e cornija */
  [x0,x0+w-4].forEach(x=>{ret(x,0,4,124,M);ret(x,0,1,124,C);ret(x+3,0,1,124,E);for(let y=8;y<124;y+=23)ret(x+1,y+22,2,3,[214,166,88])});
  ret(x0-2,0,w+4,4,M);ret(x0-2,3,w+4,1,C);ret(x0-1,4,w+2,2,E);for(let x=x0+1;x<x0+w;x+=5)ret(x,1,2,2,[214,166,88]);ret(x0-2,122,w+4,5,M);ret(x0-2,122,w+4,1,C)}
/* a janela de pedra, com o mesmo sol e a mesma lua */
function janelaEstudo(){const c=paleta(p),noite=noiteDe(),sol=p<.5,u=sol?clamp((p+.03)/.53):clamp((p-.45)/.55);
  const arco=(x,y,x0,x1,y0,y1)=>{const r=x1-x0;return y>=y0?x>=x0&&x<=x1&&y<=y1:Math.hypot(x-x0,y-y0)<=r&&Math.hypot(x-x1,y-y0)<=r};
  const vao=(x,y)=>arco(x,y,77,117,42,78),borda=(x,y)=>arco(x,y,72,122,42,83);
  for(let y=0;y<=83;y++)for(let x=72;x<=122;x++)if(borda(x,y)&&!vao(x,y)){let cor=[138,122,142];if((y>=42&&y%9===0)||(y<42&&(x+y*2)%12===0))cor=[76,62,88];else if(!borda(x-1,y)||!borda(x,y-1))cor=[186,170,180];else if(vao(x-1,y)||vao(x,y-1))cor=[178,160,166];else if(x>117)cor=[96,82,108];px(x,y,cor)}
  const ax=74+u*46,ay=62-Math.sin(Math.PI*u)*42,astro=sol?[255,234,170]:mistura([232,236,250],[255,170,140],augeDe());
  for(let y=0;y<=78;y++)for(let x=77;x<=117;x++)if(vao(x,y)){const k=clamp(y/78)*2,n=Math.min(1,k|0),f=Math.floor((k-n)*5+BAYER[(y&3)*4+(x&3)])/5;
    let cor=mistura(c[n],c[n+1],clamp(f));const dd=Math.hypot(x-ax,y-ay);if(dd<=(sol?5.4:5))cor=(!sol&&Math.hypot(x-ax+2,y-ay+1)<1.5)?tom(astro,.86):astro;else if(dd<=8)cor=mistura(cor,astro,.3);
    else if(noite>.3&&acaso(x*31+y*17)<.03)cor=mistura(cor,[236,232,255],noite);
    /* serras e um castelinho ao longe */
    const serra=68-Math.max(0,9-Math.abs(x-84)*.7)-Math.max(0,7-Math.abs(x-112)*.6)+Math.sin(x*.5);if(y>serra)cor=c[3];if(y>73+Math.sin(x*.3)*1.5)cor=c[5];
    if((x>=108&&x<=110&&y>=56&&y<=68)||(x>=111&&x<=113&&y>=61&&y<=68)||(x===109&&y>=52))cor=c[5];if(noite>.4&&x===109&&y===60)cor=[255,200,110];px(x,y,cor)}
  const T=[34,22,30];
  for(let y=2;y<=78;y++)for(let x=77;x<=117;x++)if(vao(x,y)){if(x===97||y===42||(x!==97&&y>42&&(y-42)%18===0))px(x,y,T);else if(y<42&&(Math.abs(Math.hypot(x-87,y-42)-10)<.6||Math.abs(Math.hypot(x-107,y-42)-10)<.6||Math.abs(Math.hypot(x-97,y-22)-8)<.6))px(x,y,T);else if(x===87||x===107)px(x,y,T,.45)}
  /* peitoril com um vaso e um livro esquecido */
  ret(68,79,59,5,[160,142,160]);ret(68,79,59,1,[208,192,198]);ret(68,83,59,1,[76,62,88]);ret(70,84,55,2,[12,8,18],.5);
  ret(80,74,7,5,[164,88,56]);ret(79,73,9,2,[196,112,70]);[[81,68],[85,69],[83,65],[79,70],[87,71]].forEach(([x,y])=>{linha(83,73,x,y,[54,104,66]);disco2(x,y,1,[96,150,88])});
  livroDeLado(105,76,14,3,COURO[0],false)}
/* a coruja: rosto em disco, tufos, penas em camadas e garras no poleiro de livros */
function coruja(x0,y0){const F=folhaDe(34,40),voa=suave(.62,.72,p)*(1-suave(.9,.96,p)),T=(t*10|0),pisca=T%47<2,
    olha=(t%9)<1.6?-1:((t%9)>6&&(t%9)<7.4?1:0),ar=(t/3.4)%1<.45?1:0,
    P=[140,90,54],E=[96,56,38],L=[184,130,76],CR=[240,218,170],O=[255,196,70],BK=[232,170,70];
  if(voa>.3){const bate=Math.round(Math.sin(t*4)*3);[-1,1].forEach(s=>{const b=17+s*7;F.poli([[b,20],[b+s*10,12+bate],[b+s*9,19+bate],[b+s*11,22+bate],[b+s*7,24],[b+s*8,28],[b,29]],(x,y)=>(y+Math.abs(x-17))%5<2?E:P)});F.contorna()}
  F.poli([[12,32],[22,32],[20,39],[17,36],[14,39]],(x,y)=>x%3===0?E:P);
  F.oval(17,25-ar/2,9.5,10+ar/2,(x,y,u,v)=>u<-.55&&v<.2?L:u>.6?E:P);
  F.oval(17,27,6,7.5,(x,y)=>((x+(y>>1)*2)%4===0&&y%3===0)?E:((x+y)%2===0&&y%3===1?[214,180,130]:CR));
  if(voa<=.3)[-1,1].forEach(s=>F.poli([[17+s*6,19],[17+s*10,24],[17+s*9,33],[17+s*6,35],[17+s*5,28]],(x,y)=>(y+(x&1))%4===0?L:s>0?E:tom(E,1.15)));
  F.contorna();
  const H=folhaDe(34,40),hx=17+olha;
  H.poli([[hx-10,3-ar],[hx-4,7],[hx-9,11]],E);H.poli([[hx+10,3-ar],[hx+4,7],[hx+9,11]],E);
  H.oval(hx,13-ar,10,8.5,(x,y,u,v)=>v<-.6&&(x-hx+30)%3===0?E:u<-.5?L:P);
  H.oval(hx-4,14-ar,4.6,4.8,CR);H.oval(hx+4,14-ar,4.6,4.8,CR);H.contorna();
  [-4,4].forEach(d=>{if(pisca){H.rt(hx+d-2,14-ar,5,1,E);H.rt(hx+d-1,15-ar,3,1,[214,180,130])}else{H.oval(hx+d,14-ar,2.6,2.6,O);H.oval(hx+d+olha*.6,14-ar,1.4,1.6,[20,10,14]);H.p1(hx+d-1+olha,13-ar,[255,252,235])}});
  H.rt(hx-7,9-ar,5,1,E);H.rt(hx+3,9-ar,5,1,E);H.p1(hx-2,10-ar,E);H.p1(hx+2,10-ar,E);H.rt(hx,10-ar,1,6,[214,180,130]);
  H.rt(hx-1,17-ar,3,2,BK);H.p1(hx,19-ar,BK);H.p1(hx,20-ar,[150,100,40]);
  H.g.forEach((c,i)=>{if(c)F.g[i]=c});
  F.poe(x0,y0);
  /* garras por cima da borda do livro */
  [12,20].forEach(d=>{ret(x0+d-1,y0+35,5,2,BK);[0,2,4].forEach(k=>ret(x0+d-1+k,y0+37,1,2,[80,50,26]))})}
function biblioteca(){const auge=augeDe(),noite=noiteDe(),c=paleta(p),voa=suave(.6,.74,p)*(1-suave(.9,.97,p)),
    acesa=p>=ACESA[0]&&p<ACESA[1],dia=clamp(Math.sin(Math.PI*clamp((p+.03)/.53)));
  blocos(0,126,[62,52,76]);
  janelaEstudo();
  /* a luz da janela desce sobre a mesa */
  for(let y=80;y<126;y++){const k=(y-80)/46,sol=p<.5,u=sol?clamp((p+.03)/.53):clamp((p-.45)/.55),cx=97+(.5-u)*30*k,m=20+k*12;for(let x=Math.ceil(cx-m);x<cx+m;x++)px(x,y,sol?[255,224,160]:[140,166,236],sol?.05+dia*.12:.08*noite)}
  /* assoalho e tapete */
  for(let y=126;y<H;y++){const d0=y-92;for(let x=0;x<W;x++){const col=Math.floor((x-97.5)/d0/.36+40),ant=Math.floor((x-98.5)/d0/.36+40);let cor=col&1?[96,60,40]:[84,52,36];if(col!==ant)cor=[46,28,22];px(x,y,y<129?tom(cor,.55):cor)}}
  elipse(97,143,66,10,[96,28,40]);elipse(97,143,62,9,[214,166,88]);elipse(97,143,60,8,[132,34,48]);elipse(97,143,40,5,[52,56,104]);
  estante(0,56,3,voa);estante(139,56,91,voa);
  /* escada encostada na estante */
  for(const dx of [0,11])linha(30+dx,142,43+dx,30,[176,120,70],2);for(let k=1;k<9;k++){const y=142-k*13,x=30+k*1.5;ret(x+1,y,11,2,[140,92,56]);ret(x+1,y,11,1,[200,144,88])}
  /* a mesa: tampo, saia com gaveta, pés torneados e passadeira */
  elipse(97,142,46,3,[8,4,12],.5);
  [[56,0],[133,0]].forEach(([x])=>{ret(x,118,5,24,[92,54,34]);ret(x,118,1,24,[158,104,62]);[[121,7],[130,8],[140,7]].forEach(([y,l])=>{ret(x-(l-5)/2,y,l,2,[132,84,52]);ret(x-(l-5)/2,y,l,1,[178,122,76])})});
  ret(52,110,90,4,[176,122,76]);ret(52,110,90,1,[224,170,110]);ret(52,114,90,1,[82,46,30]);ret(55,115,84,8,[124,76,46]);ret(55,122,84,1,[66,36,26]);
  ret(80,116,34,5,[104,62,38]);ret(80,116,34,1,[60,32,24]);ret(95,117,5,2,[232,190,100]);px(95,117,CLARO);
  for(let x=62;x<72;x+=3)linha(x,110,x+2,113,[150,100,62]);
  /* passadeira vermelha com franja */
  ret(66,108,28,2,[150,34,48]);ret(66,110,8,11,[132,28,44]);ret(66,110,1,11,[196,60,66]);ret(66,119,8,1,[232,190,100]);for(let x=66;x<74;x+=2)ret(x,121,1,2,[232,190,100]);
  /* livro aberto, com as páginas curvas */
  const Lv=folhaDe(44,14);
  Lv.poli([[1,11],[3,4],[12,2],[21,5],[30,2],[39,4],[42,11]],[120,30,44]);
  Lv.poli([[3,10],[5,3],[13,1],[21,5],[21,10],[12,8]],(x,y)=>y>8?[214,196,160]:[244,234,208]);Lv.poli([[22,10],[22,5],[30,1],[38,3],[40,10],[31,8]],(x,y)=>y>8?[196,176,144]:[232,218,190]);
  for(let k=0;k<3;k++){for(let x=7;x<19;x++)if((x*3+k)%7)Lv.p1(x,4+k*2-(x>9&&x<17?1:0),[138,118,104]);for(let x=24;x<37;x++)if((x*5+k)%8)Lv.p1(x,4+k*2-(x>26&&x<35?1:0),[132,112,100])}
  if(tocando&&(t%5)<.9){const f=(t%5)/.9,xp=lerp(38,6,f),sobe=Math.sin(f*Math.PI)*7;Lv.poli([[21,5],[xp,4-sobe],[xp,9-sobe*.5],[21,10]],[252,244,222])}
  Lv.contorna();Lv.poe(72,99);ret(94,108,2,7,[190,44,54]);
  /* tinteiro arrolhado */
  disco2(121,107,3,[30,26,44]);ret(119,102,5,2,[60,56,84]);ret(120,100,3,2,[164,112,66]);px(119,106,[150,160,220]);
  /* castiçal de latão, a vela e a cera que escorre */
  const vx=131,base=104,alt=ceraDe(),gasto=24-alt;
  elipse(vx+1,109,8,2,[150,110,48]);ret(vx-6,108,15,1,[240,202,120]);ret(vx-3,105,9,3,[176,132,58]);ret(vx-4,104,11,1,[240,202,120]);disco2(vx+10,106,3,[200,154,72]);disco2(vx+10,106,1,[60,40,30]);
  const topo=base-alt;ret(vx-2,topo,6,alt,[236,228,204]);ret(vx-2,topo,1,alt,[252,246,228]);ret(vx+2,topo,2,alt,[184,166,140]);ret(vx-2,topo,6,1,[255,250,232]);
  if(gasto>0){ret(vx-3,topo+1,1,Math.min(alt-1,2+(gasto>>1)),[236,228,204]);ret(vx+4,topo+2,1,Math.min(alt-2,1+(gasto>>2)*2),[200,184,156]);ret(vx-1,topo+1,1,Math.min(alt-1,gasto>>2),[255,250,232]);elipse(vx+1,base,3+(gasto>>2),1,[236,228,204])}
  ret(vx,topo-2,1,2,[44,30,26]);
  if(acesa){lume(vx,topo-5,38,OURO,.3,true);lume(vx,topo-5,13,CLARO,.3,true);chama(vx,topo-2,Math.round(3+4*clamp((p-ACESA[0])/.02)),2)}
  else if(p>=ACESA[1])for(let i=0;i<10;i++){const k=i/10;px(vx+Math.sin(k*7+t*2)*(1+k*3),topo-3-i*2,[196,188,206],(1-k)*(1-suave(.97,1,p))*.8)}
  /* pilha de livros que serve de poleiro, e a coruja */
  livroDeLado(36,134,34,8,COURO[2]);livroDeLado(39,127,30,7,COURO[0]);livroDeLado(37,121,32,6,COURO[1]);
  coruja(36,84);
  /* globo ao pé da estante */
  ret(160,136,12,3,[130,86,48]);ret(165,130,2,6,[190,146,70]);disco2(166,122,10,[46,100,140]);disco2(163,119,3,[88,142,90]);disco2(169,125,3,[88,142,90]);disco2(171,117,1,[88,142,90]);px(161,116,[190,230,250]);for(let a=-1.9;a<1.9;a+=.09)px(166+Math.cos(a)*12,122+Math.sin(a)*12,[232,190,100]);
  /* no auge os livros saem das estantes e rodam pela sala */
  if(voa>0){lume(97,100,70,[132,112,255],.26*voa,true);
    for(let i=0;i<60;i++){const a=i/60*6.283+t*.25;if(i%3)px(97+Math.cos(a)*56*voa,106+Math.sin(a)*13,[255,214,130],voa*.8)}
    for(let i=0;i<9;i++){const a=t*.32+i*.698,r=34+acaso(i)*46,x=Math.round(lerp(i%2?26:168,97+Math.cos(a)*r,voa)),y=Math.round(lerp(40+acaso(i+9)*60,44+Math.sin(a*1.6+i)*26+acaso(i+4)*18,voa)),
        bate=Math.round(Math.sin(t*5+i*2)*3),cor=COURO[i%8],B=folhaDe(26,18);
      B.poli([[13,9],[2,6-bate],[1,11-bate],[13,14]],cor);B.poli([[13,9],[24,6-bate],[25,11-bate],[13,14]],tom(cor,.8));
      B.poli([[13,8],[4,4-bate],[3,9-bate],[13,12]],[244,234,206]);B.poli([[13,8],[22,4-bate],[23,9-bate],[13,12]],[224,210,180]);
      for(let k=0;k<2;k++){B.p1(7+k*3,7-Math.round(bate*(.6-k*.25))+k,[138,118,104]);B.p1(16+k*3,9-Math.round(bate*(.2+k*.3))-k,[138,118,104])}B.rt(13,8,1,7,[120,86,44]);B.contorna();B.poe(x-13,y-9);
      for(let k=1;k<6;k++)px(x-Math.cos(a+1.57)*k*3,y-Math.sin(a+1.57)*k*3+k,[255,222,150],voa*(1-k/6))}}
  /* poeira dourada no ar */
  for(let i=0;i<12+auge*24;i++){const k=(t*.04+acaso(i))%1;px(60+acaso(i+2)*76+Math.sin(t*.7+i)*5,112-k*(60+auge*40),i%2?CLARO:[168,196,255],(1-k)*(.35+noite*.4))}}

/* ---------- pastas: o tesouro e o dragão ---------- */
const DR={luz:[232,86,62],base:[176,44,48],sombra:[120,26,44],funda:[78,16,38],ventre:[240,190,104],ventreE:[190,128,62],osso:[244,226,188],ossoE:[176,150,116],fora:[30,6,18],asa:[138,32,58],asaE:[100,22,48]};
/* curva de Bézier cúbica */
const bez=(P,k)=>[0,1].map(n=>{const a=1-k;return a*a*a*P[0][n]+3*a*a*k*P[1][n]+3*a*k*k*P[2][n]+k*k*k*P[3][n]});
/* um tubo de escamas ao longo de uma curva: a luz vem de cima, o ventre tem placas, as escamas seguem o corpo */
function tubo(F,curva,r0,r1,{ventre=0,meio,passo=64,caminho,raio}={}){const pts=[];let comp=0,ant=null;
  for(let i=0;i<=passo;i++){const k=i/passo,q1=caminho?caminho(k):bez(curva,k);if(ant)comp+=Math.hypot(q1[0]-ant[0],q1[1]-ant[1]);ant=q1;
    const r=raio?raio(k):meio===undefined?lerp(r0,r1,k):k<.5?lerp(r0,meio,k*2):lerp(meio,r1,(k-.5)*2);pts.push([q1[0],q1[1],r,comp])}
  const m=Math.max(r0,r1,meio||0),xs=pts.map(v=>v[0]),ys=pts.map(v=>v[1]),
    x0=Math.floor(Math.min(...xs)-m),y0=Math.floor(Math.min(...ys)-m),larg=Math.ceil(Math.max(...xs)+m)-x0+1,alt=Math.ceil(Math.max(...ys)+m)-y0+1,
    perto=new Float32Array(larg*alt).fill(9),qual=new Int16Array(larg*alt);
  pts.forEach(([cx,cy,r],i)=>{for(let y=Math.ceil(cy-r);y<=cy+r;y++)for(let x=Math.ceil(cx-r);x<=cx+r;x++){const d=Math.hypot(x-cx,y-cy)/r,j=(y-y0)*larg+x-x0;if(d<perto[j]){perto[j]=d;qual[j]=i}}});
  for(let y=y0;y<y0+alt;y++)for(let x=x0;x<x0+larg;x++){const j=(y-y0)*larg+x-x0,d0=perto[j],n=qual[j];
    if(d0>1)continue;const A=pts[Math.max(0,n-1)],B=pts[Math.min(pts.length-1,n+1)],tx=B[0]-A[0],ty=B[1]-A[1],tl=Math.hypot(tx,ty)||1;
    let nx=-ty/tl,ny=tx/tl;if(!caminho&&(ny>0||(ny===0&&nx>0))){nx=-nx;ny=-ny}
    const v=((x-pts[n][0])*nx+(y-pts[n][1])*ny)/pts[n][2],s=pts[n][3];let cor;
    if(ventre&&v*ventre<-.38){cor=(Math.round(s)%5===0)?DR.ventreE:v*ventre<-.8?DR.ventreE:DR.ventre}
    else{cor=v>.62?DR.luz:v>-.12?DR.base:v>-.6?DR.sombra:DR.funda;
      /* escamas em fileiras desencontradas */
      const fila=Math.floor((v+1)*pts[n][2]/3.4),col=(s+(fila&1)*2.5)%5,lin=((v+1)*pts[n][2])%3.4;
      if(pts[n][2]>3.5&&v<.8&&v>-.85){if(lin<1&&col>.5&&col<4)cor=tom(cor,.74);else if(col<1&&lin<2.4)cor=tom(cor,.76);else if(lin>2.4&&col>1.5&&col<3)cor=tom(cor,1.2)}}
    F.p1(x,y,cor)}
  return pts}
function espinhos(F,pts,cada,alt,fixo){let prox=cada*.6;for(let i=1;i<pts.length-1;i++){const [x,y,r,s]=pts[i];if(s<prox)continue;prox=s+cada;
    const A=pts[i-1],B=pts[i+1],tx=B[0]-A[0],ty=B[1]-A[1],tl=Math.hypot(tx,ty)||1;let nx=-ty/tl,ny=tx/tl;if(!fixo&&ny>0){nx=-nx;ny=-ny}
    const h=Math.min(alt,r*.7+1.5),ux=tx/tl,uy=ty/tl,b=[x+nx*(r-1),y+ny*(r-1)];
    F.poli([[b[0]-ux*2.6,b[1]-uy*2.6],[b[0]+nx*h+ux*1.8,b[1]+ny*h+uy*1.8],[b[0]+ux*2.6,b[1]+uy*2.6]],DR.osso);F.p1(b[0]+ux,b[1]+uy,DR.ossoE)}}
/* a perna: coxa forte, canela e a pata com três garras */
function perna(F,anca,joelho,pe,r,longe){const c=longe?DR.sombra:DR.base,l=longe?DR.base:DR.luz;
  tubo(F,[anca,anca,joelho,joelho],r,r*.55);tubo(F,[joelho,joelho,pe,pe],r*.55,r*.38);
  F.oval(pe[0]-3,pe[1]+1,6,3,(x,y,u,v)=>v<-.3?l:c);
  [-8,-4,0].forEach(d=>{F.rt(pe[0]+d,pe[1]+2,3,2,DR.osso);F.p1(pe[0]+d-1,pe[1]+4,DR.ossoE);F.p1(pe[0]+d,pe[1]+4,DR.osso)})}
/* a asa: ombro, cotovelo, punho e três dedos com a membrana esticada entre eles */
function asa(F,o,cot,pun,dedos,longe){const mem=longe?DR.asaE:DR.asa,osso=longe?DR.sombra:DR.base;
  const borda=[pun];dedos.forEach((d,i)=>{const ant=i?dedos[i-1]:pun;if(i)borda.push([(ant[0]+d[0])/2+(o[0]-(ant[0]+d[0])/2)*.2,(ant[1]+d[1])/2+(o[1]-(ant[1]+d[1])/2)*.2]);borda.push(d)});
  const fim=dedos[dedos.length-1];borda.push([(fim[0]+o[0])/2,(fim[1]+o[1])/2+4]);
  F.poli([o,cot,...borda],(x,y)=>{const dd=Math.hypot(x-pun[0],y-pun[1]);return dd<12?tom(mem,1.3):dd<22?tom(mem,1.12):mem});
  dedos.forEach(d=>{tubo(F,[pun,pun,d,d],1.6,.6,{passo:30});F.p1(d[0],d[1],DR.osso);F.p1(d[0]+1,d[1]+1,DR.osso)});
  tubo(F,[o,o,cot,cot],4,2.6,{passo:30});tubo(F,[cot,cot,pun,pun],2.6,2,{passo:30});
  F.poli([[pun[0]-2,pun[1]-1],[pun[0]-1,pun[1]-7],[pun[0]+2,pun[1]-1]],DR.osso);F.oval(pun[0],pun[1],2,2,osso)}
/* a cabeça, olhando para a esquerda; (x,y) é o alto do pescoço: testa alta, focinho curto e fundo, queixo forte */
function cabeca(F,x,y,orelha){const P=(a,b)=>[x+a,y+b],q1=0,
    chifre=(a,b,m,n,c,d,r)=>tubo({p1:(X,Y)=>F.p1(X,Y,(X*2+Y)%7<2?DR.ossoE:DR.osso)},[P(a,b),P(m,n),P(c-4,d-1),P(c,d)],r,.5,{passo:34});
  /* chifres que saem de trás da testa e barbatana da face */
  chifre(2,-10,10,-17,22,-15,2.8);
  F.poli([P(5,-2),P(15,-6-orelha),P(11,0),P(16,3-orelha),P(9,4),P(12,10),P(3,8)],DR.asa);F.p1(x+10,y-2,DR.asaE);F.p1(x+9,y+5,DR.asaE);
  /* mandíbula: funda atrás, com queixo na frente */
  F.poli([P(3,3),P(6,8),P(2,12),P(-5,11),P(-11,10+q1),P(-15,9+q1),P(-15,6+q1),P(-11,7+q1*.8),P(-4,6)],(X,Y)=>Y>y+9+q1*(x-X)/15?DR.funda:DR.sombra);
  F.poli([P(-13,9+q1),P(-12,13+q1),P(-10,10+q1)],DR.osso);F.poli([P(-4,11),P(-3,15),P(0,11)],DR.osso);
  /* crânio alto e redondo */
  F.oval(x-1,y-3,8.5,8.5,(X,Y,u,v)=>v<-.5?DR.luz:v>.55?DR.sombra:DR.base);
  /* focinho: desce da testa numa curva e levanta na narina */
  F.poli([P(-6,-6),P(-9,-3),P(-12,-2),P(-14,-4),P(-17,-4),P(-19,-1),P(-19,3),P(-16,5),P(-3,6),P(2,1)],(X,Y)=>Y<y-1?DR.luz:Y>y+2?DR.sombra:DR.base);
  F.oval(x-16,y-2,3,2.8,(X,Y,u,v)=>v<-.2?DR.luz:DR.base);
  F.rt(x-17,y-3,2,2,DR.fora);F.p1(x-15,y-3,DR.sombra);F.p1(x-17,y-4,[255,148,104]);F.p1(x-16,y-4,[255,148,104]);
  /* bochecha arredondada e linha da boca */
  for(let a=.2;a<2.5;a+=.2){F.p1(x+Math.cos(a)*5,y+2+Math.sin(a)*5,DR.funda);F.p1(x+Math.cos(a)*4,y+2+Math.sin(a)*4,DR.base)}
  for(let a=-16;a<=-3;a++)F.p1(x+a,y+5,DR.funda);
  /* duas presas em cima e uma embaixo */
  [[-15,3],[-8,2]].forEach(([a,n])=>{for(let j=0;j<n;j++){F.p1(x+a,y+6+j,DR.osso);if(j<n-1)F.p1(x+a+1,y+6+j,DR.osso)}});
  F.p1(x-11,y+5+q1,DR.osso);F.p1(x-11,y+4+q1,DR.osso);
  chifre(-1,-10,6,-19,18,-21,2.3);
  /* escamas na testa, arcada saliente e olho */
  [[-1,-9],[2,-7],[-4,-10],[4,-3],[-11,0],[-8,1],[3,-10]].forEach(([a,b])=>{F.p1(x+a,y+b,DR.sombra);F.p1(x+a+1,y+b,DR.sombra)});
  F.poli([P(-10,-5),P(-7,-9),P(1,-8),P(3,-5),P(-3,-6)],DR.funda);F.rt(x-7,y-10,6,1,DR.luz);F.poli([P(-9,-8),P(-9,-12),P(-6,-9)],DR.osso);
  F.rt(x-7,y-3,6,1,DR.fora);F.p1(x-8,y-4,DR.fora);F.p1(x-1,y-4,DR.fora);F.rt(x-6,y-4,4,1,DR.sombra)}
/* o bicho inteiro, dormindo enrolado no ouro: respira, mexe a ponta da cauda e a barbatana de vez em quando */
const DRAGOES=new Map();
function dragaoDoTesouro(){
  const r=(t%4.4)/4.4<.45?1:0,m=t%9,w=m<1.6?Math.round(Math.sin(m/1.6*Math.PI)*6):0,o=(t%6.5)>5.9?((t*10|0)&1?2:1):0,chave=[r,w,o].join();
  const guardado=DRAGOES.get(chave);if(guardado){guardado.F.poe();return guardado.cabeca}
  const F=folhaDe(W,H),pc=[[114,99],[100,108],[90,94],[78,113]];
  /* asa de lá */
  asa(F,[128,88],[146,72],[160,86],[[172,100],[168,108],[158,110]],true);F.contorna(DR.fora);
  /* patas de lá */
  perna(F,[148,104],[138,116],[124,118],9,true);perna(F,[118,106],[108,116],[96,119],7,true);F.contorna(DR.fora);
  /* corpo e pescoço são um tubo só, da anca à nuca, sem emenda no peito */
  const tronco=[[154,108],[148,88],[126,89],[114,99]],
    caminho=q=>q<.45?bez(tronco,q/.45):bez(pc,(q-.45)/.55),
    PERFIL=[[0,15],[.2,21+r],[.42,17+r*.5],[.56,13],[.72,9.5],[1,6.5]],
    raio=q=>{const i=Math.max(1,PERFIL.findIndex(v=>v[0]>=q)),[a,ra]=PERFIL[i-1],[b,rb]=PERFIL[i];return lerp(ra,rb,(q-a)/(b-a))};
  const lombo=tubo(F,null,15,6,{caminho,raio,ventre:1,passo:130});
  espinhos(F,lombo,8,8,true);F.contorna(DR.fora);
  /* cauda que dá a volta pela frente */
  const cauda=tubo(F,[[156,108],[196,96],[190,140],[150,132]],11,6,{passo:80}),
    ponta=tubo(F,[[150,132],[132,128],[120,142-w*.3],[98,136-w]],6,2.2,{passo:60});
  espinhos(F,cauda,7,6);espinhos(F,ponta,6,5);
  F.poli([[99,136-w],[92,130-w],[80,137-w],[93,143-w]],DR.asa);F.poli([[99,136-w],[92,130-w],[86,134-w]],DR.base);F.contorna(DR.fora);
  /* coxa e braço de cá */
  F.oval(148,113,14,13,(x,y,u,v)=>u*.4+v*.8<-.5?DR.luz:u*.4+v*.8>.4?DR.sombra:((x+(y>>2)*3)%6===0&&y%4<2)?DR.sombra:DR.base);
  perna(F,[148,115],[136,124],[126,126],7,false);F.contorna(DR.fora);
  perna(F,[116,110],[106,122],[86,126],8,false);F.contorna(DR.fora);
  /* asa de cá, dobrada no dorso */
  asa(F,[134,94],[150,70],[134,78],[[158,88],[168,98],[170,108]],false);F.contorna(DR.fora);
  /* cabeça deitada sobre as patas, de olhos fechados */
  const [hx,hy]=pc[3],C=folhaDe(W,H);
  cabeca(C,hx,hy-r,o);C.contorna(DR.fora);C.g.forEach((c,i)=>{if(c)F.g[i]=c});
  F.poe();
  DRAGOES.set(chave,{F,cabeca:[hx,hy-r]});
  return[hx,hy-r]}
/* uma moeda deitada: aro, face e brilho */
function moeda(x,y,l,luz){const f=c=>tom(c,luz);
  ret(x+1,y,l-2,1,f([255,232,140]));ret(x,y+1,l,1,f([226,166,52]));ret(x+1,y+2,l-2,1,f([138,86,28]));px(x,y+1,f([255,214,100]));px(x+l-1,y+1,f([150,96,32]));if(l>4)ret(x+2,y+1,l-4,1,f([246,194,70]))}
/* o monte: volume por faixas e moedas assentadas seguindo a superfície */
function monte(alto,cresce){const topo=x=>Math.round(alto(x));
  for(let x=0;x<W;x++){const y0=topo(x),inc=topo(x+4)-topo(x-4);for(let y=y0;y<H;y++){const d=y-y0,v=d+Math.sin(x*.19+y*.07)*3-inc*.6;
      px(x,y,v<3?[232,174,58]:v<9?[202,142,44]:v<17?[168,110,36]:v<27?[132,82,32]:[100,60,30])}
    px(x,y0,[255,224,122]);px(x,y0-1,[70,40,24])}
  for(let l=0;l<13;l++)for(let n=0;n<34;n++){const a=acaso(n*13+l*71),x=Math.round(n*6+(l%2)*3+a*3-4),y=topo(x+2)+l*4+(acaso(n*7+l*3)*2|0)-1;
    if(y>148||acaso(n*31+l*17)<(l<2?.12:.34+l*.02))continue;moeda(x,y,4+(a*3|0),Math.max(.62,1.08-l*.055-(topo(x+4)-topo(x-4))*.012))}}
function joia(x,y,cor){ret(x+1,y,3,1,tom(cor,1.5));ret(x,y+1,5,2,cor);ret(x+1,y+3,3,1,tom(cor,.65));ret(x+2,y+4,1,1,tom(cor,.5));px(x+1,y+1,[255,255,255]);ret(x+3,y+2,2,1,tom(cor,.7))}
function taca(x,y){const O=[246,196,80],E=[160,104,36],L=[255,232,150];ret(x-1,y-1,11,1,[40,20,16]);ret(x,y,9,2,L);ret(x,y+2,9,3,O);ret(x+1,y+5,7,1,O);ret(x+2,y+6,5,1,E);ret(x+3,y+7,3,4,O);ret(x+1,y+11,7,2,O);ret(x+1,y+12,7,1,E);ret(x+7,y+2,2,3,E);ret(x+1,y+1,1,4,L);ret(x+4,y+3,2,2,[196,44,60]);ret(x+1,y,7,1,[120,70,30])}
function coroa(x,y){const O=[246,196,80],L=[255,234,156],E=[150,96,34];for(const d of [0,6,12]){ret(x+d,y,2,5,O);px(x+d,y-1,L);px(x+d+1,y-2,[220,60,80])}tri([x+2,y+5],[x+4,y+1],[x+6,y+5],O);tri([x+8,y+5],[x+10,y+1],[x+12,y+5],O);ret(x,y+5,14,4,O);ret(x,y+5,14,1,L);ret(x,y+8,14,1,E);ret(x+2,y+6,2,2,[60,140,220]);ret(x+6,y+6,2,2,[220,50,70]);ret(x+10,y+6,2,2,[70,190,120])}
function cofre(x,y,abre){const M=[134,82,44],E=[82,46,28],O=[232,190,96],L=[255,226,140];
  elipse(x+18,y+19,22,3,[60,34,20],.6);
  ret(x-1,y-1,38,20,[30,14,12]);ret(x,y,36,18,M);for(let k=4;k<18;k+=5)ret(x,y+k,36,1,E);ret(x,y,36,2,O);ret(x,y,36,1,L);ret(x,y+15,36,3,[150,108,56]);[0,7,26,33].forEach(d=>{ret(x+d,y,3,18,O);px(x+d+1,y+4,E);px(x+d+1,y+12,E)});ret(x+14,y+2,8,8,L);ret(x+15,y+3,6,6,O);ret(x+17,y+5,2,3,[40,22,14]);
  if(abre>.5){ret(x,y-18,36,13,[30,14,12]);ret(x+1,y-17,34,11,E);ret(x+3,y-15,30,9,[104,30,44]);ret(x+1,y-17,34,2,O);[1,7,27,33].forEach(d=>ret(x+d,y-17,2,11,O));
    ret(x,y-6,36,6,[30,14,12]);for(let i=0;i<22;i++)moeda(x+1+acaso(i)*29|0,y-5+acaso(i+40)*4|0,5,1.1);joia(x+6,y-7,[60,140,220]);joia(x+22,y-8,[220,50,70]);for(let i=0;i<5;i++)px(x+3+i*7,y-7+(i%2),CLARO);
    ret(x+28,y-4,2,9,[240,236,224]);ret(x+29,y+5,3,2,[240,236,224])}
  else{ret(x-1,y-9,38,9,[30,14,12]);ret(x,y-8,36,8,M);ret(x+1,y-9,34,1,L);ret(x,y-5,36,1,E);[0,7,26,33].forEach(d=>ret(x+d,y-8,3,8,O))}}
function tesouro(){const auge=augeDe(),noite=noiteDe(),c=paleta(p),cresce=suave(0,.7,p)*(1-suave(.93,1,p)),abre=suave(.1,.2,p)*(1-suave(.93,.98,p));
  /* a cripta: parede de pedra que escurece no alto e três arcos de abóbada */
  blocos(0,H,[58,52,76],26,12);
  for(let y=0;y<34;y++)ret(0,y,W,1,[10,7,18],.6*(1-y/34));
  /* o grande arco do fundo, com grade, por onde se vê a hora */
  {const arco=(x,y,r)=>y>=52?Math.abs(x-64)<=r&&y<118:Math.hypot(x-64,y-52)<=r,sol=p<.5,u=sol?clamp((p+.03)/.53):clamp((p-.45)/.55),ax=36+u*56,ay=68-Math.sin(Math.PI*u)*40,astro=sol?[255,234,170]:mistura([232,236,250],[255,170,140],auge);
    for(let y=16;y<118;y++)for(let x=26;x<=102;x++){if(!arco(x,y,36))continue;
      if(!arco(x,y,29)){const a=Math.atan2(y-52,x-64),junta=y<52?Math.abs(((a+6.283)*6.5)%1)<.13:y%11===0;px(x,y,junta?[56,46,70]:!arco(x,y,34)?[148,132,154]:!arco(x,y,31)?[118,104,130]:[84,72,100]);continue}
      const k=clamp((y-23)/90)*2,n=Math.min(1,k|0),f=Math.floor((k-n)*5+BAYER[(y&3)*4+(x&3)])/5;let cor=mistura(c[n],c[n+1],clamp(f));const dd=Math.hypot(x-ax,y-ay);
      if(dd<=6)cor=astro;else if(dd<=9)cor=mistura(cor,astro,.3);else if(noite>.3&&acaso(x*31+y*17)<.025)cor=mistura(cor,[236,232,255],noite);
      const serra=92-Math.max(0,16-Math.abs(x-48)*.8)-Math.max(0,11-Math.abs(x-86)*.6)+Math.sin(x*.4);if(y>serra)cor=c[3];if(y>103+Math.sin(x*.25)*2)cor=c[5];px(x,y,cor)}
    for(let x=42;x<=92;x+=10)for(let y=23;y<118;y++)if(arco(x,y,29)){px(x,y,[26,20,34]);px(x+1,y,[60,52,74])}for(const y of [52,86])ret(36,y,57,2,[26,20,34]);
    for(let y=40;y<H;y++){const k=(y-40)/110,cx=64+k*34+(.5-u)*24*k,m=16+k*22;for(let x=Math.ceil(cx-m);x<cx+m;x++)px(x,y,sol?mistura(c[2],[255,236,190],.4):[140,166,236],.07)}}
  /* colunas com capitel */
  [14,172].forEach(x=>{ret(x+10,20,3,120,[10,6,16],.45);ret(x-1,20,11,120,[22,14,30]);ret(x,20,9,120,[104,92,118]);ret(x+1,20,2,120,[146,132,156]);ret(x+6,20,3,120,[70,60,86]);for(let y=44;y<140;y+=17)ret(x,y,9,1,[60,50,76]);
    ret(x-4,13,17,7,[22,14,30]);ret(x-3,14,15,5,[128,114,138]);ret(x-3,14,15,1,[184,170,182]);ret(x-1,19,11,2,[92,80,108])});
  /* flâmulas com o brasão do dragão */
  [118,146].forEach((x,n)=>{const o=Math.round(Math.sin(t*.9+n)*1);ret(x-2,21,18,2,[176,132,64]);for(let y=23;y<60;y++){const d=Math.round(o*(y-23)/36);for(let i=0;i<14;i++){if(y>52&&Math.abs(i-6.5)<(y-52))continue;px(x+i+d,y,i<1||i>12?[232,190,96]:i<4?[140,30,48]:[112,22,44])}}
    const d=Math.round(o*.5);tri([x+3+d,34],[x+7+d,29],[x+11+d,34],[232,190,96]);tri([x+3+d,34],[x+7+d,44],[x+11+d,34],[232,190,96]);ret(x+6+d,34,2,4,[112,22,44]);px(x+5+d,32,[112,22,44]);px(x+8+d,32,[112,22,44])});
  /* tochas nas colunas */
  [18,176].forEach((x,n)=>{ret(x-2,62,5,3,[196,150,70]);ret(x-1,65,3,9,[100,62,38]);ret(x-1,65,1,9,[150,100,60]);ret(x-3,61,7,1,[240,202,120]);lume(x,52,30,OURO,.3,true);chama(x,60,10+(acaso((q>>1)+n*9)*3|0),n*4)});
  /* o ouro do fundo */
  const G=cresce*14;
  const fundo=x=>135-G*.7-Math.max(0,1-((x-40)/34)**2)*(8+G*.5)-Math.max(0,1-((x-146)/62)**2)*(22+G*.3)+Math.sin(x*.11)*1.6;
  monte(fundo,cresce);
  /* sombra do dragão sobre o ouro */
  elipse(136,130,52,7,[50,24,20],.55);
  const [hx,hy]=dragaoDoTesouro();
  /* a fumacinha das narinas e os z do sono */
  for(let i=0;i<4;i++){const k=(t*.22+i/4)%1,x=Math.round(hx-19-k*14),y=Math.round(hy-5-k*17),m=1+(k*2.5|0);disco2(x,y,m,[204,196,216],.55*(1-k));px(x-m+1,y-m+1,[240,236,248],.7*(1-k))}
  for(let i=0;i<3;i++){const k=(t*.2+i/3)%1,n=k<.4?4:k<.75?5:6,x=Math.round(hx+2-k*20),y=Math.round(hy-24-k*30),al=1-k*.65,c=[232,228,255];
    ret(x+1,y+1,n,1,[20,10,30],al*.6);ret(x,y,n,1,c,al);for(let j=1;j<n-1;j++)px(x+n-1-j,y+j,c,al);ret(x,y+n-1,n,1,c,al)}
  /* o ouro da frente e o que dorme nele */
  const frente=x=>146-G*.6-Math.max(0,1-((x-34)/40)**2)*(6+G*.4)-Math.max(0,1-((x-188)/26)**2)*9+Math.sin(x*.13+2)*1.5;
  monte(frente,cresce);
  ret(6,130,3,20,[180,190,210]);ret(6,130,1,20,[232,238,250]);ret(1,128,13,2,[232,190,96]);ret(6,121,3,7,[120,70,40]);disco2(7,119,2,[240,200,100]);
  cofre(18,Math.round(122-G*.5),abre);
  taca(64,Math.round(132-G*.3));coroa(96,Math.round(139-G*.4));taca(180,Math.round(124-G*.3));
  [[112,143,[60,140,220]],[56,141,[70,190,120]],[160,141,[220,50,70]],[10,139,[196,70,200]]].forEach(([x,y,cor])=>joia(x,Math.round(y-G*.3),cor));
  if(abre>.5)lume(36,Math.round(116-G*.5),22,[255,224,130],.3,true);
  lume(96,134,86,[255,180,70],.08+cresce*.08,true);
  /* uns poucos brilhos, um de cada vez */
  for(let i=0;i<7;i++){const f=(t*.45+acaso(i+2))%1;if(f>.16)continue;const x=Math.round(20+acaso(i*5+(t*.45+acaso(i+2)|0))*160),y=Math.round(frente(x)+2+acaso(i)*5);px(x,y,CLARO);if(f>.04&&f<.12){ret(x-2,y,5,1,CLARO,.8);ret(x,y-2,1,5,CLARO,.8)}}
}

/* ================= as abas ================= */
const pintarCastelo=pintar,listaCancoes=lista;
const CENAS=[pintarCastelo,...[galeria,salao,biblioteca,tesouro].map(f=>()=>{d.fill(255);f();ctx.putImageData(img,0,0)})];
pintar=()=>CENAS[aba]();
const ALB=['Eclipse Lento','Sal e Ferro','Jardim Fechado','Águas Fundas','Claustro','Lampiões'];
const ART=['Velas do Norte','Marta Corvo','Os Vigias','Lira Funda','Coro de Pedra','Irmãos Brasa'];
const desenho=(w,h,f)=>{const cv=document.createElement('canvas');cv.width=w;cv.height=h;const x=cv.getContext('2d');f((c,a,b,l=1,e=1)=>{x.fillStyle=c;x.fillRect(a,b,l,e)});return cv};
const livro=i=>desenho(22,24,r=>{const [c,l,s]=[['#a82f38','#d2545a','#641820'],['#2f7254','#4c9c76','#1a4632'],['#3c58a4','#5e7cc8','#223268'],['#946c24','#c89a38','#58400e'],['#72387c','#9e58a8','#46204e']][i%5];
  r('#000',2,1,18,22);r(s,3,2,16,20);r(c,5,2,14,17);r(l,5,2,14,1);r('#efe2c2',5,19,14,2);r('#f0cf7a',8,6,8,1);r('#f0cf7a',8,13,8,1);r('#f0cf7a',11,8,2,4);r('#d8383c',15,19,2,5)});
const bau=aberto=>desenho(24,22,r=>{const base=()=>{r('#000',1,10,22,11);r('#8a582c',2,11,20,9);r('#d9b45c',2,11,20,1);r('#d9b45c',5,11,2,9);r('#d9b45c',17,11,2,9);r('#f2d58a',10,11,4,4)};
  if(aberto){r('#000',2,1,20,7);r('#9a6832',3,2,18,5);r('#d9b45c',6,2,2,5);r('#d9b45c',16,2,2,5);r('#ffe08a',3,8,18,3);r('#fff4c0',6,7,3,2);r('#d8383c',11,8,2,2);r('#fff4c0',15,7,2,2)}
  else{r('#000',2,4,20,7);r('#9a6832',3,5,18,5);r('#b8844a',4,5,16,1);r('#d9b45c',5,5,2,6);r('#d9b45c',17,5,2,6)}base()});
/* capas dos álbuns em pixel, 40x40, paradas como os quadros da galeria */
const capaAlbum=i=>desenho(40,40,r=>{
  const disco=(cx,cy,raio,c)=>{for(let j=-raio;j<=raio;j++){const m=Math.floor(Math.sqrt(raio*raio+raio*.8-j*j));r(c,cx-m,cy+j,m*2+1,1)}};
  const faixa=cores=>cores.forEach((c,n)=>{const h=Math.ceil(40/cores.length);r(c,0,n*h,40,h);if(n)for(let x=n&1;x<40;x+=2)r(c,x,n*h-1)});
  const estrelas=(n,s,alt)=>{for(let k=0;k<n;k++)r('#e8e0f8',acaso(k*7+s)*40|0,acaso(k*13+s)*alt|0)};
  if(i===0){faixa(['#14081a','#2a0c22','#4a1028','#7a1c2c','#a8342c']);estrelas(16,2,20);r('#c8502c',0,29,40,4);r('#e88040',5,31,30,5);disco(20,12,10,'#c8502c');disco(20,12,9,'#ffd27a');disco(19,11,8,'#12060e');
    for(let x=0;x<40;x++){const h=6+Math.abs(x-20)*-.25+acaso(x/4|0)*3+5;r('#0c0610',x,40-h|0,1,h+1|0)}r('#0c0610',15,24,4,9);r('#0c0610',20,21,4,12);r('#0c0610',14,23,6,1);r('#0c0610',21,19,2,2);r('#ffd27a',17,28,1,2);r('#ffd27a',22,25,1,2)}
  if(i===1){faixa(['#14303e','#1e4a56','#3a6e70','#8aa89a']);disco(31,9,4,'#e8ecd8');r('#d8d0b8',0,29,40,11);for(let x=0;x<40;x++){const h=Math.round(Math.sin(x*.22)*2+2);r('#f0ead6',x,29-h,1,h);r('#a89c86',x,36+(x>>2)%2,1,4)}
    r('#10141c',18,6,4,24);r('#c2ccd8',19,7,2,23);r('#eef4fa',19,7,1,22);r('#10141c',12,26,16,4);r('#c99a48',13,27,14,2);r('#10141c',17,29,6,7);r('#6a3a2a',18,29,4,5);r('#c99a48',18,35,4,2);r('#d8383c',19,27,2,2);r('#a89c86',10,33,9,1);r('#a89c86',22,34,9,1)}
  if(i===2){faixa(['#20142c','#3a2040','#5a2c4a','#7c4058']);disco(20,17,13,'#e8a8b8');r('#e8a8b8',7,17,27,19);disco(20,17,11,'#2a4a38');r('#2a4a38',9,17,23,19);for(let k=0;k<46;k++)r(k%3?'#3e6a44':'#5c8c50',10+acaso(k)*19|0,10+acaso(k+50)*24|0,2,2);
    for(const [x,y] of [[13,16],[25,12],[21,24],[12,30],[27,29]]){disco(x,y,2,'#c02c48');r('#ff8a90',x-1,y-1,1,1);r('#70122c',x,y,1,1)}for(let x=8;x<34;x+=4){r('#10080e',x,20,1,18);r('#f0cf7a',x,19,1,1)}r('#10080e',8,23,25,1);r('#10080e',8,34,25,1);r('#140a14',0,36,40,4)}
  if(i===3){faixa(['#2e7c84','#1c5a6c','#123e56','#0a2640','#061628']);r('#9ad8d0',0,3,40,1);for(let x=0;x<40;x+=7){r('#6ab8b8',x,4,4,1);r('#4a98a0',x+3,6,3,1)}
    for(let y=5;y<34;y++){r('#4a98a0',10+(y>>2),y,2,1);if(y%2)r('#4a98a0',24+(y>>2),y,3,1)}
    disco(17,24,6,'#061420');for(let k=0;k<12;k++)r('#061420',21+k,20+(k>>2),2,Math.max(2,9-k*.7|0));r('#061420',33,18,3,3);r('#061420',33,26,3,3);r('#061420',32,21,2,6);r('#3a7080',12,21,9,1);r('#e8f0d0',13,23,1,1);
    for(const [x,y] of [[8,17],[9,13],[7,9]])r('#c8f0e8',x,y,2,2);for(let x=0;x<40;x+=3)r('#04101c',x,36+(x%9<4?0:2),3,4)}
  if(i===4){r('#3a2418',0,0,40,40);for(let y=0;y<40;y+=5)for(let x=(y%10?4:0)-4;x<40;x+=9)r('#4a3020',x,y,8,4);
    for(const x of [3,15,27]){r('#d8b070',x,12,10,20);r('#d8b070',x+1,10,8,2);r('#d8b070',x+3,8,4,2);r('#f2ca94',x+1,13,8,19);r('#f2ca94',x+3,10,4,3);r('#6a90a0',x+2,13,6,11);r('#6a90a0',x+4,11,2,2);r('#3e5c48',x+2,24,6,8);r('#2a4030',x+2,28,6,4);r('#8a6038',x,12,1,20)}
    r('#2a180f',0,32,40,8);for(let x=-2;x<40;x+=8){r('#6a4830',x+3,33,4,2);r('#6a4830',x,37,5,3)}r('#140a0e',18,22,4,10);disco(20,21,2,'#140a0e');r('#140a0e',17,28,6,4)}
  if(i===5){faixa(['#16142a','#22203c','#302c4c','#3c3454']);estrelas(14,9,16);for(const [x,alt] of [[9,11],[30,17]]){const y=38-alt-9;disco(x,y+2,8,'#4a3a40');disco(x,y+2,5,'#7a5234');r('#08060c',x,y+9,1,40-y);r('#08060c',x-3,y-2,7,1);r('#e8a040',x-2,y-1,5,7);r('#fff0b0',x-1,y,3,4);r('#08060c',x-3,y+6,7,2);r('#08060c',x,y-4,1,2);r('#08060c',x,y-1,1,7)}
    r('#0c0a14',0,36,40,4);for(const [x,l] of [[3,12],[24,13]])r('#8a5c38',x,37,l,1);r('#0c0a14',17,30,4,6);r('#0c0a14',18,27,3,3);r('#c02c40',17,31,1,4)}
});

/* as capas das canções passam a ser as mesmas gravuras em pixel dos álbuns */
CAPAS.forEach((_,i)=>CAPAS[i]=capaAlbum(i).toDataURL());
const linhaDe=(i,anima,extra,titulo,sub,fim='')=>`<button class="linha${escolha===i?' toca':''}" data-e="${i}" style="${anima?`animation-delay:${i*45}ms`:'animation:none'}">${extra}<span class="nome"><b>${titulo}</b><i>${sub}</i></span>${fim}</button>`;
function desenharRetratos(){document.querySelectorAll('[data-bicho]').forEach(e=>{const i=+e.dataset.bicho,cv=retratoDe(i);cv.className='retrato';cv.dataset.bicho=i;e.replaceWith(cv)})}
lista=function(anima){
  $('fone').dataset.aba=aba;
  const [titulo,sub]=[['Canções','214 músicas · por título'],['Álbuns','38 álbuns'],['Artistas','26 artistas'],['Listas','5 listas suas'],['Pastas','6 pastas']][aba];
  $('cabeca').querySelector('h2').innerHTML=`${titulo}<small>${sub}</small>`;
  if(aba===0){listaCancoes(anima);return}
  $('mini').querySelector('b').textContent=MUS[atual][0];$('mini').querySelector('i').textContent=MUS[atual][1];
  const l=$('lista'),y=l.scrollTop,atraso=i=>anima?`animation-delay:${i*55}ms`:'animation:none';
  if(aba===1)l.innerHTML=`<div class="grade">${ALB.map((n,i)=>`<button class="album${escolha===i?' aberto':''}" data-e="${i}"><span class="caixa"><span data-capa="${i}"></span>${escolha===i?'<span class="selo" aria-label="tocando"><u></u><u></u><u></u></span>':''}</span><b>${n}</b><i>${ART[i]}</i></button>`).join('')}</div>`;
  if(aba===2)l.innerHTML=ART.map((n,i)=>linhaDe(i,anima,`<span data-bicho="${i}"></span>`,n,`${4+i*3} músicas`)).join('');
  if(aba===3)l.innerHTML=[['Favoritas',24],['Para a estrada',41],['Noite calma',17],['Treino',33],['Chuva',12]].map(([n,m],i)=>linhaDe(i,anima,`<span data-livro="${i}"></span>`,n,`${m} músicas`)).join('');
  if(aba===4)l.innerHTML=[['Música',128],['Downloads',37],['Áudios',9],['Gravações',4],['Viagem',52],['Podcasts',6]].map(([n,m],i)=>linhaDe(i,anima,`<span data-bau="${i}"></span>`,n,`${m} músicas`)).join('');
  desenharRetratos();
  l.querySelectorAll('[data-capa]').forEach(e=>{const c=capaAlbum(+e.dataset.capa);c.className='capaz';e.replaceWith(c)});
  l.querySelectorAll('[data-livro]').forEach(e=>{const c=livro(+e.dataset.livro);c.className='peca';e.replaceWith(c)});
  l.querySelectorAll('[data-bau]').forEach(e=>{const c=bau(+e.dataset.bau===escolha);c.className='peca';e.replaceWith(c)});
  l.querySelectorAll('[data-e]').forEach(b=>b.onclick=e=>{if(aba!==1)faiscas(e);escolha=+b.dataset.e===escolha?-1:+b.dataset.e;lista(false)});
  l.scrollTop=y};
[...$('abas').querySelectorAll('button')].forEach((b,i)=>{const antigo=b.onclick;b.onclick=e=>{antigo(e);aba=i;escolha=-1;$('fone').classList.remove('rolou');lista(true);$('lista').scrollTop=0;pintar()}});
const miudas=miudezas;miudezas=()=>{miudas();if(aba===2&&q%3===0){document.querySelectorAll('canvas[data-bicho]').forEach(cv=>{const n=retratoDe(+cv.dataset.bicho),x=cv.getContext('2d');x.clearRect(0,0,34,34);x.drawImage(n,0,0)})}};
const NOTAS=['Entardece, os lampiões acendem e, no auge, a aurora passa sobre o castelo.','A luz do dia atravessa o vitral e anda pelo chão; o gato passeia, senta, se lambe, se espreguiça e no fim dorme.','Os músicos entram um a um, cumprimentam, tocam juntos e agradecem antes de a cortina fechar.','A coruja vigia, a vela só gasta quando está acesa e, no auge, os livros voam.','O ouro cresce enquanto o dragão dorme sobre o tesouro.'];
$('cheio').addEventListener('transitionend',()=>{});
$('grande').onload=()=>{const w=$('grande').contentWindow,doc=$('grande').contentDocument;doc.querySelector('.canto').onclick=()=>$('cheio').classList.remove('aberto');doc.getElementById('nome').textContent=MUS[atual][0];doc.getElementById('artista').textContent=MUS[atual][1]};
$('mini').onclick=e=>{if(e.target.closest('.bt'))return;const w=$('grande').contentWindow;if(w.ir){w.ir(p);const doc=$('grande').contentDocument;doc.getElementById('nome').textContent=MUS[atual][0];doc.getElementById('artista').textContent=MUS[atual][1]}$('cheio').classList.add('aberto')};
setInterval(()=>{if($('cheio').classList.contains('aberto')&&tocando){const w=$('grande').contentWindow;if(w.ir)w.ir(p)}},200);
setInterval(()=>{$('nota').textContent=NOTAS[aba];$('fone').classList.toggle('pausado',!tocando)},200);
