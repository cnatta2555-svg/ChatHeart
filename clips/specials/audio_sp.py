from audio_lib import *
import re
def subs_times(k):
    js=open(f'day{k}.js').read(); return [float(x) for x in re.findall(r"\[\s*([\d.]+),[\d.]+,'",js)]
def base(k,D,volf,major=True):
    m=Mix(D); music(m,volf,major)
    for x in subs_times(k): m.add(x,pop,.07)
    return m
m=base('sp2',27.5,lambda t:.035 if t<25.4 else .05)
for x in [5.6,9.2,12.9,16.1,18.7]: m.add(x,tone(1047,.4,6)+tone(1568,.4,6),.18); m.add(x,sweep(300,900,.2,8),.12)
for k in range(5): m.add(23.0+k*.25,tone(880+k*110,.12,18),.1)
endjingle(m,25.4); finish(m,'voice_dsp2.wav','audio_dsp2.wav')
m=base('sp3',19.5,lambda t:.03 if t<17.45 else .05)
for k in range(30): m.add(0.1+k*.5,tone(2637 if k%2 else 3136,.15,25),.05)
m.add(5.4,sweep(900,300,.4,5),.15); m.add(8.8,sweep(400,1600,.35,5),.18); m.add(9.0,tone(1568,.5,5)+tone(2093,.5,5),.15)
m.add(10.45,tone(1319,.3,8)+tone(1760,.3,8),.22)
for k in range(6): m.add(11.7+k*.35,tone(60,.12,20),.3)
for k in range(6): m.add(14.4+k*.45,noise(.25,12,k),.12); m.add(14.4+k*.45,sweep(300,1500,.25,6)*.4,.12)
endjingle(m,17.45); finish(m,'voice_dsp3.wav','audio_dsp3.wav')
m=base('sp4',19.5,lambda t:.04 if t<12.75 else (0 if t<14.75 else .05))
m.add(0.3,sweep(300,1200,.8,2),.18)
for k in range(5): m.add(.6+k*.3,noise(.2,14,k),.1)
m.add(3.95,sweep(200,1200,.6,3),.25)
for x in [6.9,8.45,10.0]: m.add(x,tone(110,.4,6,'sq'),.2); m.add(x,sweep(600,1600,.25,8),.15)
m.add(12.8,sweep(200,50,1.5,1.5),.45); m.add(12.85,noise(.6,4,9),.2)
m.add(14.85,sweep(200,1200,.6,3),.25); m.add(15.0,tone(784,.6,4)+tone(1047,.6,4),.25); m.add(15.3,tone(1319,1.2,2),.25)
m.add(17.5,tone(1568,.8,3),.2); finish(m,'voice_dsp4.wav','audio_dsp4.wav')
