package com.plasticbuild.clarityprobe;
import android.content.*;
import android.os.*;
import android.widget.*;
import rikka.shizuku.Shizuku;
final class Scan implements ServiceConnection {
 final Main a;
 final TextView message;
 final Button button;
 final Shizuku.UserServiceArgs args;
 boolean pending,closed,visible;
 int generation,requestedMode;
 final Handler handler=new Handler(Looper.getMainLooper());
 final Shizuku.OnRequestPermissionResultListener approval=(code,grant)->{
  if(code==91&&!closed){if(grant==0)run();else messageDenied();}
 };
 void messageDenied(){message.setText("Shizuku access denied. Shared EQ only.");}
 Scan(Main owner){
  a=owner;
  args=new Shizuku.UserServiceArgs(new ComponentName(a,ScanService.class)).daemon(false).processNameSuffix("voice_scan").version(11);
  message=a.line("Shizuku optional · Scan during a connected call to find an active voice playback session.",15,a.accent);
  button=new Button(a);button.setText("Connect Shizuku / scan call");a.page.addView(button);
  button.setOnClickListener(v->connect());
  Shizuku.addRequestPermissionResultListener(approval);
 }
 void connect(){
  try{
   if(!Shizuku.pingBinder()){message.setText("Shizuku not connected. Start it, then reopen Clarity.");return;}
   if(Shizuku.checkSelfPermission()!=0){Shizuku.requestPermission(91);return;}
   run();
  }catch(RuntimeException ex){message.setText("Shizuku unavailable. Check authorization and retry.");}
 }
 void run(){
  if(closed||pending)return;
  requestedMode=a.audio.getMode();
  if(!Main.call(requestedMode)){message.setText("Shizuku authorized. Start a call and tap Scan again.");return;}
  pending=true;button.setEnabled(false);message.setText("Reading playback session metadata…");
  int token=++generation;
  handler.postDelayed(()->finish(token,-1),8500);
  try{Shizuku.bindUserService(args,this);}catch(RuntimeException failure){finish(token,-1);}
 }
 public void onServiceConnected(ComponentName n,IBinder binder){
  if(!pending||closed)return;
  int token=generation;
  new Thread(()->{
   Parcel in=Parcel.obtain(),out=Parcel.obtain();int id=-1;
   try{
    in.writeInterfaceToken("com.plasticbuild.clarityprobe.ScanService");
    if(binder.transact(IBinder.FIRST_CALL_TRANSACTION,in,out,0)){out.readException();id=out.readInt();}
   }catch(Exception ignored){}finally{in.recycle();out.recycle();}
   int result=id;handler.post(()->finish(token,result));
  },"ClarityScan").start();
 }
 public void onServiceDisconnected(ComponentName n){}
 void release(){
  if(!pending)return;
  pending=false;generation++;button.setEnabled(true);handler.removeCallbacksAndMessages(null);
  try{Shizuku.unbindUserService(args,this,true);}catch(RuntimeException ignored){}
 }
 void finish(int token,int id){
  if(!pending||closed||generation!=token)return;
  release();
  if(!visible||a.audio.getMode()!=requestedMode){message.setText("Call state changed. Scan again.");return;}
  a.setTarget(id>0?id:0);
  message.setText(id>0?"Voice session "+id+" found. Tap Test EQ to check by ear.":
   (id==-2?"Multiple voice sessions. No unique target.":id==-3?"No readable playback entries.":id==0?"No active voice session exposed.":"Scan failed or timed out.")+" Shared EQ only.");
 }
 void close(){closed=true;release();Shizuku.removeRequestPermissionResultListener(approval);}
}
