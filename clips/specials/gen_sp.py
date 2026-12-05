import json,re,sys,subprocess,base64,wave
md=open('/home/user/ChatHeart/clips/specials/scripts_specials.md',encoding='utf-8').read()
for sec in re.split(r'\n## ',md)[1:]:
    key=re.match(r'(SP\d+)',sec).group(1).lower()
    if key not in sys.argv[1:]: continue
    mood=re.search(r'mood: (.+)',sec).group(1)
    lines=re.search(r'```\n(.+?)```',sec,re.S).group(1).strip()
    prompt=('Speak the Thai transcript below as a young Thai woman (the cartoon character "Nong Moove") talking to her audience: friendly, natural, fast-paced, with short pauses between lines. Mood: '+mood+'. Only speak the transcript lines. Do not read these directions.\n\nTranscript:\n'+lines)
    body={'contents':[{'parts':[{'text':prompt}]}],'generationConfig':{'responseModalities':['AUDIO'],'speechConfig':{'voiceConfig':{'prebuiltVoiceConfig':{'voiceName':'Leda'}}}}}
    out=subprocess.run(['curl','-sS','-m','300','-X','POST','https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash-tts:generateContent','-H','Content-Type: application/json','-d',json.dumps(body)],capture_output=True).stdout
    d=json.loads(out)
    if 'error' in d: print(key,d['error']); continue
    part=d['candidates'][0]['content']['parts'][0]['inlineData']; pcm=base64.b64decode(part['data'])
    path=f'clip/voice_d{key}.wav'
    if pcm[:4]==b'RIFF': open(path,'wb').write(pcm)
    else:
        w=wave.open(path,'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(24000); w.writeframes(pcm); w.close()
    print(key, subprocess.run(['ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',path],capture_output=True,text=True).stdout.strip())
