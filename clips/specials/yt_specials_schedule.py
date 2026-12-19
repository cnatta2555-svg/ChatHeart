import json,subprocess
SHA='65e75ad6b6c4a5575fb84bb74d5052afeccb4479'; ACC='6b12b775d399e39e6c1b0193'
TAGS='#มูฟออน #อกหัก #แฟนเก่า #การ์ตูน #น้องมูฟ #Shorts'
P=[('special1_funny_moments','2027-01-04','รวมฮาซีซั่น 1 😂 ซีนไหนฮาสุด? #Shorts','รวมซีนเด็ดน้องมูฟ 30 วันใจพัง... แต่ฮาทุกวัน 😂 ซีนไหนฮาสุด? คอมเมนต์ Day มาเลย 👇'),
   ('special2_5_lessons','2027-01-05','5 สิ่งที่น้องมูฟเรียนรู้จากการมูฟออน 30 วัน #Shorts','30 วันก่อนส่องไอจีเขาวันละ 47 ครั้ง... นี่คือ 5 สิ่งที่ได้เรียนรู้ 📝 ข้อไหนตรงกับคุณ? คอมเมนต์เลขมาเลย 👇'),
   ('special4_season2_teaser','2027-01-06','น้องมูฟ ซีซั่น 2: หาแฟนใหม่ใน 30 วัน 💘 เริ่มพรุ่งนี้! #Shorts','ภูมิ หนุ่มฟิตเนส 💪 · ต้นกล้า บาริสต้า ☕ · บอส เพื่อนสนิท 🫂 ... แล้วถ้าแฟนเก่ากลับมาล่ะ? ซีซั่น 2 เริ่มพรุ่งนี้!')]
for f,date,title,cap in P:
    body={'content':cap+'\n\n'+TAGS,'mediaItems':[{'type':'video','url':f'https://raw.githubusercontent.com/cnatta2555-svg/ChatHeart/{SHA}/clips/specials/{f}.mp4'}],
          'scheduledFor':f'{date}T12:30:00Z','externalId':f'special-youtube-{f}',
          'platforms':[{'platform':'youtube','accountId':ACC,'platformSpecificData':{'title':title[:100],'visibility':'public','madeForKids':False,'categoryId':'23','defaultLanguage':'th','defaultAudioLanguage':'th'}}]}
    out=subprocess.run(['curl','-sS','-m','120','-X','POST','https://zernio.com/api/v1/posts','-H','Content-Type: application/json','-d',json.dumps(body)],capture_output=True,text=True).stdout
    j=json.loads(out); p=j.get('post',j); print(f,date,p.get('status') or j.get('error') or out[:200],p.get('_id',''))
