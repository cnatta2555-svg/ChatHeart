const {chromium}=require('playwright');
const labels=[['title','รวมฮาซีซั่น 1 😂','30 วันใจพัง... แต่ฮาทุกวัน'],
 ['d1','Day 1','นิ้วลั่น 👆'],['d2','Day 2','จำเบอร์ได้ทุกตัว ☎️'],['d4','Day 4','ร้องไห้กับลุง 🚕'],['d5','Day 5','โต๊ะเดิมนะคะ 😊'],
 ['d6','Day 6','ไม่นะะะะ 🍻'],['d8','Day 8','ทรงเห็ด 🍄'],['d15','Day 15','ปูหนีบ 🦀'],['d16','Day 16','ยามมาเคาะ 🚨'],
 ['d17','Day 17','ตกลู่วิ่ง 🏃‍♀️'],['d18','Day 18','รูปไม่ตรงปก 👴'],['d25','Day 25','หลบหลังหุ่น 🛍️']];
(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:540,height:960},deviceScaleFactor:2});
for(const [id,a,c] of labels){
  const big=id==='title';
  require('fs').writeFileSync(__dirname+'/sp1_tmp.html',`<html><head><style>
  @font-face{font-family:K;font-weight:800;src:url(node_modules/@fontsource/kanit/files/kanit-thai-800-normal.woff2)}
  @font-face{font-family:K;font-weight:800;src:url(node_modules/@fontsource/kanit/files/kanit-latin-800-normal.woff2);unicode-range:U+0000-00FF}
  html,body{margin:0;background:transparent;font-family:K,'Noto Color Emoji'}</style></head><body>
  <svg width="540" height="960" viewBox="0 0 1080 1920" xmlns="http://www.w3.org/2000/svg">
  ${big?`<g transform="translate(540,1620) rotate(-3)"><rect x="-430" y="-120" width="860" height="240" rx="30" fill="#ff3b5c" stroke="#fff" stroke-width="12"/><text y="-12" text-anchor="middle" font-size="84" font-weight="800" fill="#fff">${a}</text><text y="78" text-anchor="middle" font-size="52" font-weight="800" fill="#ffd166">${c}</text></g>`
   :`<g transform="translate(820,1660) rotate(-4)"><rect x="-210" y="-85" width="420" height="170" rx="24" fill="#ffd166" stroke="#2b2140" stroke-width="8"/><text y="-10" text-anchor="middle" font-size="58" font-weight="800" fill="#2b2140">${a}</text><text y="58" text-anchor="middle" font-size="42" font-weight="800" fill="#2b2140">${c}</text></g>`}
  </svg></body></html>`); await p.goto('file://'+__dirname+'/sp1_tmp.html');
  await p.evaluate(()=>document.fonts.ready);
  await p.screenshot({path:`sp1/${id}.png`,omitBackground:true});
}
await b.close();})();
