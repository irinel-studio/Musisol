/* ================= o mundo vivo: eventos que ligam os cinco cenários ================= */
/* Tudo aqui só desenha por cima dos cenários de hoje, com as mesmas peças. O estado do mundo é uma função do relógio M.T. */
const M={T:0,vel:1,auto:true,ev:null,prox:8,fila:[],rodada:1,feitos:[],gx:64,gdir:1,toques:[],egg:null,fugiu:false};
const NUM=(a,b,k)=>a+(b-a)*clamp(k);
const ate=(x,a,b)=>clamp((x-a)/(b-a));

/* ---- peças novas, no mesmo pixel ---- */
const MAD=[168,92,44],MADE=[96,52,32],OURO2=[244,200,86],PORC=[64,128,140];
/* a coruja em voo: de frente, com as asas batendo em três quadros e um contorno escuro */
function corpoCoruja(x,y,asa,mono){const c=mono||[150,98,64],cl=mono||[238,218,176],es=mono||[84,52,36],olho=mono||[26,16,30],ou=mono||OURO2;
  if(asa>=3){ret(x-8,y-3,3,9,es);ret(x+6,y-3,3,9,es);ret(x-7,y-2,1,6,c);ret(x+6,y-2,1,6,c)}
  else{const sobe=[-9,-1,6][asa%3];
  for(const s of [-1,1]){
    ret(s>0?x+5:x-11,y+sobe-1,7,3,es);ret(s>0?x+4:x-9,y+sobe+Math.sign(sobe+1)*2,5,3,c);ret(s>0?x+8:x-12,y+sobe+(sobe<0?-2:2),4,2,es)}}
  elipse(x,y,6,6,c);elipse(x,y-2,5,4,cl);ret(x-5,y-8,3,3,c);ret(x+3,y-8,3,3,c);
  ret(x-4,y-4,3,3,ou);ret(x+2,y-4,3,3,ou);px(x-3,y-3,olho);px(x+3,y-3,olho);px(x,y-1,ou);px(x,y,ou);ret(x-2,y+3,2,2,es);ret(x+1,y+3,2,2,es)}
function passaro(x,y,asa,dir,carta){x=Math.round(x);y=Math.round(y);
  for(const [a,b] of [[-1,0],[1,0],[0,-1],[0,1]])corpoCoruja(x+a,y+b,asa,[22,12,26]);
  corpoCoruja(x,y,asa);
  if(carta)envelope(x-4,y+6)}
function envelope(x,y){ret(x,y,8,5,[244,236,214]);ret(x,y,8,1,[196,170,120]);px(x+1,y+1,[196,170,120]);px(x+2,y+2,[196,170,120]);px(x+5,y+2,[196,170,120]);px(x+6,y+1,[196,170,120]);ret(x+3,y+2,2,2,[190,48,60])}
function livroAberto(x,y){ret(x,y+2,14,1,[40,20,16]);ret(x,y,7,2,[236,226,196]);ret(x+7,y,7,2,[226,214,180]);ret(x+6,y,2,2,[120,60,40]);ret(x+1,y-1,5,1,[210,198,168]);ret(x+8,y-1,5,1,[200,188,158]);ret(x+2,y,3,1,[120,100,90]);ret(x+9,y,3,1,[120,100,90])}
function livroFechado(x,y,cor,rot){const c=cor||[46,108,80];if(rot%2){ret(x,y,4,9,c);ret(x,y,1,9,tom(c,1.4));ret(x+3,y+1,1,7,[228,214,180])}else{ret(x,y,9,4,c);ret(x,y,9,1,tom(c,1.4));ret(x+1,y+3,7,1,[228,214,180])}}
function vaso(x,y,incl){const o=Math.round(incl);ret(x+1+o,y-12,6,2,tom(PORC,1.2));ret(x+2+o,y-10,4,2,PORC);ret(x+(o>>1),y-8,8,6,PORC);ret(x+(o>>1),y-8,2,6,tom(PORC,1.3));ret(x+(o>>1),y-5,8,1,OURO2);ret(x+1,y-2,6,2,tom(PORC,.7));ret(x+6+(o>>1),y-8,2,6,tom(PORC,.7))}
function cacos(x,y,k){[[0,0,3,2,PORC],[4,1,2,2,tom(PORC,1.3)],[7,0,4,1,PORC],[10,2,2,2,tom(PORC,.7)],[13,0,3,2,OURO2],[2,2,2,1,tom(PORC,.7)],[16,2,2,1,PORC]].forEach(([a,b,w,h,c])=>ret(x+Math.round(a*k),y+b,w,h,c))}
/* o vaso de rosas do pedestal, ponto a ponto, para poder girar */
const VASO_GRADE=(()=>{const g={},S=(u,v,c)=>{g[u+','+v]=c},T=[44,92,108],TC=[108,168,180],OU=[214,166,82],VE=[60,100,60],R=[168,32,48],RC=[232,92,92],RE=[104,16,34];
  for(let v=-10;v<=0;v++)for(let u=-5;u<=5;u++){const a=u/5.2,b=(v+5)/5.2;if(a*a+b*b<=1.05)S(u,v,T)}
  for(let v=-11;v<=-9;v++)for(let u=-2;u<=2;u++)S(u,v,T);
  for(let u=-3;u<=3;u++)S(u,-12,OU);
  for(let v=-8;v<=-5;v++){S(-3,v,TC);S(-2,v,TC)}
  for(let u=-4;u<=4;u++)S(u,-3,OU);
  [[-5,-18],[0,-22],[5,-17],[1,-16]].forEach(([x,y])=>{
    for(let i=0;i<=12;i++){const t=i/12;S(Math.round(t*x),Math.round(-12+t*(y+13)),VE)}
    for(let dy=-2;dy<=2;dy++)for(let dx=-2;dx<=2;dx++)if(dx*dx+dy*dy<=5)S(x+dx,y+dy,R);
    S(x-1,y-1,RC);S(x,y,RE)});
  S(-6,-14,[92,140,76]);S(6,-13,[92,140,76]);return g})();
function vasoGira(cx,cy,ang){const c=Math.cos(ang),s=Math.sin(ang);
  for(let dy=-27;dy<=27;dy++)for(let dx=-27;dx<=27;dx++){
    const u=Math.round(dx*c+dy*s),v=Math.round(-dx*s+dy*c)-8,cor=VASO_GRADE[u+','+v];if(cor)px(cx+dx,cy+dy,cor)}}
/* os cacos: sai tudo do ponto da batida, quica uma vez e para; é função do tempo, não guarda estado */
const CACOS_VASO=[[-34,-30,1],[-18,-44,2],[-6,-38,0],[10,-50,1],[24,-34,2],[40,-42,0],[-26,-22,3],[32,-26,3],[4,-30,4],[-12,-26,4],[18,-20,2]];
const CACOS_COR=[[44,92,108],[108,168,180],[214,166,82],[168,32,48],[60,100,60]];
const CACOS_TAM=[[4,3],[3,2],[4,2],[3,3],[3,2]];
const CACOS_PISO=[126,128,130,127,129,131,126,129,128,130,127];
const IMPACTO=[168,123];
function cacoDe(i,k){const [vx0,vy0,c]=CACOS_VASO[i],t=k-8.3;let x=IMPACTO[0],y=IMPACTO[1],vx=vx0,vy=vy0,pisa=CACOS_PISO[i],dt=1/30;
  for(let q=0;q<Math.min(t,3)*30;q++){vy+=150*dt;x+=vx*dt;y+=vy*dt;if(y>=pisa){y=pisa;vy=-vy*.32;vx*=.55;if(Math.abs(vy)<12){vy=0;vx=0}}}return[x,y,c]}
function cacosDoVaso(k){if(k<8.3)return;
  const varre=ate(k,28.6,32.6);
  for(let i=0;i<CACOS_VASO.length;i++){let [x,y,c]=cacoDe(i,k);
    if(varre>0){const e=clamp((varre*CACOS_VASO.length-i*.8)/2.2);x=x+(163+(i%4)*2-x)*e;y=y+(130+(i%2)-y)*e;if(k>=32.6&&k>32.6+(i%3)*.15)continue}
    const [w,h]=CACOS_TAM[c];ret(Math.round(x),Math.round(y),w,h,CACOS_COR[c])}}
function poca(k){if(k<8.3)return;const f=ate(k,8.3,9.8)*(1-ate(k,28.6,32.4));if(f<=0)return;
  elipse(IMPACTO[0]+2,129,Math.round(11*f),Math.round(2.4*f),[70,122,150],.6);elipse(IMPACTO[0]-1,129,Math.round(5*f),Math.round(1*f),[150,200,220],.45)}
function poeira(k,x,y){const u=ate(k,0,.9);if(u<=0||u>=1)return;
  [[-6,0,5],[0,-3,6],[6,0,5]].forEach(([dx,dy,r])=>elipse(x+dx*(1+u),y+dy-u*7,Math.round(r*(.5+u*.7)),Math.round(r*.4*(.5+u*.7)),[216,206,226],.55*(1-u)))}
function exclama(x,y){ret(x-1,y-1,4,8,[20,10,24]);ret(x,y,2,5,[252,226,110]);ret(x,y+6,2,2,[252,226,110]);ret(x-1,y+5,4,4,[20,10,24],0);}
function vassoura(hx,hy,bx,by){linha(hx,hy,bx,by-8,[132,88,50]);linha(hx+1,hy,bx+1,by-8,[96,60,34]);
  ret(bx-5,by-8,11,7,[214,176,96]);ret(bx-5,by-8,11,1,[132,88,50]);ret(bx-4,by-4,1,4,[168,128,64]);ret(bx-1,by-4,1,4,[168,128,64]);ret(bx+2,by-4,1,4,[168,128,64]);ret(bx+5,by-4,1,4,[168,128,64])}
function pedestal(x,y){ret(x,y-20,15,3,[132,116,150]);ret(x,y-20,15,1,[176,160,194]);ret(x+2,y-17,11,17,[96,82,112]);ret(x+2,y-17,2,17,[134,118,152]);ret(x+11,y-17,2,17,[66,56,82]);ret(x,y-2,15,2,[132,116,150])}
function moedaAo(x,y,giro){const w=[5,4,2,4][giro%4];ret(x-(w>>1),y-5,w,5,[246,196,80]);ret(x-(w>>1),y-5,1,5,[255,232,150]);ret(x+(w>>1),y-4,1,4,[150,96,34])}
function banquinho(x,y){ret(x-9,y-12,19,3,MAD);ret(x-9,y-12,19,1,[216,138,70]);ret(x-7,y-9,3,9,MADE);ret(x+5,y-9,3,9,MADE);ret(x-7,y-4,15,1,MADE);
  /* o tambor do sapo, encostado */ ret(x+13,y-10,13,10,[150,74,40]);ret(x+13,y-10,13,2,[236,214,160]);ret(x+13,y-4,13,1,[232,190,96]);ret(x+13,y-10,2,10,[196,110,60])}
function zzz(x,y,tt){for(let i=0;i<3;i++){const v=(tt*.4+i/3)%1,n=v<.35?3:v<.7?4:5,a=Math.round(x+v*10),b=Math.round(y-v*24),c=[232,228,255],al=1-v*.6;
  ret(a+1,b+1,n,1,[20,10,30],al*.6);ret(a,b,n,1,c,al);for(let j=1;j<n-1;j++)px(a+n-1-j,b+j,c,al);ret(a,b+n-1,n,1,c,al)}}
function nota(x,y,c,a=1){ret(x,y+5,3,2,c,a);ret(x+2,y,1,6,c,a);ret(x+3,y,2,1,c,a);px(x+4,y+1,c,a)}
function escurece(f){for(let i=0;i<d.length;i+=4){d[i]=d[i]*f;d[i+1]=d[i+1]*f;d[i+2]=d[i+2]*(f*.5+.5)}}
function nuvemRaiva(x,y,tt){const c=[236,60,60],n=(tt*6|0)%2,k=[18,10,24],f=[118,104,138];
  ret(x-1,y-3,13,7,k);ret(x+1,y-5,9,2,k);ret(x+1,y+4,9,1,k);ret(x,y-2,11,5,f);ret(x+2,y-4,7,2,f);ret(x+2,y+3,7,1,f);
  ret(x+2,y-1+n,2,1,c);px(x+3,y+n,c);ret(x+7,y-1+n,2,1,c);px(x+7,y+n,c);ret(x+4,y+1,3,1,k);
  ret(x+11+n,y-9,1,4,c);ret(x+9+n,y-8,5,1,c)}

/* o gato em pé nas patas de trás, com o braço do tamanho de uma pata de verdade (cerca de 13 pontos, do ombro à ponta) */
POSES.empina=(T,pata)=>{const a=abana(T);
  const REPOUSO=[29,8,33,3],ARMADA=[29,6,31,-1],BATIDA=[31,8,36,3];
  const L3=pata<0?REPOUSO.map((v,n)=>v+(ARMADA[n]-v)*-pata):REPOUSO.map((v,n)=>v+(BATIDA[n]-v)*pata);
  return {h:[17,26,6.4,6],c:[24,11,6,7.5],H:[27,1],L:[[20,30,18,33],[29,9,32,4],[15,30,13,33],L3],
    T:[[11,28],[2,31],[3+Math.min(0,a),22]],o:1,boca:0,lingua:0,rf:0,pf:0,esc:0}};

/* ---- o diretor: ordem embaralhada, como uma lista de músicas ---- */
const EVENTOS={
 vaso:{nome:'Vaso caído',dur:58,onde:k=>[k<14?1:k<18?1:k<44?1:1].concat(k>=12&&k<50?[2]:[]),
  fases:[[0,'Álbuns: o gato anda até o vaso'],[5.3,'Álbuns: ele se agacha e mexe o rabo'],[5.8,'Álbuns: levanta nas patas de trás e bate no vaso, duas vezes'],[7.6,'Álbuns: o vaso gira e cai'],[8.3,'Álbuns: quebra, espirra água, e o gato leva um susto'],[9.8,'Álbuns: o gato se vira e foge para fora da tela'],[12,'Artistas: o sapo se levanta e sai do salão'],[18,'Álbuns: o sapo chega com um vaso novo equilibrado na cabeça'],[28.5,'Álbuns: ele varre os cacos e a água'],[33,'Álbuns: ele se curva e põe o vaso novo no pedestal'],[44,'Artistas: o sapo volta ao lugar dele; o gato volta para o roteiro'],[58,'Tudo no lugar']]},
 carta:{nome:'Coruja mensageira',dur:40,onde:k=>k<5?[3]:k<11?[0]:k<31?[2]:k<36?[0]:[3],
  fases:[[0,'Listas: a coruja pega a carta e sai pela janela'],[5,'Canções: ela cruza o céu do castelo'],[11,'Artistas: pousa no salão e entrega ao sapo'],[18,'Artistas: o sapo lê, contente'],[28,'Artistas: ela se despede'],[31,'Canções: volta pelo céu'],[36,'Listas: pousa de novo no poleiro']]},
 dragao:{nome:'Ronco do dragão',dur:34,onde:k=>k<15?[4]:k<34?[1]:[],
  fases:[[0,'Pastas: o dragão ronca, o monte de moedas treme'],[7,'Pastas: uma moeda rola para fora'],[15,'Álbuns: a moeda chega rolando à galeria'],[19,'Álbuns: o gato vai espiar'],[24,'Álbuns: dá um tapinha na moeda e se senta ao lado']]},
 ensaio:{nome:'Ensaio improvisado',dur:22,onde:k=>[2],
  fases:[[0,'Artistas: o sapo bate o pé fora do tempo'],[3,'Artistas: os outros entram no ritmo'],[9,'Artistas: errou a nota! todos se encolhem'],[14,'Artistas: riem e voltam ao compasso']]},
 livro:{nome:'Livro fugitivo',dur:30,onde:k=>[3],
  fases:[[0,'Listas: um livro escorrega da estante'],[2.6,'Listas: cai e fica aberto no chão'],[4,'Listas: a coruja desce para olhar'],[12,'Listas: ela pega o livro com o bico'],[17,'Listas: devolve à estante'],[22,'Listas: tudo no lugar']]},
 vela:{nome:'Vento apaga as velas',dur:20,onde:k=>[0],
  fases:[[0,'Canções: o vento passa pelo castelo'],[2,'Canções: as luzes se apagam'],[10,'Canções: uma centelha, e a luz volta aos poucos'],[15,'Canções: tudo aceso']]},
 estrela:{nome:'Estrela cadente',dur:14,onde:k=>[0],
  fases:[[0,'Canções: uma estrela cruza o céu (só à noite)'],[3,'Canções: some deixando brilho']]},
 bravo:{nome:'Gato bravo (toque)',dur:26,toque:true,onde:k=>[1],
  fases:[[0,'Álbuns: você tocou. O gato arrepia o pelo e mia'],[2.4,'Álbuns: fica emburrado, virado para a parede'],[20,'Álbuns: aos poucos volta ao roteiro dele']]}
};
const SORTEAVEIS=['vaso','carta','dragao','ensaio','livro','vela','estrela'];
const embaralha=a=>{const l=a.slice();for(let i=l.length-1;i>0;i--){const j=Math.random()*(i+1)|0;[l[i],l[j]]=[l[j],l[i]]}return l};
function comeca(id){M.ev={id,t0:M.T};M.fugiu=false;if(!M.fila.length&&!EVENTOS[id].toque){}}
function proximo(){if(!M.fila.length){M.fila=embaralha(SORTEAVEIS);M.feitos=[];M.rodada++}const id=M.fila.shift();M.feitos.push(id);comeca(id)}
const kk=()=>M.ev?M.T-M.ev.t0:-1;
const eh=id=>M.ev&&M.ev.id===id;
function avanca(dt){M.T+=dt;
  if(M.egg&&M.T-M.egg.t0>M.egg.dur)M.egg=null;
  if(M.ev){if(kk()>EVENTOS[M.ev.id].dur){M.ev=null;M.prox=(30+Math.random()*30)/Math.max(1,M.vel)*(M.vel>1?1:1)}}
  else if(M.auto){M.prox-=dt;if(M.prox<=0)proximo()}}

/* ---- o gato: o roteiro de hoje, e o que o evento manda ---- */
const carimbaGatoDe=(g,X,dir)=>{const dy=Math.round(M.dy||0);for(let j=0;j<GA;j++)for(let i=0;i<GL;i++){const c=g[j*GL+i];if(c){const x=i-6;px(X-26+(dir>0?x:51-x),CHAO_GATO-33+j-8+dy,c)}}};
carimbaGato=(g,X,dir)=>{M.gx=X;M.gdir=dir;carimbaGatoDe(g,X,dir)};
const gatoDoRoteiro=gato;
function poeGato(X,dir,P,dorme){const al=Math.abs(M.dy||0),r=Math.max(9,(dorme?18:17)-al*.3);elipse(X,CHAO_GATO,r,2,[6,3,10],Math.max(.25,.62-al*.01));carimbaGatoDe(gatoDeLado(P),X,dir);M.gx=X;M.gdir=dir}
function gatoDoEvento(){const k=kk(),T=M.T;if(k<0)return false;
  if(eh('vaso')){M.dy=0;
    const X0=143,A1=6.25,A2=7.15,pulo=(c)=>Math.abs(Math.sin(Math.PI*clamp((k-(c-.45))/.9)));
    /* a pata: levanta antes do apex, bate no apex, volta depois */
    const pataEm=c=>{const u=k-c;return u<-.45?-.2:u<-.12?-ate(u,-.45,-.12)*.8-.2:u<0.0?ate(u,-.12,0)*1.0:u<.15?1:u<.45?1-ate(u,.15,.45):0};
    if(k<3.9){const dd=Math.min(55,Math.floor(k*VELOCIDADE));poeGato(88+dd,1,andando(dd%16));return true}
    if(k<5.3){const P=POSES.senta(T);if(k>4.4){P.H=[34,7]}poeGato(X0,1,P);return true}
    if(k<5.8){/* agacha e mexe o rabo */const w=ate(k,5.3,5.8),P=POSES.senta(T);P.H=[34,7+Math.round(w*3)];P.c[1]+=Math.round(w*2);P.T=[[13,29],[1,36],[11+Math.round(Math.sin(k*30)*5),32]];poeGato(X0+Math.round(Math.sin(k*50)*w),1,P);return true}
    if(k<7.6){/* dois pulos em pé: o primeiro balança o vaso, o segundo derruba */
      const c=k<6.7?A1:A2;M.dy=-Math.round(14*pulo(c));const P=POSES.empina(T,pataEm(c));poeGato(X0,1,P);return true}
    if(k<8.3){const w=ate(k,7.6,8.0),P=POSES.senta(T);poeGato(X0,1,P);return true}
    if(k<9.8){const u=ate(k,8.3,8.8),P=POSES.pe(T);P.boca=1;P.o=1;P.T=[[11,20],[8,10],[9,0]];M.dy=-Math.round(6*Math.sin(Math.PI*u));poeGato(X0-Math.round(6*u)+Math.round(Math.sin(k*40)),1,P);return true}
    if(k<10.4){const g=gatoVirando(Math.min(2,Math.floor(ate(k,9.8,10.4)*3)));elipse(X0-6,CHAO_GATO,17,2,[6,3,10],.62);carimbaGatoDe(g,X0-6,1);M.gx=X0-6;M.gdir=1;return true}
    if(k<17.6){const dd=Math.floor((k-10.4)*VELOCIDADE*1.6);poeGato(X0-6-dd,-1,andando(dd%16));return true}
    if(k<44)return true;
    if(k<51.4){const dd=Math.floor((k-44)*VELOCIDADE);poeGato(-40+dd,1,andando(dd%16));return true}
    if(k<54){poeGato(64,1,POSES.senta(T));return true}
    {poeGato(64,1,POSES.lambe(T));return true}
  }
  if(eh('dragao')&&k>=15){
    const X0=52;
    if(k<19){poeGato(X0,1,POSES.senta(T));return true}
    if(k<22.2){const dd=Math.min(44,Math.floor((k-19)*VELOCIDADE));poeGato(X0+dd,1,andando(dd%16));return true}
    if(k<24.4){const P=POSES.senta(T),v=Math.sin(Math.PI*ate(k,22.4,24.4));P.L[3]=[41,27,NUM(42,52,v),NUM(24,27,v)];poeGato(X0+44,1,P);return true}
    poeGato(X0+44,1,POSES.senta(T));return true}
  if(eh('bravo')){const X=M.fugiu?-70:M.gx0||M.gx,dir=M.gdir0||1;
    if(k<2.4){const P=POSES.pe(T);P.boca=1;P.o=1;P.T=[[11,20],[8,10],[9,0]];poeGato(X+Math.round(Math.sin(k*45)*1.2),dir,P);return true}
    if(k<20){const P=POSES.senta(T);P.o=0;poeGato(X,-dir,P);return true}
    {const P=POSES.senta(T);poeGato(X,dir,P);return true}}
  return false}
gato=function(){if(!gatoDoEvento())gatoDoRoteiro()};

/* ---- o salão: quem está fora do lugar ---- */
const cenaDe=cena;
const sapoFora=()=>eh('vaso')&&kk()>=12&&kk()<50;
cena=function(i,T){
  if(i===2&&sapoFora())return null;
  const S=cenaDe(i,T);if(!S)return S;const k=kk();
  if(eh('ensaio')&&k>=0&&k<22){const P=S.P;
    if(i===2&&k<9){S.sobe=(k*2%1)<.35?[0,2,3][(k*6|0)%3]:0}
    if(i!==2&&k>=3&&k<9&&P.toca){P.bob=(k*4%1)<.5?1:0;P.cauda=(k*4|0)%2?2:-2}
    if(k>=9&&k<14){P.curva=Math.round(8*Math.min(1,(k-9)/.6,(14-k)/.6));P.olhos='f';P.toca=false;P.prep=1;S.sobe=0}
    if(k>=14&&k<17){P.boca='s';P.olhos='h'}}
  if(eh('carta')&&i===2&&k>=14.5&&k<28){S.P.olhos='h';S.P.boca=k>=18?'o':'n';S.P.bob=k>=18?(k*3|0)%2:0}
  return S};

/* ---- a coruja do estudo ---- */
const corujaDe=coruja;
const corujaFora=()=>(eh('carta')&&kk()>=0.8&&kk()<36)||(eh('livro')&&kk()>=4&&kk()<21.5);
coruja=function(x,y){if(!corujaFora())corujaDe(x,y)};

/* ---- por cima de cada cenário ---- */
function sobre(a){
  const k=kk(),T=M.T;
  if(M.egg)ovo(a);
  if(!M.ev)return;
  const id=M.ev.id;
  if(id==='vaso'){
    if(a===1){
      /* o vaso: balança, gira e cai para a frente */
      if(k>=6.2&&k<8.3){let cx=153,cy=81,ang=0;
        if(k<7.15){const u=Math.max(0,k-6.25);ang=.17*Math.sin(u*16)*Math.exp(-u*2.2)}
        else if(k<7.6){const u=ate(k,7.15,7.6);ang=.45*u+Math.sin(u*14)*.06;cx=153+Math.round(2*u)}
        else{const u=ate(k,7.6,8.3);ang=.45+u*u*3.1;cx=Math.round(NUM(155,IMPACTO[0],u));cy=Math.round(NUM(81,IMPACTO[1]-2,u*u))}
        vasoGira(cx,cy,ang)}
      for(const c of [6.25,7.15])if(k>=c&&k<c+.2){px(146,84,[255,255,255]);px(144,86,[255,255,255]);px(146,89,[255,255,255]);px(144,82,[255,255,255])}
      if(k>=8.3&&k<8.5){const r=ate(k,8.3,8.5)*12;for(let i=0;i<8;i++){const a=i*Math.PI/4;ret(Math.round(IMPACTO[0]+Math.cos(a)*(4+r)),Math.round(IMPACTO[1]+Math.sin(a)*(3+r*.7)),2,2,[255,255,255],.8*(1-ate(k,8.3,8.5)))}}
      poca(k);cacosDoVaso(k);
      if(k>=8.3&&k<9.4)poeira(k-8.3,IMPACTO[0],IMPACTO[1]+2);
      if(k>=8.35&&k<9.9)exclama(Math.round(M.gx)+14,Math.round(92-Math.abs(Math.sin((k-8.35)*9))*3+M.dy));
      if(k>=10.4&&k<13){for(let i=0;i<4;i++){const gx=137-i*10;const dd=(k-10.4)*VELOCIDADE*1.6;if(137-dd<gx)poeira(k-10.4-i*.45,gx+6,CHAO_GATO+1)}}
      if(k>=34.2&&k<35.4){const u=(k-34.2)/1.2;[[148,76],[160,70],[154,64]].forEach(([x,y],n)=>{const f=(u*3+n*.5)%1;if(f<.5){px(x,y-1,[255,240,170]);px(x,y+1,[255,240,170]);px(x-1,y,[255,240,170]);px(x+1,y,[255,240,170]);px(x,y,[255,255,255])}})}
      /* o sapo vem pela esquerda com a vassoura e um vaso novo equilibrado na cabeça; varre e põe o vaso no pedestal */
      if(k>=18&&k<44.5){const v=18;let X,dir=1,P,vara=false,curva=0;
        const chega=18+176/v;
        if(k<chega){const px_=Math.floor((k-18)*v);X=-40+px_;P=andaP(2,1,px_)}
        else if(k<chega+.7){X=136;P=musicoP(2,1,{face:0});vara=true}
        else if(k<34.2){X=136;curva=Math.round(10*Math.min(1,ate(k,32.8,33.5),(34.2-k)/.5));P=musicoP(2,1,{olhos:'h',boca:'s',curva:curva});vara=k<32.7}
        else{const px_=Math.floor((k-34.2)*v);X=136-px_;dir=-1;P=andaP(2,-1,px_)}
        elipse(X,CHAO_GATO+2,14,2,[16,6,16],.6);artista(2,P).poe(X-36,CHAO_GATO+2-63);
        if(vara){const v2=(k-28.5);const bx=k<28.5?186:Math.round(184-8*Math.sin(v2*3.4)-ate(k,28.6,32.6)*16);vassoura(X+17,CHAO_GATO-8,bx,CHAO_GATO+3)}
        /* o vaso novo, na cabeça dele até o pedestal */
        if(k<34.2){const ate_=ate(k,33.2,34.2);const vx=Math.round(NUM(X+2,153,ate_)),vy=Math.round(NUM(93+curva*1.2,89,ate_));vasoGira(vx,vy-8,0)}}
    }
    if(a===2){
      /* a cadeira vazia: o banquinho e o tambor do sapo */
      if(k>=17&&k<46){const sombra=1;banquinho(130,113+0);ret(121,101,6,2,[0,0,0],0)}
      /* o sapo sai andando para a direita; depois volta pela direita */
      if(k>=12&&k<17){const px_=Math.floor((k-12)*18),X=130+px_;if(X<230){elipse(X,113,14,2,[16,6,16],.6);artista(2,andaP(2,1,px_)).poe(X-36,113-63)}}
      if(k>=44&&k<50){const px_=Math.floor((k-44)*18),X=Math.max(130,230-px_);if(X>130||k<49){elipse(X,113,14,2,[16,6,16],.6);artista(2,andaP(2,-1,px_)).poe(X-36,113-63)}}
      if(k>=17&&k<44)ret(0,0,0,0,[0,0,0])}
  }
  if(id==='carta'){
    const asa=Math.floor(T*10)%3;
    if(a===3){
      if(k<0.8){}
      else if(k<5){const u=ate(k,.8,5),x=NUM(53,205,u*u),y=NUM(100,70,u)-Math.sin(u*Math.PI)*14;passaro(x,y,asa,1,true)}
      else if(k>=36&&k<40){const u=ate(k,36,39.4),x=NUM(205,53,u),y=NUM(70,100,u)-Math.sin(u*Math.PI)*10;passaro(x,y,asa,-1,false);if(u>=1)corujaDe(36,84)}
    }
    if(a===0){
      if(k>=5&&k<11){const u=ate(k,5,11),x=NUM(-12,205,u),y=40-Math.sin(u*Math.PI)*16;passaro(x,y,asa,1,true)}
      if(k>=31&&k<36){const u=ate(k,31,36),x=NUM(205,-12,u),y=36+Math.sin(u*Math.PI)*10;passaro(x,y,asa,-1,false)}
    }
    if(a===2){
      if(k>=11&&k<14.5){const u=ate(k,11,14.5),x=NUM(-12,162,u),y=NUM(40,92,u*u);passaro(x,y,asa,1,true)}
      if(k>=14.5&&k<18){passaro(162,92,Math.floor(T*4)%3,1,true)}
      if(k>=18&&k<28){passaro(162,92,3,1,false);const e=Math.round(Math.sin(k*3)*1);envelope(125,50+e);ret(128,41+e,3,5,[255,226,140]);px(129,47+e,[255,226,140])}
      if(k>=28&&k<31){const u=ate(k,28,31),x=NUM(162,-12,u),y=92-Math.sin(u*Math.PI)*30;passaro(x,y,asa,-1,false)}
    }
  }
  if(id==='dragao'){
    if(a===4){
      if(k<15){zzz(84,104,T);
        /* o monte treme: faíscas de ouro */
        if(k<7)for(let i=0;i<6;i++){const f=(T*2+i*.37)%1;if(f<.5)ret(Math.round(100+acaso(i*5+(T*2|0))*60),Math.round(108-f*8),1,1,[255,232,150],1-f*2)}
        if(k>=7){const u=ate(k,7,15),x=NUM(150,205,u),y=134-Math.abs(Math.sin(u*Math.PI*3))*4*(1-u*.3);moedaAo(Math.round(x),Math.round(y),Math.floor(T*10))}
      }
    }
    if(a===1&&k>=15&&k<34){const x=Math.round(NUM(205,132,ate(k,15,18)));const parada=k>=18;
      if(k<24.4)moedaAo(x,CHAO_GATO+3,parada?0:Math.floor(T*12));else moedaAo(x+Math.round(NUM(0,8,ate(k,24.4,25.2))),CHAO_GATO+3,0)}
  }
  if(id==='livro'){
    const asa=Math.floor(T*10)%3;
    if(a===3){
      if(k<2.6){const sai=Math.round(ate(k,0,2.2)*5);livroFechado(150+Math.round(Math.sin(k*30)*(k<1.2?1:0)),56+sai,[46,108,80],0)}
      else if(k<3.4){const u=ate(k,2.6,3.4);livroFechado(150-Math.round(u*4),Math.round(NUM(60,140,u*u)),[46,108,80],Math.floor(u*6))}
      if(k>=3.4&&k<12){livroAberto(150,139);if(k>=3.4&&k<4.2){ret(148,138,18,1,[255,255,255],.6)}}
      if(k>=4&&k<8){const u=ate(k,4,8),x=NUM(53,142,u),y=NUM(100,124,u)-Math.sin(u*Math.PI)*16;passaro(x,y,asa,1,false)}
      if(k>=8&&k<12){passaro(142,126,3,1,false);if(k>=9&&k<11)nota(138,104,[255,226,140],.9)}
      if(k>=12&&k<17){const u=ate(k,12,17),x=NUM(142,150,u),y=NUM(126,62,u);passaro(x,y,asa,1,false);livroFechado(Math.round(x-4),Math.round(y+9),[46,108,80],0)}
      if(k>=17&&k<19){passaro(150,62,3,1,false);livroFechado(146,71,[46,108,80],0)}
      if(k>=19&&k<22){const u=ate(k,19,22);passaro(NUM(150,60,u),NUM(62,96,u),asa,-1,false)}
      if(k>=22){livroFechado(146,61,[46,108,80],0);}
    }
  }
  if(id==='vela'&&a===0){
    const vento=ate(k,0,2)*(1-ate(k,2,3));
    if(k<4)for(let i=0;i<5;i++){const x=Math.round(NUM(-20,215,(k*.5+i*.13)%1)),y=20+i*18;ret(x,y,14,1,[220,232,255],.5*vento);ret(x+4,y+1,9,1,[220,232,255],.35*vento)}
    let f=1;
    if(k>=2&&k<2.8)f=NUM(1,.2,(k-2)/.8);else if(k>=2.8&&k<10)f=.2;else if(k>=10&&k<15)f=NUM(.2,1,ate(k,10,15))*(0.8+.2*(Math.sin(k*40)>0?1:.5));
    if(f<1)escurece(f);
    if(k>=10&&k<12.5){const o=Math.round(Math.sin(k*30)*1);ret(96+o,92,3,3,[255,226,140]);px(97+o,91,[255,255,255]);lume(97,93,10,OURO,.5,true)}
  }
  if(id==='estrela'&&a===0){
    const u=ate(k,0,2.6);if(k<3.4){const x=NUM(20,150,u),y=NUM(6,60,u);for(let i=0;i<26;i++){const f=i/26;ret(Math.round(x-f*44),Math.round(y-f*20),3-(i>12?1:0),2,[255,244,200],(1-f)*(1-ate(k,2.2,3.4)))}ret(Math.round(x)-1,Math.round(y)-1,4,4,[255,255,255])}
    if(k>=2.6&&k<5){const f=1-ate(k,2.6,5);const X=170,Y=44;ret(X-3,Y,7,1,[255,244,200],f);ret(X,Y-3,1,7,[255,244,200],f);px(X,Y,[255,255,255],f)}
  }
  if(id==='bravo'&&a===1){if(k<2.4){for(let i=0;i<3;i++)ret(M.gx+22+i*4,95-i*3,2,1,[255,255,255],.9);nuvemRaiva(M.gx-2,CHAO_GATO-47,T)}else if(k<20)nuvemRaiva(M.gx-2,CHAO_GATO-47,T)}
}

/* ---- easter eggs: ficam escondidos no app de verdade ---- */
function ovo(a){const e=M.egg,k=M.T-e.t0;
  if(e.id==='lua'&&a===0){const x=150,y=26,c=[240,232,200];disco2(x,y,8,[40,30,60]);disco2(x,y,7,c);disco2(x+3,y-2,2,[200,190,160]);
    /* a lua faz careta: um olho fechado, língua de fora */
    ret(x-4,y-2,3,1,[40,30,60]);ret(x+1,y-3,3,3,[40,30,60]);ret(x-3,y+2,7,1,[40,30,60]);ret(x,y+3,3,3,[236,110,130]);if((k*3|0)%2)ret(x-2,y+5,1,1,[255,255,255])}
  if(e.id==='sonho'&&a===4){const bx=92,by=70;disco2(bx+3,by+22,1,[236,232,255]);disco2(bx+1,by+17,2,[236,232,255]);
    disco2(bx,by,12,[236,232,255]);disco2(bx,by,11,[40,34,80]);const f=Math.sin(k*5);nota(bx-2,by-6+Math.round(f*1),OURO2);nota(bx+3,by-2-Math.round(f*1),[255,150,170],.9)}
  if(e.id==='teclado'&&a===2){}
}
function ligaOvo(id,dur){M.egg={id,t0:M.T,dur}}

/* ---- toque no cenário ---- */
const cv=$('cena');
cv.addEventListener('click',e=>{const r=cv.getBoundingClientRect(),x=(e.clientX-r.left)/r.width*195,y=(e.clientY-r.top)/r.height*150;
  if(aba===1&&Math.abs(x-M.gx)<30&&y>CHAO_GATO-52&&y<CHAO_GATO+6){
    const agora=M.T;M.toques=M.toques.filter(v=>agora-v<4);M.toques.push(agora);
    if(!eh('bravo')){M.gx0=M.gx;M.gdir0=M.gdir;M.ev={id:'bravo',t0:M.T};M.fugiu=false}
    if(M.toques.length>=3){M.fugiu=true;M.ev={id:'bravo',t0:M.T-.01};M.toques=[];M.gx0=M.gx}}
});

/* ---- painel ---- */
function painel(){
  const p=document.createElement('aside');p.id='mundo';
  p.innerHTML=`<h2>Mundo vivo</h2>
  <p class="sub">Eventos sorteados que passam de um cenário para outro. Mude de aba durante um evento: o resto da história continua.</p>
  <div class="linhaMundo"><label><input type="checkbox" id="mAuto" checked> Sorteio automático</label><span id="mProx"></span></div>
  <div class="linhaMundo">Velocidade <span class="grupo" id="mVel"><button data-v="1" aria-pressed="true">1×</button><button data-v="3" aria-pressed="false">3×</button><button data-v="6" aria-pressed="false">6×</button></span></div>
  <h3>Agora</h3><div id="mAgora" class="agora">Nada acontecendo. O próximo sorteio vem logo.</div>
  <div id="mBarra"><u></u></div>
  <h3>Ver um evento agora</h3><div id="mBotoes"></div>
  <h3>Segredos (easter eggs)</h3><div id="mOvos"></div>
  <p class="sub">Toque no gato, na aba Álbuns, para ele ficar bravo. Três toques seguidos: ele vai embora um tempo.</p>
  <h3>Lista desta rodada</h3><ol id="mFila"></ol>
  <p class="sub">No app, o gato e os músicos já estão onde o roteiro de hoje os deixou; aqui, o evento os coloca em cena de repente.</p>`;
  document.body.appendChild(p);
  const bt=$('mBotoes');
  Object.entries(EVENTOS).forEach(([id,e])=>{const b=document.createElement('button');b.textContent=e.nome;b.onclick=()=>{M.fila=M.fila.filter(x=>x!==id);if(!M.feitos.includes(id)&&!e.toque)M.feitos.push(id);M.fugiu=false;if(id==='bravo'){M.gx0=M.gx;M.gdir0=M.gdir}comeca(id);if(id==='vaso'||id==='dragao')ir(1);if(id==='carta')ir(3);if(id==='ensaio')ir(2);if(id==='livro')ir(3);if(id==='vela'||id==='estrela')ir(0);if(id==='bravo')ir(1)};bt.appendChild(b)});
  const ov=$('mOvos');[['lua','A lua faz careta (5 toques na lua)',8,0],['sonho','O dragão sonha com uma nota',9,4]].forEach(([id,t,du,ab])=>{const b=document.createElement('button');b.textContent=t;b.onclick=()=>{ligaOvo(id,du);ir(ab)};ov.appendChild(b)});
  $('mAuto').onchange=e=>{M.auto=e.target.checked};
  [...$('mVel').children].forEach(b=>b.onclick=()=>{M.vel=+b.dataset.v;[...$('mVel').children].forEach(x=>x.setAttribute('aria-pressed',x===b))});
}
const NOMEABA=['Canções','Álbuns','Artistas','Listas','Pastas'];
function ir(n){const bs=[...$('abas').querySelectorAll('button')];if(bs[n])bs[n].click()}
function atualizaPainel(){const e=M.ev?EVENTOS[M.ev.id]:null,k=kk();
  $('mProx').textContent=e?'':(M.auto?`próximo em ${Math.max(0,Math.ceil(M.prox))} s`:'parado');
  if(e){const f=e.fases.filter(f=>k>=f[0]).pop();$('mAgora').innerHTML=`<b>${e.nome}</b><br>${f?f[1]:''}`;$('mBarra').firstChild.style.width=Math.min(100,k/e.dur*100)+'%'}
  else{$('mAgora').textContent='Nada acontecendo. Cada cenário segue o roteiro de hoje.';$('mBarra').firstChild.style.width='0'}
  const onde=e?e.onde(k):[];[...$('abas').querySelectorAll('button')].forEach((b,i)=>b.classList.toggle('acontece',onde.includes(i)));
  $('mFila').innerHTML=SORTEAVEIS.map(id=>`<li class="${M.feitos.includes(id)?'feito':''}${eh(id)?' agora':''}">${EVENTOS[id].nome}</li>`).join('');
}
painel();
/* os cenários passam a desenhar o que o mundo manda */
const CENAS_DE_HOJE=CENAS.slice();
for(let i=0;i<5;i++)CENAS[i]=()=>{window.SEM_VASO=(i===1&&eh('vaso')&&kk()>=6.2&&kk()<34.2);CENAS_DE_HOJE[i]();sobre(i);ctx.putImageData(img,0,0)};
let ultimo=performance.now();
setInterval(()=>{const agora=performance.now(),dt=Math.min(.2,(agora-ultimo)/1000);ultimo=agora;if(tocando&&!parado)avanca(dt*M.vel);atualizaPainel()},100);
/* ajudantes dos músicos de fora do palco */
function musicoP(i,dir,o={}){return Object.assign({d:dir,face:0,pes:[[-5,0],[5,0]],bob:0,curva:0,prep:0,inc:0,olhos:'a',boca:'n',orelha:0,cauda:0,toca:false,palheta:0,casa:.62,dedos:[0,0,0,0],baqueta:[0,0],papo:0,sino:[0,0],badalo:0,arco:0,corda:0},o)}
function andaP(i,dir,px_){const k=px_%16,P=musicoP(i,dir,{face:3});P.bob=k%8>=2&&k%8<=5?-1:0;P.cauda=Math.round(Math.sin(px_*Math.PI/8)*3);
  P.pes=[0,1].map(n=>{const f=(k+n*8)%16,[off,l]=f<=8?[4-f,0]:PASSO[f-9];return[(n?3:-3)+dir*off,l]});return P}
