package com.plasticbuild.clarityprobe;
import android.os.*;
import java.io.*;

// Shizuku user service. No commands or arguments are accepted from the client.
public final class ScanService extends Binder {
 public ScanService(){}
 @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
  if(code==16777115){System.exit(0);return true;}
  if(code!=FIRST_CALL_TRANSACTION)return super.onTransact(code,data,reply,flags);
  data.enforceInterface("com.plasticbuild.clarityprobe.ScanService");
  VoiceSessions sessions=new VoiceSessions();
  int result=-1;
  java.lang.Process p=null;
  try{
   p=new ProcessBuilder("/system/bin/dumpsys","-t","4","audio").redirectErrorStream(true).start();
   boolean denied=false;
   try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()))){
    String s;
    while((s=in.readLine())!=null){
     if(s.contains("Permission Denial")||s.contains("DUMP TIMEOUT"))denied=true;
     sessions.add(s);
    }
   }
   if(p.waitFor()==0&&!denied)result=sessions.result();
  }catch(Exception ignored){}finally{if(p!=null)p.destroy();}
  reply.writeNoException();reply.writeInt(result);return true;
 }
}
