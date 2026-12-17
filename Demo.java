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
 final String[] labels=Comparison.names;
 final Button[] buttons=new Button[labels.length];
 void select(int id){
  selected=id;
  owner.getSharedPreferences("sound",0).edit().putInt("sampleChoice",id).apply();
  for(int i=0;i<labels.length;i++){
   buttons[i].setTextColor(i==id?0xff0c1827:0xffe5f1fc);
   android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
   shape.setColor(i==id?owner.accent:0xff1b3248);shape.setCornerRadius(owner.dp(11));
   buttons[i].setBackground(shape);
  }
  describe();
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
  int id=selected;
  if(!play.isEnabled()){note.setText(labels[id]+" selected for the next sample. Caller audio is unchanged.");return;}
  note.setText(labels[id]+"  ·  "+(id==9?"Alien doubles the pitch of the RNNoise sample. Demo only.":id==6?"Experimental DPDFNet8 with synthesized upper harmonics.":id==0?"Muffled reference with simulated static.":"Level-matched comparison. Switch while playing."));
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
  LinearLayout row=null;
  int[] order={0,9,1,3,2,4,5,6,7,8};
  for(int index=0;index<order.length;index++){
   int i=order[index];
   if(index%2==0){row=new LinearLayout(a);a.page.addView(row,-1,-2);}
   final int id=i;
   Button b=buttons[i]=new Button(a);b.setText(labels[i]);b.setTextSize(14);b.setAllCaps(false);
   b.setPadding(a.dp(3),0,a.dp(3),0);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,a.dp(50),1);
   lp.setMargins(a.dp(3),a.dp(3),a.dp(3),a.dp(3));
   row.addView(b,lp);b.setOnClickListener(v->select(id));
  }
  note=a.line("",14,a.accent);note.setMinHeight(a.dp(64));select(a.getSharedPreferences("sound",0).getInt("sampleChoice",9));
  a.line("Demo only. Model outputs were prepared offline from the same Open Speech Repository sample. These buttons do not affect calls.",14,a.pale);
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
   short[][] clips=Comparison.load(name->owner.getAssets().open(name));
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
