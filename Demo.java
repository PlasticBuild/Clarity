package com.plasticbuild.clarityprobe;
import android.media.*;
import android.widget.*;
import java.io.*;
import java.nio.*;
import java.util.concurrent.atomic.AtomicInteger;

final class Demo {
 final Main owner;
 final Button play;
 final TextView note;
 final String[] labels={"Noisy call","RNNoise","WebRTC","SpeexDSP"};
 final String[] files={"noisy","rnnoise","webrtc","speex"};
 volatile int selected;
 final AtomicInteger generation=new AtomicInteger();
 boolean playing;
 Demo(Main a){
  owner=a;
  a.line("DENOISER COMPARISON",13,a.accent);
  play=new Button(a);play.setText("Play sample");a.page.addView(play);
  RadioGroup group=new RadioGroup(a);a.page.addView(group);
  for(int i=0;i<4;i++){
   RadioButton b=new RadioButton(a);b.setId(210+i);b.setText(labels[i]);b.setTextSize(16);b.setMinimumHeight(a.dp(44));group.addView(b);
  }
  group.check(210);
  note=a.line("10.5 s loop  ·  Switch while listening. These are preprocessed samples only. Speech from Open Speech Repository with simulated call distortion.",14,a.pale);
  group.setOnCheckedChangeListener((g,id)->selected=id-210);
  play.setOnClickListener(v->{
   if(playing){stop();return;}
   if(a.audio.getMode()!=AudioManager.MODE_NORMAL){Toast.makeText(a,"End the call before playing samples",0).show();return;}
   Main.stopTest("Original audio");
   playing=true;play.setText("Stop sample");a.toggle.setEnabled(false);
   int token=generation.incrementAndGet();
   new Thread(()->stream(token),"ClarityDemo").start();
  });
 }
 void stop(){
  generation.incrementAndGet();playing=false;play.setText("Play sample");owner.toggle.setEnabled(true);
 }
 void stream(int token){
  AudioTrack track=null;
  try{
   short[][] clips=new short[4][84000];
   for(int i=0;i<4;i++){
    byte[] data=new byte[168000];
    try(DataInputStream in=new DataInputStream(owner.getAssets().open(files[i]+".pcm"))){in.readFully(data);}
    ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(clips[i]);
   }
   if(token!=generation.get())return;
   track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
    .setAudioFormat(new AudioFormat.Builder().setSampleRate(8000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
    .setBufferSizeInBytes(Math.max(1280,AudioTrack.getMinBufferSize(8000,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT))).build();
   int pos=0,prev=selected;
   short[] frame=new short[160];track.play();
   while(token==generation.get()){
    int next=selected;
    for(int i=0;i<160;i++)frame[i]=(short)((clips[prev][pos+i]*(159-i)+clips[next][pos+i]*i)/159);
    int written=0;
    while(written<160 && token==generation.get()){
     int count=track.write(frame,written,160-written);
     if(count<=0)throw new IOException();written+=count;
    }
    prev=next;pos=(pos+160)%84000;
   }
  }catch(Exception error){
   owner.runOnUiThread(()->{if(token==generation.get()){stop();note.setText("Playback unavailable. "+error.getClass().getSimpleName());}});
  }finally{if(track!=null)track.release();}
 }
}
