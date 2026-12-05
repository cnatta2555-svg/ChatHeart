const SUBS=[
 [0.0,3.3,'30 วันก่อน ฉันส่องไอจีเขา\nวันละ 47 ครั้ง 📱'],[3.3,5.6,'นี่คือ 5 สิ่งที่ฉันได้เรียนรู้ 📝'],
 [5.6,9.2,'ร้องไห้ได้\nไม่ได้แปลว่าอ่อนแอ'],[9.2,12.9,'ลบเบอร์ได้\nแต่ไม่ต้องลบความทรงจำ'],
 [12.9,16.1,'เพื่อนกับแม่\nคือฮีโร่ตัวจริง'],[16.1,18.7,'ไม่ต้องตอบทุกข้อความ'],
 [18.7,22.9,'มูฟออนไม่ใช่การลืม\nแต่คือการรู้สึกเฉยๆ'],[22.9,25.4,'ข้อไหนตรงกับคุณที่สุด?\nคอมเมนต์เลขมาเลย 👇'],
];
const END=27.5;
function scene(t){
  let s='';
  if(t<3.3){ const n=Math.min(47,1+Math.floor(ease(P(t,.3,2.5))*46));
    s=Wz(t,bedroom(t)+me({t,expr:'sad',pose:'phone',glow:true,x:540,y:1200})+`<rect width="1080" height="1920" fill="#c9a46b" opacity=".28"/><g transform="translate(540,520) rotate(-4)"><rect x="-300" y="-70" width="600" height="140" rx="24" fill="#ff3b5c" stroke="${OL}" stroke-width="8"/><text y="22" text-anchor="middle" font-size="58" font-weight="800" fill="#fff">ส่องวันนี้: ${n} ครั้ง</text></g>`); }
  else if(t<5.6){ s=Wz(t-3.3,rays(t,'#ff8fa3','#ffc2d1',540,900,.5)+`<g transform="translate(540,520) rotate(-3) scale(${back(P(t,3.4,.35))})"><rect x="-420" y="-120" width="840" height="240" rx="30" fill="#fff" stroke="${OL}" stroke-width="10"/><text y="35" text-anchor="middle" font-size="84" font-weight="800" fill="${OL}">5 สิ่งที่เรียนรู้ 📝</text></g>`+me({t,expr:'happy',pose:'down',x:540,y:1450,s:.9,mush:true,talk:true})); }
  else if(t<9.2){ s=Wz(t-5.6,kitchen(t)+me({t,expr:'cry',pose:'bowl',tears:true,x:600,y:1250,s:.9})+numBadge(t,5.6,1)); }
  else if(t<12.9){ s=Wz(t-9.2,`<rect width="1080" height="1920" fill="#f4e4c1"/><g transform="translate(540,1000) rotate(-4)"><rect x="-380" y="-300" width="760" height="600" rx="20" fill="#fffaf0" stroke="#c9a46b" stroke-width="14"/><text y="-200" text-anchor="middle" font-size="44" font-weight="800" fill="#8b5e34">สมุดความทรงจำ 📒</text><text y="60" text-anchor="middle" font-size="200">🎟️</text></g>`+numBadge(t,9.2,2,'#7c6cd6')); }
  else if(t<16.1){ s=Wz(t-12.9,rays(t,'#ffb38a','#ffe0b3',540,900,.5)+who({t,expr:'happy',pose:'down',x:200,y:1400,s:.65},'mom')+who({t,expr:'happy',pose:'fist',x:880,y:1400,s:.65},'f1')+me({t,expr:'happy',pose:'down',x:540,y:1380,s:.8,mush:true})+numBadge(t,12.9,3,'#2e7d5b')); }
  else if(t<18.7){ s=Wz(t-16.1,phone(t,`<rect x="226" y="276" width="628" height="1368" rx="58" fill="#7ee0b5"/><text x="540" y="1150" text-anchor="middle" font-size="220">🔕</text>`)+numBadge(t,16.1,4,'#3b82f6')); }
  else if(t<22.9){ s=Wz(t-18.7,rays(t,'#8fd3ff','#fff6c9',540,900,.55)+me({t,expr:t<20.8?'neutral':'happy',pose:'down',x:540,y:1420,s:.9,mush:true,talk:true})+numBadge(t,18.7,5,'#ffb703')+(t>=20.8?`<text x="860" y="1000" font-size="110">😌</text>`:'')); }
  else if(t<25.4){ s=Wz(t-22.9,rays(t,'#7c6cd6','#9b8cf0',540,900)+[1,2,3,4,5].map((n,i)=>t>=23.0+i*.25?`<g transform="translate(${200+i*170},${520+(i%2)*90}) scale(${back(P(t,23.0+i*.25,.3))})"><circle r="64" fill="#fff" stroke="${OL}" stroke-width="6"/><text y="26" text-anchor="middle" font-size="72" font-weight="800" fill="${OL}">${n}</text></g>`:'').join('')+me({t,expr:'happy',pose:'down',x:540,y:1450,s:1.05,mush:true,talk:true})); }
  else s=shortEnd(t,25.4,'คอมเมนต์เลข 1–5 👇','ข้อไหนโดนใจคุณ?');
  const cur=SUBS.find(([a,b])=>t>=a&&t<b); if(cur) s+=sub(cur[2],t-cur[0]);
  return s;
}
