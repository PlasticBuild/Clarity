package com.plasticbuild.clarityprobe;
import android.app.Activity;
import android.media.*;
import android.media.audiofx.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
public class Main extends Activity {
 Demo demo; AudioManager audio; static AudioEffect eq; static int oldGain; static boolean captured; static Equalizer.Settings original; static boolean enabled;
 static String result="Ready", labelText="A   ·   Original audio"; static boolean armed;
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
  line("PLASTICBUILD    /    CALL AUDIO   0.4",12,accent);
  line("Clarity",36,-1);mode=line("",17,pale);
  demo=new Demo(this);
  line("LIVE AUDIO",13,accent);
  status=line("A   ·   Original audio",22,accent);
  SharedPreferences settings=getSharedPreferences("sound",0);
  line("PROCESSING ENGINE",13,accent);
  RadioGroup choices=new RadioGroup(this);
  page.addView(choices);
  for(int i=0;i<names.length;i++){
   RadioButton option=new RadioButton(this);option.setId(100+i);
   option.setText(names[i]);option.setTextSize(16);option.setMinimumHeight(dp(46));choices.addView(option);
  }
  choices.check(100+settings.getInt("engine",0));
  TextView amount=line("",15,pale);
  SeekBar slider=new SeekBar(this);slider.setMax(3);slider.setProgress(settings.getInt("steps",1));
  page.addView(slider,-1,dp(48));
  amount.setText("Target boost   +"+(slider.getProgress()+1)+" dB");
  choices.setOnCheckedChangeListener((group,id)->{
   settings.edit().putInt("engine",id-100).apply();refreshEffect();
  });
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar bar,int value,boolean user){amount.setText("Target boost   +"+(value+1)+" dB");}
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){settings.edit().putInt("steps",bar.getProgress()).apply();refreshEffect();}
  });
  toggle=new Button(this); toggle.setText("Apply selected effect"); toggle.setAllCaps(false);
  GradientDrawable shape=new GradientDrawable();shape.setColor(accent);shape.setCornerRadius(dp(15));toggle.setBackground(shape);toggle.setTextColor(0xff0c1827);
  page.addView(toggle,-1,dp(58));
  toggle.setOnClickListener(v->{if(eq==null)startTest();else stopTest("A   ·   Original audio");});
  auto=new Switch(this);auto.setText("Background calls");auto.setTextSize(17);auto.setMinimumHeight(dp(56));page.addView(auto);
  auto.setOnCheckedChangeListener((v,on)->{
   if(syncing)return;
   if(on){
    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
     requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},42);
    else arm();
   }else {armed=false;stopService(new android.content.Intent(this,Monitor.class));stopTest("A   ·   Original audio");}
  });
  line("Applies during phone and voice-chat modes. Re-enable after reboot. Outside calls, preview for 12 seconds.",15,pale);
  info=line("Ready",14,pale);info.setTextIsSelectable(true);
  Button update=new Button(this);update.setText("Check for updates");page.addView(update);update.setOnClickListener(v->Updates.check(this,true));
  Updates.schedule(this);Updates.check(this,false);
  line("Speech EQ lifts voice frequencies. Loudness boosts the whole signal, including noise. Device support varies. Shared effects may also change other audio.",15,pale);
  line("RNNoise, DeepFilterNet and WebRTC need audio samples that Android restricts on cellular calls. No microphone access.",14,accent);
 }
 static final String[] names={"Equalizer  ·  Speech clarity","Equalizer  ·  Warm voice","Loudness Enhancer  ·  Full range"};
 void refreshEffect(){
  if(eq!=null || (armed && call(audio.getMode()))){
   stopTest("Original audio");startTest();
  }
 }
 static boolean call(int m){return m==2||m==3;}
 Runnable watch=new Runnable(){public void run(){
  int m=audio.getMode();
  if(m!=AudioManager.MODE_NORMAL && demo.playing)demo.stop();
  if(m!=last && last!=-1 && !armed)stopTest("A   ·   Original audio");
  last=m;
  syncing=true;auto.setChecked(armed);syncing=false;
  status.setText(labelText);info.setText(result);toggle.setText(eq==null?"Apply selected effect":"A   •   Restore now");
  AudioDeviceInfo d=audio.getCommunicationDevice();
  mode.setText((m==2?"Phone call":m==3?"Voice chat":m==0?"Normal audio":"Audio mode "+m)+(call(m)&&d!=null?"  /  "+route(d.getType()):""));
  if(eq!=null&&!eq.hasControl())stopTest("Effect control lost");
  timer.postDelayed(this,350);
 }};
 String route(int t){switch(t){case 1:return "Earpiece";case 2:return "Speaker";case 7:case 26:return "Bluetooth";case 3:case 4:case 22:return "Headset"; default:return "Device "+t;}}
 static Runnable end=()->stopTest("A   ·   Original audio");
 void startTest(){startTest(this,audio.getMode());}
 static void startTest(Context context,int last){
  if(eq!=null)return;
  SharedPreferences prefs=context.getSharedPreferences("sound",0);
  int engine=prefs.getInt("engine",0),gain=100*(1+prefs.getInt("steps",1));
  captured=false;
  try{
   eq=engine==2?new LoudnessEnhancer(0):new Equalizer(0,0);
   if(!eq.hasControl())throw new IllegalStateException("Effect busy");
   enabled=eq.getEnabled();
   if(eq instanceof Equalizer){
    Equalizer e=(Equalizer)eq;
    original=e.getProperties();captured=true;
    int changes=0,maximum=e.getBandLevelRange()[1];
    for(short i=0;i<original.numBands;i++){
     int freq=e.getCenterFreq(i)/1000;
     int target=level(engine,freq,enabled?original.bandLevels[i]:0,gain,maximum);
     if(target!=original.bandLevels[i])e.setBandLevel(i,(short)target);
     if(e.getBandLevel(i)>(enabled?original.bandLevels[i]:0))changes++;
    }
    if(changes==0)throw new IllegalStateException("No adjustable speech bands");
   }else{
    LoudnessEnhancer l=(LoudnessEnhancer)eq;
    oldGain=Math.round(l.getTargetGain());captured=true;
    if(enabled && oldGain>=gain)throw new IllegalStateException("Existing boost already higher");
    l.setTargetGain(gain);
   }
   if(eq.setEnabled(true)!=0||!eq.getEnabled())throw new IllegalStateException("Effect rejected");
   result=names[engine]+"   +"+gain/100+" dB requested";
   labelText=call(last)&&armed?"Call effect on":"12-second preview";
   if(!armed || !call(last))timer.postDelayed(end,12000);
  }catch(RuntimeException e){stopTest("Effect unavailable");result=("Session 0: "+e.toString());}
 }
 static int level(int profile,int hz,int base,int gain,int max){
  boolean speech=profile==0?hz>=750&&hz<=4800:hz>=200&&hz<=1500;
  return speech?Math.min(max,base+gain):base;
 }
 static void stopTest(String label){
  timer.removeCallbacks(end);
  if(eq!=null){
   try{if(captured&&eq.hasControl()){
    if(!enabled)eq.setEnabled(false);
    if(eq instanceof Equalizer)((Equalizer)eq).setProperties(original);else ((LoudnessEnhancer)eq).setTargetGain(oldGain);if(enabled)eq.setEnabled(true);
   }}catch(RuntimeException e){label="Check system EQ settings";}
   finally{eq.release();eq=null;original=null;}
  }
  labelText=label;
 }
 protected void onResume(){super.onResume();last=-1;watch.run();}
 protected void onPause(){demo.stop();timer.removeCallbacks(watch);if(!armed || !call(audio.getMode()))stopTest("A   ·   Original audio");super.onPause();}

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
