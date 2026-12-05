const SUBS=[];
const END=3.5;
function scene(t){
  return rays(t,'#9b5de5','#ff8fa3',540,960,.45)
   +`<g transform="translate(540,520) rotate(-3) scale(${back(P(t,0,.35))})"><rect x="-440" y="-130" width="880" height="260" rx="30" fill="#fff" stroke="${OL}" stroke-width="10"/><text y="-15" text-anchor="middle" font-size="68" font-weight="800" fill="${OL}">ซีนไหนฮาสุด? 😂</text><text y="75" text-anchor="middle" font-size="52" font-weight="800" fill="#ff3b5c">คอมเมนต์ "Day" มาเลย 👇</text></g>`
   +me({t,expr:'happy',pose:'fist',x:540,y:1350,s:.85,mush:true})
   +`<g opacity="${P(t,.8,.3)}" transform="translate(540,1700) scale(${1+Math.sin(t*6)*.04})"><rect x="-330" y="-60" width="660" height="120" rx="60" fill="#ff3b5c"/><text y="20" text-anchor="middle" font-size="48" font-weight="800" fill="#fff">ซีซั่น 2 เร็วๆ นี้ 💘</text></g>`;
}
