# Schedules มูฟออน clips via the Zernio API (TikTok + YouTube Shorts) — 19:30 Asia/Bangkok daily.
# Usage: python3 zernio_schedule.py tiktok 21 22 ...   |   python3 zernio_schedule.py youtube 1 2 ...
# The Zernio API key is injected by the session network proxy; it is not stored here.
import json, sys, subprocess, datetime
SHA='0c3aa59cbd872226516ace299048eff2de64920b'   # pushed commit containing all clips
ACC={'tiktok':'6b12b32c9a09fca92be13d53','youtube':'6b12b775d399e39e6c1b0193'}
START={'tiktok':(21,datetime.date(2026,12,5)),'youtube':(1,datetime.date(2026,12,5))}  # (day, date) anchor
TAGS='#มูฟออน #อกหัก #แฟนเก่า #การ์ตูน #น้องมูฟ #30วัน'
EP={  # day: (short title, caption)
1:('ส่องไอจีแฟนเก่า วันละ 47 ครั้ง','เลิกกับแฟนมา 3 เดือน แต่ใจยังอยู่ที่เดิม... นิ้วลั่นกดไลก์รูปเขาไปแล้ว!!! 😭'),
2:('ลบเบอร์เขา แต่จำได้ทุกตัว','ลบเบอร์เขาแล้ว... แต่ดันจำได้ทุกตัว 081... หยุดเลยนะมือ! ❄️📱'),
3:('กล่องของขวัญ ทิ้งไม่ลง','ยืนหน้าถังขยะมาชั่วโมงนึง... ไม่ได้เก็บนะ แค่ฝากไว้ใต้เตียง 👉👈📦'),
4:('เพลงอกหักเล่นงานฉัน','กดข้ามก็เจอเพลงอกหัก หนีขึ้นแท็กซี่ ลุงเปิดเพลงเดียวกันเป๊ะ 🚕😭'),
5:('หมูกระทะ โต๊ะเดิม','"รับโต๊ะเดิมไหมคะ มาบ่อยกับแฟนนี่คะ" 😶🔥 เพื่อนรีบยัดหมูเข้าปาก'),
6:('เมาแล้วเกือบทัก','แก้วที่ 5 พิมพ์ว่า คิดถึงนะ... เพื่อนโยนมือถือลงถังน้ำแข็ง 🍻📵'),
7:('สรุปสัปดาห์แรก','ครบ 1 สัปดาห์ ยังไม่ได้ทักเขาเลยสักครั้ง! ตอนนี้คุณมูฟออนกี่ %? 👇'),
8:('ตัดผมใหม่ ได้ทรงเห็ด','อกหักต้องตัดผม... ทำไมเป็นทรงเห็ด!! 🍄 แต่ดูไปดูมาก็เหมือนคนใหม่'),
9:('สมัครฟิตเนส วิ่งด้วยความแค้น','ยกดัมเบล 1 กิโลแขนสั่น เห็นหน้าแฟนเก่าเลยวิ่งด้วยความแค้น 🔥🏃‍♀️'),
10:('กดอันฟอลโลว์เขา','ลุ้นยิ่งกว่ากู้ระเบิด 💣 อันฟอลโลว์แล้ว! มูฟออน 0% ไม่ติดลบแล้ว 🥳'),
11:('ลงสตอรี่ให้เขาเห็น','รีเฟรช 50 รอบ คนดูมีแค่แม่กับเพื่อน 2 คน... ร้องเพลงให้ห้องว่าง 🎤'),
12:('แม่โทรมา','"ลูก แฟนสบายดีไหม"... เลิกกับแฟนได้ แต่บ้านยังรอเราเสมอ 🏠❤️'),
13:('เขาไลก์สตอรี่ฉัน!','แจ้งเตือนเด้ง เขาไลก์สตอรี่ฉัน! หมายความว่าไง? หรือแค่นิ้วลั่น 😱'),
14:('สรุปสัปดาห์ที่ 2','ไลก์เดียวทำใจสั่นทั้งคืน แต่ไม่ได้ตอบ! ถ้าเป็นคุณจะตอบไหม? 👇'),
15:('ไปทะเลคนเดียว','เจอแต่คู่รักทั้งหาด... ขนาดปูยังหนีบใส่ 🦀😭'),
16:('ทำอาหารครั้งแรก ไข่ไหม้','ไข่ไหม้ สัญญาณไฟดังทั้งตึก ยามขึ้นมาเคาะประตู 🚨🍳'),
17:('หนุ่มฟิตเนสยิ้มให้','หนุ่มลู่วิ่งข้างๆ ยิ้มให้... แล้วฉันก็ตกลู่วิ่ง 😳💥'),
18:('โหลดแอปหาคู่','แมตช์แรกชวนขายตรง คนที่สองรูปไม่ตรงปก 👴📲'),
19:('เพื่อนเล่าความลับ','รู้ความจริงแล้วเจ็บ... แต่ใจเบาขึ้นเยอะ ☀️🤫'),
20:('ลบรูปคู่ 2,300 รูป','พื้นที่ว่าง +10GB ใจก็โล่งขึ้น ครึ่งทางแล้ว! 🗑️🎉'),
21:('สรุปสัปดาห์ที่ 3','สัปดาห์นี้ดีที่สุด! ใครเคยรู้ความจริงแล้วใจเบาขึ้นบ้าง? 👇'),
22:('เขาทักมา "สบายดีไหม"','ทุกอย่างพังในสามคำ 💔💬'),
23:('ตอบ หรือ ไม่ตอบ?','นางฟ้าบอกตอบ นางมารบอกไม่ตอบ ถ้าเป็นคุณจะตอบไหม? 😇😈👇'),
24:('ตอบสั้นๆ แล้วปิดแชท','พิมพ์ยาวแล้วลบ... สุดท้ายตอบแค่ "สบายดีจ้า" 🔕✍️'),
25:('เจอเขาที่ห้าง!','หลบหลังหุ่นโชว์... แล้วเดินสวนไปไม่หันกลับ ✨🛍️'),
26:('ทำไมรู้สึกเฉยๆ','ฟังเพลงคู่ก็เฉยๆ นึกถึงหน้าเขาก็เฉยๆ... นี่คือหายแล้วเหรอ? 😐'),
27:('เดตครั้งแรก','เดตกับหนุ่มฟิตเนส ไม่พูดถึงแฟนเก่าเลยสักคำ ☕💓'),
28:('จดหมายถึงตัวเอง','"ไม่ต้องเก่งทุกวัน แค่ไม่ยอมแพ้ก็พอ" ✉️🤍'),
29:('กล่องใต้เตียง','ไม่ได้ทิ้งเพราะเกลียด แต่เพราะไม่ต้องเก็บไว้อีกแล้ว 📦✨'),
30:('มูฟออน 100% (ตอนจบ)','ขอบคุณทุกคนที่อยู่ด้วยกันทั้ง 30 วัน... ซีซั่น 2 เร็วๆ นี้ 💘🎉'),
}
def due(platform,day):
    d0,dt=START[platform]; d=dt+datetime.timedelta(days=day-d0)
    return f'{d.isoformat()}T12:30:00Z'
def body(platform,day):
    t,c=EP[day]
    url=f'https://raw.githubusercontent.com/cnatta2555-svg/ChatHeart/{SHA}/clips/moveon30/day{day}.mp4'
    caption=f'Day {day}/30 มูฟออน · {t}\n{c}\n\n{TAGS}'
    if platform=='tiktok':
        psd={'privacyLevel':'PUBLIC_TO_EVERYONE','allowComment':True,'allowDuet':True,'allowStitch':True,'contentPreviewConfirmed':True,'expressConsentGiven':True}
    else:
        caption+=' #Shorts'
        psd={'title':f'มูฟออน 30 วัน Day {day}: {t} #Shorts'[:100],'visibility':'public','madeForKids':False,'categoryId':'23','defaultLanguage':'th','defaultAudioLanguage':'th'}
    return {'content':caption,'mediaItems':[{'type':'video','url':url}],'scheduledFor':due(platform,day),
            'platforms':[{'platform':platform,'accountId':ACC[platform],'platformSpecificData':psd}],'externalId':f'moveon30-{platform}-day{day}'}
def create(platform,day):
    out=subprocess.run(['curl','-sS','-m','120','-X','POST','https://zernio.com/api/v1/posts','-H','Content-Type: application/json','-d',json.dumps(body(platform,day))],capture_output=True,text=True).stdout
    try:
        j=json.loads(out); p=j.get('post',j)
        print(platform,day,due(platform,day),p.get('status') or j.get('error') or out[:300], p.get('_id',''))
    except Exception: print(platform,day,'ERR',out[:300])
if __name__=='__main__':
    plat=sys.argv[1]
    for d in map(int,sys.argv[2:]): create(plat,d)
