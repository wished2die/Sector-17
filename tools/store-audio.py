"""Original procedural mono game effects. Run from the project root with numpy and PyAV."""
from pathlib import Path
import json
import av
import numpy as np

assets = Path('src/main/resources/assets/scpsurvival')
folder = assets/'sounds/store'
folder.mkdir(exist_ok=True, parents=True)
registry = json.loads((assets/'sounds.json').read_text(encoding='utf8'))
rng = np.random.default_rng(49002)
rate = 44100
tau = np.pi * 2

def sound(key, seconds, variants=1):
    names = []
    for i in range(variants):
        t = np.arange(round(seconds*rate))/rate
        u = t/seconds
        noise = rng.normal(size=t.size)
        low = np.convolve(noise, np.ones(29)/5.4, 'same')
        freq = (72+6*i)*(1-.34*u+.06*np.sin(t*21)+.014*low)
        phase = np.cumsum(freq)*tau/rate
        throat = sum(np.sin(phase*j)/(j**.67) for j in range(1,11))
        breath = (.16*noise+.65*low)*(.55+.4*np.sin(phase))
        if key == 'patient_breath':
            out = (.32*throat+breath)*(.65+.35*np.sin(7*t))*np.sin(np.pi*u)**1.5
        elif key == 'patient_rise':
            out = (throat+.32*breath)*np.sin(np.pi*u)**2
            for hit in [.05,.19,.3,.78]:
                out += 1.6*noise*np.exp(-abs(t-hit)*105)
        elif key == 'patient_hurt':
            out = (np.sin(2.1*phase)+.6*breath+.6*np.sin(phase*4.2))*np.exp(-3*u)
        elif key == 'patient_end':
            out = (np.sin(phase)+.45*breath+.6*np.sin(phase*2))*np.exp(-2.2*u)+low*np.exp(-abs(t-1)*23)
        elif key in ('patient_step','patient_strike'):
            out = (.8*low+np.sin(phase*1.35))*np.exp(-10*u)+.18*noise*np.sin(np.pi*u)**2
            if key=='patient_strike':out += .75*throat*np.exp(-abs(u-.42)*7)
        elif key=='store_hum':
            out = (.4*np.sin(100*tau*t)+.18*np.sin(201*tau*t)+.22*low+.06*noise)*np.sin(np.pi*u)**2
        else:
            out = .012*noise
            notes={'staff_call':[330,247,233,165], 'store_open':[392,493.88,587.33,784],'store_close':[587.33,493.88,392,293.66]}[key]
            for j,f in enumerate(notes):
                x=np.maximum(t-j*.32,0)
                out += (np.sin(tau*f*x)+.22*np.sin(tau*2.013*f*x))*np.exp(-4*x)*np.minimum(100*x,1)
            if key=='staff_call':out+=.15*throat*np.sin(6*t)**4
        out*=np.minimum(1,t*150)*np.minimum(1,(seconds-t)*15)
        out=np.ascontiguousarray((out*.83/max(abs(out))).astype('float32')[None,:])
        name=key+str(i)
        with av.open(str(folder/(name+'.ogg')),'w') as file:
            stream=file.add_stream('libvorbis',rate=rate)
            stream.layout='mono'
            for start in range(0,t.size,1024):
                frame=av.AudioFrame.from_ndarray(out[:,start:start+1024],format='fltp',layout='mono')
                frame.sample_rate=rate
                frame.pts=start
                for packet in stream.encode(frame): file.mux(packet)
            for packet in stream.encode():file.mux(packet)
        with av.open(str(folder/(name+'.ogg'))) as check:
            assert sum(frame.samples for frame in check.decode(audio=0))>=t.size-1024
        names.append('scpsurvival:store/'+name)
    registry['ld_'+key]={'sounds':names}

for k,d,n in [('breath',1.8,3),('hurt',.57,2),('end',1.52,1),('strike',.45,2),('step',.31,3),('rise',2.2,1)]:
    sound('patient_'+k,d,n)
for k in ['store_open','store_close','staff_call','store_hum']:
    sound(k,5 if k=='store_hum' else 2.4)
(assets/'sounds.json').write_text(json.dumps(registry,ensure_ascii=False,separators=(',',':'))+'\n',encoding='utf8')
