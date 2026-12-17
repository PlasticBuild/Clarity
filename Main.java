package com.plasticbuild.clarityprobe;
import android.app.Activity;
import android.media.*;
import android.media.audiofx.Equalizer;
import android.os.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
public class Main extends Activity {
 AudioManager audio; static Equalizer eq; static Equalizer.Settings original; static boolean enabled;
 static String result="Waiting for a test", labelText="A   ·   Original audio"; static boolean armed;
 static Handler timer=new Handler(Looper.getMainLooper());
 LinearLayout page; TextView mode,status,info; Button toggle; Switch auto; boolean syncing;
 int last=-1, accent=0xff66e4cb, pale=0xffbed0df;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView line(String s,int size,int color){
  TextView t=new TextView(this); t.setText(s);t.setTextSize(size);t.setTextColor(color);
  t.setPadding(0,dp(9),0,dp(9));page.addView(t);return t;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);audio=getSystemService(AudioManager.class);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff0c1827);
  scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
  page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(23),dp(20),dp(23),dp(25));scroll.addView(page);setContentView(scroll);
  line("PLASTICBUILD    /    AUDIO TEST   0.2",12,accent);
  line("Clarity",36,-1);mode=line("",17,pale);
  status=line("A   ·   Original audio",22,accent);
  toggle=new Button(this); toggle.setText("B   •   Muffle for 12 seconds"); toggle.setAllCaps(false);
  GradientDrawable shape=new GradientDrawable();shape.setColor(accent);shape.setCornerRadius(dp(15));toggle.setBackground(shape);toggle.setTextColor(0xff0c1827);
  page.addView(toggle,-1,dp(58));
  toggle.setOnClickListener(v->{if(eq==null)startTest();else stopTest("A   ·   Original audio");});
  auto=new Switch(this);auto.setText("Background call tests");auto.setTextSize(17);auto.setMinimumHeight(dp(56));page.addView(auto);
  auto.setOnCheckedChangeListener((v,on)->{
   if(syncing)return;
   if(on){
    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
     requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},42);
    else arm();
   }else {armed=false;stopService(new android.content.Intent(this,Monitor.class));stopTest("A   ·   Original audio");}
  });
  line("When enabled, each phone or voice-chat mode starts one 12-second test, even with Clarity closed. Stop from the notification. Re-enable after reboot.",15,pale);
  info=line("Waiting for a test",14,pale);info.setTextIsSelectable(true);
  Button update=new Button(this);update.setText("Check for updates");page.addView(update);update.setOnClickListener(v->Updates.check(this,true));
  Updates.schedule(this);Updates.check(this,false);
  line("What to listen for",20,-1);
  line("Play music first, then try a call. For manual tests keep Clarity visible. Tap B and listen for duller speech or softer cymbals. Tap A to compare. Keep the volume unchanged.",16,pale);
  line("This tests the shared equalizer. An accepted setting does not prove the call changed. Pause other audio and disable other EQ apps before testing calls.",15,pale);
  line("Call mode can include outgoing calls and voice apps. No microphone or network access.",14,accent);
 }
 static boolean call(int m){return m==2||m==3;}
 Runnable watch=new Runnable(){public void run(){
  int m=audio.getMode();
  if(m!=last && last!=-1 && !armed)stopTest("A   ·   Original audio");
  last=m;
  syncing=true;auto.setChecked(armed);syncing=false;
  status.setText(labelText);info.setText(result);toggle.setText(eq==null?"B   •   Muffle for 12 seconds":"A   •   Restore now");
  AudioDeviceInfo d=audio.getCommunicationDevice();
  mode.setText((m==2?"Phone call":m==3?"Voice chat":m==0?"Normal audio":"Audio mode "+m)+(call(m)&&d!=null?"  /  "+route(d.getType()):""));
  if(eq!=null&&!eq.hasControl())stopTest("EQ control lost");
  timer.postDelayed(this,350);
 }};
 String route(int t){switch(t){case 1:return "Earpiece";case 2:return "Speaker";case 7:case 26:return "Bluetooth";case 3:case 4:case 22:return "Headset"; default:return "Device "+t;}}
 static Runnable end=()->stopTest("A   ·   Original audio");
 void startTest(){startTest(audio.getMode());}
 static void startTest(int last){
  if(eq!=null)return;
  try{
   eq=new Equalizer(0,0);
   if(!eq.hasControl())throw new IllegalStateException("EQ busy");
   original=eq.getProperties();enabled=eq.getEnabled();
   short min=eq.getBandLevelRange()[0];int changes=0;
   for(short i=0;i<original.numBands;i++){
    if(eq.getCenterFreq(i)>=750000 && original.bandLevels[i]>min){
     eq.setBandLevel(i,min);if(eq.getBandLevel(i)<original.bandLevels[i])changes++;
    }
   }
   if(changes==0||eq.setEnabled(true)!=0||!eq.getEnabled())throw new IllegalStateException("No usable EQ change");
   result=(eq.getDescriptor().name+"  /  "+changes+" bands cut to "+min/100f+" dB\nMode "+last+"  ·  Shared output session 0");
   labelText="B   ·   EQ accepted";timer.postDelayed(end,12000);
  }catch(RuntimeException e){stopTest("EQ unavailable");result=("Session 0: "+e.toString());}
 }
 static void stopTest(String label){
  timer.removeCallbacks(end);
  if(eq!=null){
   try{if(original!=null&&eq.hasControl()){
    if(!enabled)eq.setEnabled(false);
    eq.setProperties(original);if(enabled)eq.setEnabled(true);
   }}catch(RuntimeException e){label="Check system EQ settings";}
   finally{eq.release();eq=null;original=null;}
  }
  labelText=label;
 }
 protected void onResume(){super.onResume();last=-1;watch.run();}
 protected void onPause(){timer.removeCallbacks(watch);if(!armed)stopTest("A   ·   Original audio");super.onPause();}

 void arm(){
  try{startForegroundService(new android.content.Intent(this,Monitor.class));}
  catch(RuntimeException ex){result=ex.toString();}
 }
 public void onRequestPermissionsResult(int id,String[] p,int[] grant){
  super.onRequestPermissionsResult(id,p,grant);
  if(id==42 && grant.length>0 && grant[0]==0)arm();
  else result="Allow notifications to enable background tests and the Stop control.";
 }
}
