package com.plasticbuild.clarityprobe;
import android.media.*;
import android.widget.*;
import java.io.*;
import java.nio.*;
import java.util.concurrent.atomic.AtomicInteger;

final class Demo {
 final Main owner;
 final Button play;
 final LinearLayout panel;
 final TextView[] readings=new TextView[2];
 final ProgressBar[] meters=new ProgressBar[2];
 void level(int i,int db){
  readings[i].setText((i==0?"Sample input    ":"Sample output    ")+(db<=-60?"≤ −60":Integer.toString(db))+" dBFS");
  meters[i].setProgress(Math.max(0,60+db));
 }
 final TextView note;
 final String[] labels={"Off","RNNoise","DPDFNet2","DPDFNet8","GTCRN","DeepFilterNet3","Restoration"};
 final String[] styles={"Off","Balanced","Clear"};
 int model,style;
 boolean alien;
 void select(){
  selected=model+7*style+(alien?21:0);
  owner.getSharedPreferences("sound",0).edit().putInt("stack",selected).apply();
  describe();
 }
 Spinner picker(String[] entries,int initial,boolean denoiser){
  Spinner box=new Spinner(owner);
  ArrayAdapter<String> adapter=new ArrayAdapter<>(owner,android.R.layout.simple_spinner_item,entries);
  adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
  box.setAdapter(adapter);box.setSelection(initial);panel.addView(box,-1,owner.dp(52));
  box.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   public void onItemSelected(AdapterView<?> parent,android.view.View view,int pos,long id){
    if(denoiser)model=pos;else style=pos;
    select();
   }
   public void onNothingSelected(AdapterView<?> parent){}
  });
  return box;
 }
 void updateMode(int mode){
  boolean ready=mode==AudioManager.MODE_NORMAL;
  if(!ready && playing)stop();
  play.setEnabled(ready);
  play.setText(ready?"Play sample":"Preview available after call");
  for(int j=0;j<2;j++){
   readings[j].setVisibility(ready?0:8);
   meters[j].setVisibility(ready?0:8);
  }
  describe();
 }
 void describe(){
  note.setText("Denoiser · "+labels[model]+"   /   Voice · "+styles[style]+(alien?"   /   Alien":"")+
    (play.isEnabled()?"\nSwitch while playing.":"\nSample only. Caller audio is unchanged."));
 }
 volatile int selected;
 final AtomicInteger generation=new AtomicInteger();
 boolean playing;
 Demo(Main a){
  owner=a;
  LinearLayout outer=a.page; panel=new LinearLayout(a);panel.setOrientation(1);outer.addView(panel,-1,-2);a.page=panel;
  a.line("SAMPLE FILTERS    /    PREVIEW ONLY",13,a.accent);
  play=new Button(a);play.setText("Play sample");a.page.addView(play);
  for(int j=0;j<2;j++){
   readings[j]=a.line("",14,a.pale);
   meters[j]=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);meters[j].setMax(60);
   meters[j].setProgressTintList(android.content.res.ColorStateList.valueOf(j==0?0xff89baff:a.accent));
   panel.addView(meters[j],-1,a.dp(10));level(j,-60);
  }
  android.content.SharedPreferences prefs=a.getSharedPreferences("sound",0);
  int old=prefs.getInt("sampleChoice",1);
  int stack=prefs.getInt("stack",new int[]{0,8,2,3,4,5,6,1,15,22}[old]);
  model=stack%7;style=(stack/7)%3;alien=stack>=21;
  a.line("Denoiser",16,a.accent);picker(labels,model,true);
  a.line("Voice enhancer",16,a.accent);picker(styles,style,false);
  Switch pitch=new Switch(a);pitch.setText("Alien · double pitch");pitch.setChecked(alien);
  panel.addView(pitch,-1,a.dp(48));
  pitch.setOnCheckedChangeListener((v,on)->{alien=on;select();});
  note=a.line("",14,a.accent);note.setMinHeight(a.dp(64));select();
  a.line("Demo only. Model outputs were prepared offline from the same Open Speech Repository sample. These controls are independent of call EQ.",14,a.pale);
  a.page=outer;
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
  generation.incrementAndGet();level(0,-60);level(1,-60);playing=false;play.setText("Play sample");owner.toggle.setEnabled(true);
 }
 void stream(int token){
  AudioTrack track=null;
  try{
   short[][] clips=Comparison.stack(Comparison.load(name->owner.getAssets().open(name)));
   if(token!=generation.get())return;
   track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
    .setAudioFormat(new AudioFormat.Builder().setSampleRate(Comparison.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
    .setBufferSizeInBytes(Math.max(1280,AudioTrack.getMinBufferSize(Comparison.RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT))).build();
   int pos=0,prev=selected;
   short[] frame=new short[Comparison.FRAME];track.play();
   while(token==generation.get()){
    int next=selected;
    Comparison.mix(frame,clips[prev],clips[next],pos);
    int written=0;
    while(written<frame.length && token==generation.get()){
     int count=track.write(frame,written,frame.length-written);
     if(count<=0)throw new IOException();written+=count;
    }
    if(pos%(Comparison.FRAME*3)==0){
     int input=Comparison.db(clips[0],pos,frame.length),output=Comparison.db(frame,0,frame.length);
     owner.runOnUiThread(()->{if(generation.get()==token){level(0,input);level(1,output);}});
    }
    prev=next;pos=(pos+frame.length)%Comparison.LENGTH;
   }
  }catch(Exception error){
   owner.runOnUiThread(()->{if(token==generation.get()){stop();note.setText("Playback unavailable. "+error.getClass().getSimpleName());}});
  }finally{if(track!=null)track.release();}
 }
}
