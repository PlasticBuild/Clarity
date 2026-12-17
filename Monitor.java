package com.plasticbuild.clarityprobe;
import android.app.*;
import android.content.Intent;
import android.media.AudioManager;
import android.os.IBinder;

public class Monitor extends Service implements AudioManager.OnModeChangedListener {
 AudioManager audio;
 int previous=-1;
 boolean registered;
 final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
 static Monitor instance;
 boolean sharedOnly;
 Scan.Request pending;
 final AudioManager.OnCommunicationDeviceChangedListener routeListener=d->{
  if(registered && Main.call(previous))schedule();
 };
 void cancel(){
  handler.removeCallbacksAndMessages(null);
  if(pending!=null)pending.cancel();
  pending=null;
 }
 boolean ready(){
  return registered && Main.armed && !Main.paused && !Main.probing &&
    Main.call(previous) && audio.getMode()==previous;
 }
 void shared(){cancel();sharedOnly=true;}
 void rescan(){
  if(Main.probing)return;
  sharedOnly=false;Main.paused=false;schedule();
 }
 void schedule(){
  cancel();
  if(!ready())return;
  Main.stopTest("Waiting for call output");Main.session=0;
  if(!Main.effects(this)){Main.report(this,previous,"Both effects off");Main.labelText="Original audio";return;}
  if(sharedOnly){apply(0,"Shared output selected");return;}
  Main.report(this,previous,"Waiting for voice session…");
  handler.postDelayed(()->scan(true),400);
 }
 void scan(boolean first){
  if(!ready()||!Main.effects(this))return;
  pending=new Scan.Request(this,id->{
   pending=null;
   if(!ready()||!Main.effects(this))return;
   apply(id,Scan.describe(id));
   if(first && id!=-5 && (Main.session==0 || Main.eq==null))
    handler.postDelayed(()->scan(false),1800);
  });
  pending.start();
 }
 void apply(int id,String note){
  Main.stopTest("Original audio");
  Main.session=Math.max(0,id);
  Main.startTest(this,previous);
  if(Main.eq==null && Main.session>0){
   note+=" · voice EQ rejected";
   Main.session=0;Main.startTest(this,previous);
  }
  Main.report(this,previous,note+"\n"+(Main.eq==null?"Rejected · "+Main.result:Main.routeName()+" accepted · audible change unverified"));
 }
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null && "stop".equals(i.getAction())){getSharedPreferences("sound",0).edit().putBoolean("watch",false).apply();stopSelf();return START_NOT_STICKY;}
  if(registered)return START_STICKY;
  try{
   NotificationManager n=getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel("monitor","Background calls",NotificationManager.IMPORTANCE_LOW));
   PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
   PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Monitor.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
   startForeground(12,new Notification.Builder(this,"monitor")
    .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off).setContentTitle("Clarity • Call monitor")
    .setContentText("Listening for call mode changes").setContentIntent(open)
    .setOngoing(true).addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build());
   audio=getSystemService(AudioManager.class);
   audio.addOnModeChangedListener(getMainExecutor(),this);
   instance=this; registered=true; Main.armed=true;
   audio.addOnCommunicationDeviceChangedListener(getMainExecutor(),routeListener);
   getSharedPreferences("sound",0).edit().putBoolean("watch",true).apply();
   onModeChanged(audio.getMode());
   return START_STICKY;
  }catch(RuntimeException failure){Main.result=failure.toString();stopSelf();return START_NOT_STICKY;}
 }
 public void onModeChanged(int mode){
  if(!registered || !Main.armed || previous==mode)return;
  if(previous!=-1 || Main.eq!=null)Main.stopTest("A   ·   Original audio");
  cancel();Main.session=0;previous=mode;Main.paused=false;sharedOnly=false;
  if(Main.call(mode))schedule();
 }
 public void onDestroy(){
  cancel();instance=null;Main.armed=false; Main.session=0;
  Main.stopTest("A   ·   Original audio");
  if(registered){registered=false;audio.removeOnModeChangedListener(this);audio.removeOnCommunicationDeviceChangedListener(routeListener);}
  super.onDestroy();
 }
}
