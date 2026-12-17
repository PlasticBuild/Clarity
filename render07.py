"""Render v0.7 on CPU. No network calls. See README for model hashes and sources."""
import numpy as np
from scipy import signal as s
from scipy.io import wavfile
from pathlib import Path
import subprocess, tempfile, sherpa_onnx as so

def read(name):
    return np.fromfile('assets/'+name+'.pcm','<i2').astype(float)

def up(x,n=2):
    return s.resample_poly(x,n,1)

x=read('noisy')
active=np.repeat(np.std(x.reshape(-1,400),axis=1)>750,800)
target=np.std(up(read('rnnoise'))[active])
ref=up(x)
padded=np.pad(x,(0,4000))

def save(name,y):
    shift=s.correlation_lags(len(y),len(ref))[np.argmax(s.correlate(y,ref,method='fft'))]
    assert abs(shift)<3200
    y=np.pad(y,(max(0,-shift),0))[max(0,shift):][:len(ref)].copy()
    assert len(y)==168000 and np.isfinite(y).all()
    y*=target/np.std(y[active])
    fade=np.linspace(0,1,160)
    y[:160]*=fade
    y[-160:]*=fade[::-1]
    assert abs(y).max()<32000 and np.std(y)>500
    print(name,'offset',shift,'peak',abs(y).max(),'active RMS',np.std(y[active]))
    np.rint(y).astype('<i2').tofile('assets/'+name+'.pcm')
    return y

def restore(y):
    # Create a low-level upper band from harmonics of surviving speech.
    def band(a,l,h):
        return s.sosfiltfilt(s.butter(4,[l,h],fs=16000,btype='bandpass',output='sos'),a)
    detail=band(y,1150,2450)
    power=s.sosfiltfilt(s.butter(2,16,fs=16000,output='sos'),detail**2)
    envelope=np.sqrt(np.maximum(0,power)+100**2)
    extra=band(detail*np.tanh(detail/envelope),2600,4900)
    return y+.68*detail+.56*extra

for name in ['dpdfnet2','dpdfnet8','gtcrn_simple']:
    config=so.OfflineSpeechDenoiserConfig()
    engine=config.model.gtcrn if name.startswith('gtcrn') else config.model.dpdfnet
    engine.model='models/'+name+'.onnx'
    denoise=so.OfflineSpeechDenoiser(config)
    assert denoise.sample_rate==16000
    audio=denoise.run((up(padded)/32768).astype('f'),16000)
    y=save(name,np.array(audio.samples,dtype=float))
    if name=='dpdfnet8':
        save('restore',restore(y))

with tempfile.TemporaryDirectory() as work:
    path=Path(work)/'sample.wav'
    wavfile.write(path,48000,up(padded,6).astype('<i2'))
    subprocess.run(['models/deep-filter','-v','-D','-o',work+'/out',str(path)],check=True)
    rate,pcm=wavfile.read(work+'/out/sample.wav')
    assert rate==48000
    save('deepfilter3',s.resample_poly(pcm.astype(float),1,3))
