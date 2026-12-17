package com.plasticbuild.clarityprobe;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import android.widget.Toast;
import java.net.*;
import org.json.*;
import java.io.*;
public class Updates extends JobService {
 static final String REPO="PlasticBuild/Clarity";
 static final String PAGE="https://github.com/"+REPO+"/releases/latest";
 static final int ID=407;
 static boolean newer(String candidate,String current){
  if(!candidate.matches("v?[0-9]{1,8}([.][0-9]{1,8}){1,2}"))return false;
  String[] a=candidate.replace("v","").split("[.]"), b=current.split("[.]");
  for(int i=0;i<3;i++){
   int x=i<a.length?Integer.parseInt(a[i]):0,y=i<b.length?Integer.parseInt(b[i]):0;
   if(x!=y)return x>y;
  }
  return false;
 }
 static String latest(Context c)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL("https://api.github.com/repos/"+REPO+"/releases/latest").openConnection();
  h.setConnectTimeout(8000);h.setReadTimeout(8000);h.setRequestProperty("User-Agent","Clarity-Android");
  try(BufferedReader reader=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"))){
   StringBuilder data=new StringBuilder();String line;
   while((line=reader.readLine())!=null){data.append(line);if(data.length()>2000000)throw new IOException();}
   JSONObject release=new JSONObject(data.toString());
   String tag=release.getString("tag_name");
   if(!newer(tag,c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName))return null;
   JSONArray files=release.getJSONArray("assets");
   for(int i=0;i<files.length();i++)if(files.getJSONObject(i).getString("name").endsWith(".apk"))return tag;
   return null;
  }finally{h.disconnect();}
 }
 static Intent page(){return new Intent(Intent.ACTION_VIEW,Uri.parse(PAGE));}
 static void check(Activity a,boolean manual){
  if(manual)Toast.makeText(a,"Checking GitHub…",0).show();
  new Thread(()->{
   try{
    String tag=latest(a);
    a.runOnUiThread(()->{
     if(a.isFinishing()||a.isDestroyed())return;
     if(tag!=null)new AlertDialog.Builder(a).setTitle("Clarity "+tag+" available")
      .setMessage("Open GitHub to download the new APK and approve installation?")
      .setPositiveButton("View update",(d,w)->a.startActivity(page())).setNegativeButton("Later",null).show();
     else if(manual)Toast.makeText(a,"No newer stable APK found",0).show();
    });
   }catch(Exception e){if(manual)a.runOnUiThread(()->Toast.makeText(a,"GitHub release unavailable. Try again later.",1).show());}
  }).start();
 }
 static void schedule(Context c){
  JobScheduler js=c.getSystemService(JobScheduler.class);
  if(js.getPendingJob(ID)==null)js.schedule(new JobInfo.Builder(ID,new ComponentName(c,Updates.class))
   .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(86400000L).setPersisted(true).build());
 }
 volatile Thread worker;
 public boolean onStartJob(JobParameters p){
  worker=new Thread(()->{
   try{
    String tag=latest(this);
    if(tag!=null && worker==Thread.currentThread()){
     NotificationManager n=getSystemService(NotificationManager.class);
     n.createNotificationChannel(new NotificationChannel("updates","Clarity updates",3));
     n.notify(ID,new Notification.Builder(this,"updates").setSmallIcon(android.R.drawable.stat_sys_download_done)
      .setContentTitle("Clarity "+tag+" available").setContentText("Tap to review the APK on GitHub")
      .setOnlyAlertOnce(true).setAutoCancel(true).setContentIntent(PendingIntent.getActivity(this,ID,page(),PendingIntent.FLAG_IMMUTABLE)).build());
    }
   }catch(Exception ignored){}finally{if(worker==Thread.currentThread())jobFinished(p,false);}
  });worker.start();return true;
 }
 public boolean onStopJob(JobParameters p){worker=null;return false;}
}
