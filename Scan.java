package com.plasticbuild.clarityprobe;
import android.content.*;
import android.os.*;
import android.widget.*;
import rikka.shizuku.Shizuku;
final class Scan {
 final Main a;
 final TextView message;
 final Button button;
 Request manual;
 boolean closed,visible;


 final Shizuku.OnRequestPermissionResultListener approval=(code,grant)->{
  if(code==91&&!closed){if(grant==0)run();else messageDenied();}
 };
 void messageDenied(){message.setText("Shizuku access denied. Shared EQ only.");}
 Scan(Main owner){
  a=owner;
  message=a.line("Authorize Shizuku once for automatic voice scans with Background calls.",15,a.accent);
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
  if(closed)return;
  int requestedMode=a.audio.getMode();
  if(!Main.call(requestedMode)){message.setText("Authorized. Enable Background calls for automatic scans.");return;}
  if(Main.armed && Monitor.instance!=null){
   message.setText("Automatic scan requested. See Last detection for the result.");
   Monitor.instance.rescan();return;
  }
  message.setText("Reading playback session metadata…");
  manual=new Request(a,id->{
   manual=null;
   if(!visible||Main.armed||Main.probing||a.audio.getMode()!=requestedMode)return;
   a.setTarget(id>0?id:0);
   message.setText(describe(id));
  });
  manual.start();
 }
 void release(){if(manual!=null)manual.cancel();manual=null;}
 static String describe(int id){
  if(id>0)return "Voice session "+id+" found";
  switch(id){
   case -5:return "Authorize Shizuku in Clarity";
   case -4:return "Shizuku offline";
   case -3:return "No readable playback entries";
   case -2:return "Multiple voice sessions";
   case 0:return "No active voice session exposed";
   default:return "Scan failed or timed out";
  }
 }
 // Main thread owns requests. A late Binder reply cannot retarget a later call.
 static final class Request implements ServiceConnection {
  static Request active;
  final Handler handler=new Handler(Looper.getMainLooper());
  final Shizuku.UserServiceArgs args;
  final java.util.function.IntConsumer done;
  boolean bound;
  Request(Context c,java.util.function.IntConsumer callback){
   done=callback;
   args=new Shizuku.UserServiceArgs(new ComponentName(c,ScanService.class)).daemon(false).processNameSuffix("voice_scan").version(13);
  }
  void start(){
   if(active!=null)active.cancel();
   active=this;
   try{
    if(!Shizuku.pingBinder()){finish(-4);return;}
    if(Shizuku.checkSelfPermission()!=0){finish(-5);return;}
    handler.postDelayed(()->finish(-1),8500);
    bound=true;
    Shizuku.bindUserService(args,this);
   }catch(RuntimeException failure){finish(-1);}
  }
  void cancel(){
   if(active!=this)return;
   active=null;handler.removeCallbacksAndMessages(null);
   if(bound)try{Shizuku.unbindUserService(args,this,true);}catch(RuntimeException ignored){}
  }
  void finish(int id){
   if(active!=this)return;
   cancel();done.accept(id);
  }
  public void onServiceDisconnected(ComponentName n){handler.post(()->finish(-1));}
  public void onServiceConnected(ComponentName n,IBinder binder){
   if(active!=this)return;
  new Thread(()->{
   Parcel in=Parcel.obtain(),out=Parcel.obtain();int id=-1;
   try{
    in.writeInterfaceToken("com.plasticbuild.clarityprobe.ScanService");
    if(binder.transact(IBinder.FIRST_CALL_TRANSACTION,in,out,0)){out.readException();id=out.readInt();}
   }catch(Exception ignored){}finally{in.recycle();out.recycle();}
   int result=id;handler.post(()->finish(result));
  },"ClarityScan").start();
 }
 }
 void close(){closed=true;release();Shizuku.removeRequestPermissionResultListener(approval);}
}
