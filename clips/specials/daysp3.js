const SUBS=[
 [0.2,1.5,'คริสต์มาสปีนี้...'],[1.5,3.9,'ฉันโสด และฉันโอเคมาก! 🎄'],
 [3.9,5.4,'ตั้งต้นคริสต์มาสเอง...'],[5.4,7.6,'ไฟพันกันจนฉัน\nพันไปกับต้นไม้ด้วย 😵'],
 [7.6,8.8,'ห่อของขวัญให้ตัวเอง...'],[8.8,10.3,'แกะเองก็ยังตื่นเต้น 🎁'],
 [10.35,11.7,'แล้วแจ้งเตือนก็เด้ง...'],[11.7,14.3,'"เมอร์รี่คริสต์มาสนะ"\nจากภูมิ 💓'],
 [14.4,15.4,'ปีใหม่นี้...'],[15.4,17.4,'ภารกิจใหม่กำลังจะเริ่ม 💘'],
];
const END=19.5;
function xroom(t){const snow=Array.from({length:18}).map((_,i)=>{const y=((t*80+i*61)%330)+230;return `<circle cx="${680+(i*37)%340}" cy="${y}" r="${5+(i%3)*2}" fill="#fff"/>`}).join('');
  return `<rect width="1080" height="1920" fill="#2a3d5c"/><rect x="660" y="230" width="380" height="330" rx="18" fill="#1b2a44" stroke="#c9a46b" stroke-width="16"/>${snow}
  <rect y="1480" width="1080" height="440" fill="#7a4a2a"/>`;}
function tree(t,x,y,s,lights=true){return `<g transform="translate(${x},${y}) scale(${s})"><path d="M0,-520 L220,-160 L120,-160 L280,120 L-280,120 L-120,-160 L-220,-160Z" fill="#2e7d5b" stroke="${OL}" stroke-width="10" stroke-linejoin="round"/><rect x="-40" y="120" width="80" height="90" fill="#8b5e34"/><path d="M0,-600 l22,50 l54,4 l-42,34 l14,52 l-48,-28 l-48,28 l14,-52 l-42,-34 l54,-4Z" fill="#ffd166"/>${lights?[[-60,-300],[80,-250],[-140,-40],[150,0],[0,-120],[-200,80],[200,80]].map(([a,b],i)=>`<circle cx="${a}" cy="${b}" r="20" fill="${['#ff3b5c','#ffd166','#9fd8ff'][i%3]}" opacity="${.6+.4*Math.sin(t*6+i)}"/>`).join(''):''}</g>`;}
function tangle(t){return `<path d="M${-230},${-200} Q0,-120 230,-220 M-240,-60 Q0,40 240,-80 M-230,100 Q0,190 230,60" stroke="#2e2e2e" stroke-width="10" fill="none"/>`+[[-150,-170],[60,-150],[180,-200],[-120,-20],[90,-30],[-60,140],[150,110]].map(([a,b],i)=>`<circle cx="${a}" cy="${b}" r="22" fill="${['#ff3b5c','#ffd166','#9fd8ff'][i%3]}" opacity="${.6+.4*Math.sin(t*8+i)}"/>`).join('');}
function gift(t,open){const lid=open?-80-ease(open)*160:-80;return `<g transform="translate(540,1250)"><rect x="-170" y="-80" width="340" height="250" rx="12" fill="#e63946" stroke="${OL}" stroke-width="8"/><rect x="-25" y="-80" width="50" height="250" fill="#ffd166"/><g transform="translate(0,${lid-(-80)}) rotate(${open?ease(open)*-20:0})"><rect x="-190" y="-130" width="380" height="60" rx="10" fill="#c1121f" stroke="${OL}" stroke-width="8"/><rect x="-25" y="-130" width="50" height="60" fill="#ffd166"/><path d="M0,-130 q-80,-80 -100,-10 q60,20 100,10 q80,-80 100,-10 q-60,20 -100,10Z" fill="#ffd166" stroke="${OL}" stroke-width="5"/></g></g>`;}
function scene(t){
  let s='';
  if(t<3.9){ s=Wz(t,xroom(t)+tree(t,250,1350,.85)+me({t,expr:'happy',pose:'fist',x:700,y:1380,s:.85,mush:true,talk:true},santaHat)); }
  else if(t<7.6){ s=Wz(t-3.9,xroom(t)+tree(t,250,1350,.85,false)+me({t,expr:t<5.4?'happy':'sweat',pose:'down',x:640,y:1380,s:.85,mush:true,tilt:t>=5.4?Math.sin(t*6)*8:0,sweatDrop:t>=5.4},santaHat+(t>=5.4?tangle(t):''))); }
  else if(t<10.3){ const op=t>=8.8?P(t,8.8,.6):0;
    s=Wz(t-7.6,xroom(t)+tree(t,170,1350,.7)+me({t,expr:'happy',pose:'down',x:760,y:1280,s:.75,mush:true,talk:true},santaHat)+gift(t,op)+(op?sparkles(t,[[400,1000],[680,980],[540,900]],'#ffd166'):'')); }
  else if(t<14.35){ s=Wz(t-10.3,xroom(t)+tree(t,170,1350,.7)+me({t,expr:t<11.7?'neutral':'shock',pose:'phone',glow:true,x:620,y:1330,s:.9,mush:true},santaHat+`<ellipse cx="-100" cy="-268" rx="55" ry="28" fill="#ff4d6d" opacity="${t>=11.7?.7:0}"/><ellipse cx="100" cy="-268" rx="55" ry="28" fill="#ff4d6d" opacity="${t>=11.7?.7:0}"/>`)
      +`<g transform="translate(540,${420-(1-ease(P(t,10.45,.4)))*300})"><rect x="-330" y="-80" width="660" height="160" rx="30" fill="#ffffffee" stroke="#ddd" stroke-width="4"/><circle cx="-255" cy="0" r="46" fill="#3b82f6"/><text x="-190" y="-12" font-size="36" font-weight="700" fill="#222">ภูมิ 💪</text><text x="-190" y="38" font-size="32" fill="#444">เมอร์รี่คริสต์มาสนะ 🎄✨</text></g>`+(t>=11.7?`<text x="880" y="900" font-size="100">💓</text>`:'')); }
  else if(t<17.45){ const fw=Array.from({length:3}).map((_,j)=>{const k=((t-14.35)*.8+j*.33)%1;return Array.from({length:12}).map((_,i)=>{const a=i/12*Math.PI*2;return `<circle cx="${[300,780,540][j]+Math.cos(a)*k*150}" cy="${[500,450,320][j]+Math.sin(a)*k*150}" r="${10*(1-k)+3}" fill="${['#ffd166','#ff8fa3','#7ee0b5'][j]}" opacity="${1-k}"/>`}).join('')}).join('');
    s=Wz(t-14.35,`<rect width="1080" height="1920" fill="#1b2340"/>`+fw+`<text x="540" y="760" text-anchor="middle" font-size="130" font-weight="800" fill="#ffd166" opacity="${P(t,14.5,.4)}">2027</text>`+me({t,expr:'happy',pose:'fist',x:540,y:1450,s:.9,mush:true,talk:true},santaHat)); }
  else s=shortEnd(t,17.45,'คริสต์มาสนี้อยู่กับใคร? 🎄','คอมเมนต์บอกหน่อย 👇');
  const cur=SUBS.find(([a,b])=>t>=a&&t<b); if(cur) s+=sub(cur[2],t-cur[0]);
  return s;
}
