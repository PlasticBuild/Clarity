# Open Speech Repository, American English. Use Python 3.12 with scipy, numpy,
# pyrnnoise 0.4.6, webrtc-noise-gain 1.3.0 and system libspeexdsp.so.1.
import numpy as np, scipy.signal as s, scipy.io.wavfile as wav, ctypes as c,glob,sys,urllib.request,io
source='https://www.voiptroubleshooter.com/open_speech/american/OSR_us_000_0010_8k.wav'
rate,x=wav.read(io.BytesIO(urllib.request.urlopen(source).read()) if len(sys.argv)==1 else sys.argv[1])
assert rate==8000
x=x[:84000].astype(float)
z=s.sosfilt(s.butter(4,[320,2300],fs=8000,btype='bandpass',output='sos'),x)
z+=np.random.default_rng(123).normal(0,360,len(x))
v=s.resample_poly(np.pad(z,(0,1600)),2,1)
import webrtc_noise_gain as w
a=w.AudioProcessor(noise_suppression=3)
web=np.frombuffer(b''.join(a.Process10ms(i.tobytes()).audio for i in v.astype('<i2').reshape(-1,160)),dtype='<i2').astype(float)
P=c.c_void_p
lib=c.CDLL(next(f for path in sys.path for f in glob.glob(path+'/pyrnnoise/librnnoise.so')))
lib.rnnoise_create.restype=P
state=P(lib.rnnoise_create(None))
r=s.resample_poly(v,3,1).astype('f')
out=np.zeros_like(r)
for i,o in zip(r.reshape(-1,480),out.reshape(-1,480)):
 lib.rnnoise_process_frame(state,P(o.ctypes.data),P(i.ctypes.data))
sp=c.CDLL('libspeexdsp.so.1')
sp.speex_preprocess_state_init.restype=P
st=P(sp.speex_preprocess_state_init(320,16000))
speex=v.astype('<i2')
for row in speex.reshape(-1,320):sp.speex_preprocess_run(st,P(row.ctypes.data))
active=np.repeat(np.std(z.reshape(-1,400),axis=1)>750,400)
for name,y in [('noisy',z),('rnnoise',s.resample_poly(out,1,6)),('webrtc',s.resample_poly(web,1,2)),('speex',s.resample_poly(speex.astype(float),1,2))]:
 lag=np.argmax(s.correlate(y,z,method='fft'))-len(z)+1
 assert 0<=lag<=1500
 y=y[lag:lag+len(z)].astype(float)
 y*=2200/np.std(y[active])
 fade=np.linspace(0,1,160)
 y[:160]*=fade;y[-160:]*=fade[::-1]
 print(name,lag,np.max(abs(y)),np.std(y[~active]))
 assert np.max(abs(y))<32767
 y.astype('<i2').tofile('assets/'+name+'.pcm')
