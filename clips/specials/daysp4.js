const SUBS=[
 [0.2,1.8,'มูฟออนครบร้อยแล้ว... 💯'],[1.8,3.9,'ต่อไปคือภารกิจ\nที่ยากกว่าเดิม'],[3.95,6.8,'หาแฟนใหม่ ใน 30 วัน!! 💘'],
 [6.9,8.4,'หนุ่มฟิตเนสผู้อบอุ่น...'],[8.4,9.95,'บาริสต้าขี้เล่น...'],[9.95,12.7,'หรือเพื่อนสนิท\nที่อยู่ข้างๆ มาตลอด'],
 [12.8,14.7,'แล้วถ้าแฟนเก่ากลับมาล่ะ? 😱'],[14.8,17.5,'น้องมูฟ ซีซั่น 2\nเริ่มพรุ่งนี้!!'],
];
const END=19.5;
function hud2(){return `<g transform="translate(60,120)"><rect width="560" height="76" rx="12" fill="#0d1124" opacity=".82"/><rect width="8" height="76" fill="#ff8fa3"/><text x="34" y="51" font-size="36" font-weight="700" fill="#fff">• เหลือ 30 วัน</text><text x="290" y="51" font-size="36" font-weight="700" fill="#ff8fa3">ใจเต้น 0% 💓</text></g>`;}
function scene(t){
  let s='';
  if(t<3.9){ s=gaugeScene(t,0,95,100,.3,t>=.6?fireworks(t,.6):''); }
  else if(t<6.85){ s=Wz(t-3.9,rays(t,'#9b5de5','#ff8fa3',540,960,.45)+`<g transform="translate(540,560) rotate(-4) scale(${back(P(t,4.0,.35))})"><rect x="-420" y="-150" width="840" height="300" rx="30" fill="#ff3b8a" stroke="#fff" stroke-width="12"/><text y="-30" text-anchor="middle" font-size="64" font-weight="800" fill="#fff">ภารกิจใหม่</text><text y="70" text-anchor="middle" font-size="76" font-weight="800" fill="#ffd166">หาแฟนใหม่ใน 30 วัน 💘</text></g>`+me({t,expr:'determined',pose:'fist',x:540,y:1450,s:.85,mush:true})+hud2()); }
  else if(t<8.4){ s=Wz(t-6.85,charCard(t,6.9,who({t,expr:'happy',pose:'fist',x:540,y:1400,s:.95,male:true},'guy'),'ภูมิ 💪','หนุ่มฟิตเนส ผู้อบอุ่น','#3b82f6')); }
  else if(t<9.95){ s=Wz(t-8.4,charCard(t,8.45,who({t,expr:'happy',pose:'down',x:540,y:1400,s:.95,male:true},'barista',baristaApron),'ต้นกล้า ☕','บาริสต้า ขี้เล่น','#b5835a')); }
  else if(t<12.75){ s=Wz(t-9.95,charCard(t,10.0,who({t,expr:'happy',pose:'down',x:540,y:1400,s:.95,male:true},'boss'),'บอส 🫂','เพื่อนสนิท ที่อยู่ข้างๆ มาตลอด','#7d8698')); }
  else if(t<14.75){ const fl=(t*3)%1<.08;
    s=Wz(t-12.75,`<rect width="1080" height="1920" fill="#14141f"/>`+`<g opacity=".95">${who({t,expr:'neutral',pose:'down',x:540,y:1400,s:1,male:true},'ex').replace(/fill="#(e8b48a|6b5b7b|54476a|2a1d2f|ff8fa3)"/g,'fill="#1b1830"')}</g><text x="540" y="560" text-anchor="middle" font-size="220" font-weight="800" fill="#ff3b5c">?</text><rect width="1080" height="1920" fill="#fff" opacity="${fl?.5:0}"/>`); }
  else if(t<17.5){ s=rays(t,'#9b5de5','#ff8fa3',540,960,.45)+`<g transform="translate(540,560) rotate(-4) scale(${back(P(t,14.85,.35))})"><rect x="-420" y="-150" width="840" height="300" rx="30" fill="#ff3b8a" stroke="#fff" stroke-width="12"/><text y="-30" text-anchor="middle" font-size="72" font-weight="800" fill="#fff">น้องมูฟ ซีซั่น 2</text><text y="72" text-anchor="middle" font-size="64" font-weight="800" fill="#ffd166">หาแฟนใหม่ใน 30 วัน 💘</text></g>`
      +who({t,expr:'happy',pose:'down',x:180,y:1500,s:.5,male:true},'guy')+who({t,expr:'happy',pose:'down',x:900,y:1500,s:.5,male:true},'barista',baristaApron)+who({t,expr:'happy',pose:'down',x:900,y:1150,s:.4,male:true},'boss')+me({t,expr:'happy',pose:'fist',x:540,y:1450,s:.85,mush:true})+hud2(); }
  else { const lt=t-17.5; s=`<rect width="1080" height="1920" fill="#1b2340"/><g transform="translate(540,800) scale(${back(P(lt,0,.35))})"><text text-anchor="middle" font-size="110" font-weight="800" fill="#ffd166">เริ่มพรุ่งนี้! ⏳</text></g><g transform="translate(540,1300)"><rect x="-330" y="-60" width="660" height="120" rx="60" fill="#ff3b5c"/><text y="20" text-anchor="middle" font-size="48" font-weight="800" fill="#fff">กดติดตาม ไม่งั้นพลาด! 💘</text></g>`; }
  const cur=SUBS.find(([a,b])=>t>=a&&t<b); if(cur) s+=sub(cur[2],t-cur[0]);
  return s;
}
