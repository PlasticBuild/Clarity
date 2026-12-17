package com.plasticbuild.clarityprobe;
import android.app.*;
import android.content.Intent;
import android.media.AudioManager;
import android.os.IBinder;

public class Monitor extends Service implements AudioManager.OnModeChangedListener {
 AudioManager audio;
 int previous=-1;
 boolean registered;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null && "stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(registered)return START_STICKY;
  try{
   NotificationManager n=getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel("monitor","Background calls",NotificationManager.IMPORTANCE_LOW));
   PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
   PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Monitor.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
   startForeground(12,new Notification.Builder(this,"monitor")
    .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off).setContentTitle("Clarity • Call processing on")
    .setContentText("Listening for call mode changes").setContentIntent(open)
    .setOngoing(true).addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build());
   audio=getSystemService(AudioManager.class);
   audio.addOnModeChangedListener(getMainExecutor(),this);
   registered=true; Main.armed=true;
   onModeChanged(audio.getMode());
   return START_STICKY;
  }catch(RuntimeException failure){Main.result=failure.toString();stopSelf();return START_NOT_STICKY;}
 }
 public void onModeChanged(int mode){
  if(!registered || !Main.armed || previous==mode)return;
  if(previous!=-1 || Main.eq!=null)Main.stopTest("A   ·   Original audio");
  previous=mode;
  if(Main.call(mode))Main.startTest(this,mode);
 }
 public void onDestroy(){
  Main.armed=false;
  Main.stopTest("A   ·   Original audio");
  if(registered){registered=false;audio.removeOnModeChangedListener(this);}
  super.onDestroy();
 }
}
