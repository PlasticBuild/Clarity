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
 Scan scan; static int session; TextView target;
 static String routeName(){return session>0?"Voice session "+session:"Shared output · session 0";}
 void setTarget(int id){
  boolean running=eq!=null && !probing;
  stopTest("Original audio");session=id;
  if(running)startTest();
 }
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
  line("PLASTICBUILD    /    SHIZUKU EQ   0.9.2",12,accent);
  line("Clarity",36,-1);mode=line("",17,pale);


  scan=new Scan(this);
  target=line(routeName(),17,0xffffc782);
  Button shared=new Button(this);shared.setText("Use shared EQ");page.addView(shared);
  shared.setOnClickListener(v->{scan.release();if(Monitor.instance!=null)Monitor.instance.shared();setTarget(0);scan.message.setText("Shared output selected. Calls may bypass it.");});
  status=line("Original audio",18,accent);
  info=line("Ready",14,pale);info.setTextIsSelectable(true);
  Button test=new Button(this);test.setText("Test call EQ · two pulses");page.addView(test);
  test.setOnClickListener(v->probe());
  line("During a call, tap once while the caller speaks. Listen for two one-second dips with normal speech between them. Keep volume unchanged.",14,pale);

  line("CALL DIAGNOSTICS",13,accent);

  SharedPreferences settings=getSharedPreferences("sound",0);
  line("Caller level unavailable  ·  No audio samples",16,0xffffc782);
  line("Android reports the call mode and output. The shared EQ can be tested by ear. Alien and the meters work only in the sample player.",14,pale);
  auto=new Switch(this);auto.setText("Background calls");auto.setTextSize(17);auto.setMinimumHeight(dp(56));page.addView(auto);
  auto.setOnCheckedChangeListener((v,on)->{
   if(syncing)return;
   if(on){
    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
     requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},42);
    else arm();
   }else {settings.edit().putBoolean("watch",false).apply();armed=false;stopService(new android.content.Intent(this,Monitor.class));stopTest("A   ·   Original audio");}
  });
  line("Automatically scan and apply saved EQ on calls and output changes. Falls back to shared EQ. After reboot start Shizuku and open Clarity once.",15,pale);
  line("LIVE CALL EFFECTS",13,accent);
  Switch noise=new Switch(this),voice=new Switch(this);
  noise.setText("Denoiser · rumble and hiss EQ");voice.setText("Voice enhancer");
  for(Switch sw:new Switch[]{noise,voice}){sw.setTextSize(17);sw.setMinimumHeight(dp(52));}
  noise.setChecked(settings.getBoolean("reduce",false));
  voice.setChecked(settings.getBoolean("enhance",true));
  page.addView(noise);
  line("Cuts low and high frequencies. Cannot remove noise mixed with speech. Neural filters are available in the sample player.",14,pale);
  page.addView(voice);
  line("Use either switch or both. With denoising, full-range boost uses EQ bands. Both off restores original audio.",14,pale);
  LinearLayout presets=new LinearLayout(this);presets.setOrientation(1);
  LinearLayout root=page;root.addView(presets);page=presets;
  presets.setVisibility(voice.isChecked()?View.VISIBLE:View.GONE);
  noise.setOnCheckedChangeListener((v,on)->{settings.edit().putBoolean("reduce",on).apply();refreshEffect();});
  voice.setOnCheckedChangeListener((v,on)->{
   settings.edit().putBoolean("enhance",on).apply();
   presets.setVisibility(on?View.VISIBLE:View.GONE);refreshEffect();
  });
  line("VOICE PRESETS",13,accent);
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
  LinearLayout custom=new LinearLayout(this);custom.setOrientation(1);page.addView(custom);
  custom.setVisibility(choices.getCheckedRadioButtonId()==103?View.VISIBLE:View.GONE);
  TextView help=new TextView(this);help.setText("10 control points · mapped to Android’s available bands. Release a slider to apply.");custom.addView(help);
  for(int i=0;i<Curve.HZ.length;i++){
   final int index=i;
   TextView t=new TextView(this);custom.addView(t);
   SeekBar bar=new SeekBar(this);bar.setMax(12);bar.setProgress(6+settings.getInt("band"+i,Curve.DEFAULT[i]));
   custom.addView(bar,-1,dp(40));String label=Curve.HZ[i]+" Hz    ";
   t.setText(label+(bar.getProgress()-6)+" dB");
   bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar b,int value,boolean user){t.setText(label+(value-6)+" dB");}
    public void onStartTrackingTouch(SeekBar b){}
    public void onStopTrackingTouch(SeekBar b){settings.edit().putInt("band"+index,b.getProgress()-6).apply();refreshEffect();}
   });
  }
  amount.setVisibility(custom.getVisibility()==0?View.GONE:View.VISIBLE);slider.setVisibility(amount.getVisibility());
  choices.setOnCheckedChangeListener((group,id)->{
   custom.setVisibility(id==103?View.VISIBLE:View.GONE);
   amount.setVisibility(id==103?View.GONE:View.VISIBLE);slider.setVisibility(amount.getVisibility());
   settings.edit().putInt("engine",id-100).apply();refreshEffect();
  });
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar bar,int value,boolean user){amount.setText("Target boost   +"+(value+1)+" dB");}
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){settings.edit().putInt("steps",bar.getProgress()).apply();refreshEffect();}
  });
  page=root;
  toggle=new Button(this); toggle.setText("Apply selected effect"); toggle.setAllCaps(false);
  GradientDrawable shape=new GradientDrawable();shape.setColor(accent);shape.setCornerRadius(dp(15));toggle.setBackground(shape);toggle.setTextColor(0xff0c1827);
  page.addView(toggle,-1,dp(58));
  toggle.setOnClickListener(v->{if(eq==null){paused=false;startTest();}else{paused=true;stopTest("Original audio");}});
  line("Speech EQ lifts voice frequencies. Loudness boosts the whole signal, including noise. Device support varies. Shared effects may also change other audio.",15,pale);
  line("RNNoise and DeepFilterNet need audio samples that Android restricts on cellular calls. No microphone access.",14,accent);


  demo=new Demo(this);
  Button update=new Button(this);update.setText("Check for updates");page.addView(update);update.setOnClickListener(v->Updates.check(this,true));
  Updates.schedule(this);Updates.check(this,false);
  if(settings.getBoolean("watch",false) && !armed)arm();
 }
 static final String[] names={"Equalizer  ·  Speech clarity","Equalizer  ·  Warm voice","Loudness Enhancer  ·  Full range","Custom · 10-band EQ"};
 void refreshEffect(){
  paused=false;
  if(!effects(this)){stopTest("Original audio");result="Both effects off";return;}
  if(armed && call(audio.getMode()) && Monitor.instance!=null && eq==null){Monitor.instance.schedule();return;}
  if(eq!=null || (armed && call(audio.getMode()))){
   stopTest("Original audio");startTest();
  }
 }
 static boolean call(int m){return m==2||m==3||m==5||m==6;}
 static String modeName(int m){
  switch(m){case 2:return "Phone call";case 3:return "Voice chat";case 5:return "Redirected call";case 6:return "Redirected chat";case 0:return "Normal audio";default:return "Mode "+m;}
 }
 static void report(Context c,int m,String message){
  String device="Unknown output";
  try{
   AudioDeviceInfo d=c.getSystemService(AudioManager.class).getCommunicationDevice();
   if(d!=null)device=route(d.getType());
  }catch(RuntimeException ignored){}
  c.getSharedPreferences("sound",0).edit().putString("last","Last detection · "+modeName(m)+" / "+device+"\n"+message).apply();
 }
 static Runnable restore;
 static boolean probing,paused;
 static void pulse(Equalizer e,Equalizer.Settings dip){
  if(!probing||eq!=e)return;
  try{
   if(!e.hasControl())throw new IllegalStateException();
   if(dip==null){e.setProperties(original);e.setEnabled(enabled);labelText="Reference level";}
   else{e.setProperties(dip);e.setEnabled(true);labelText="2 / 2   ·   EQ dip";}
  }catch(RuntimeException error){stopTest("Test interrupted");}
 }
 void probe(){
  int m=audio.getMode();
  if(!call(m)){Toast.makeText(this,"No call mode detected",0).show();return;}
  if(probing)return;
  boolean resume=eq!=null&&armed;
  Context ctx=getApplicationContext();
  stopTest("Original audio");probing=true;paused=true;
  try{
   Equalizer e=new Equalizer(0,session);eq=e;
   if(!e.hasControl())throw new IllegalStateException("EQ busy");
   enabled=e.getEnabled();original=e.getProperties();captured=true;
   int cuts=0;
   for(short i=0;i<original.numBands;i++){

    int base=enabled?original.bandLevels[i]:0;
    short cut=(short)Math.max(e.getBandLevelRange()[0],base-1500);
    e.setBandLevel(i,cut);
    if(e.getBandLevel(i)<base)cuts++;
   }
   if(cuts==0||e.setEnabled(true)!=0||!e.getEnabled())throw new IllegalStateException("EQ rejected");
   Equalizer.Settings lowered=e.getProperties();
   labelText="1 / 2   ·   EQ dip";Toast.makeText(this,"EQ accepted. Listen for two volume dips.",Toast.LENGTH_SHORT).show();result="EQ accepted. Caller audio unverified.";
   timer.postDelayed(()->pulse(e,null),1000);
   timer.postDelayed(()->pulse(e,lowered),2000);
   report(ctx,m,"Test accepted · "+cuts+" bands reduced. Audible change unverified.");
  }catch(RuntimeException error){
   stopTest("Test unavailable");Toast.makeText(this,"EQ unavailable",Toast.LENGTH_LONG).show();result=error.toString();report(ctx,m,"Test failed · "+result);
   if(resume){paused=false;startTest(ctx,m);}return;
  }
  restore=()->{
   stopTest("Original audio");
   if(resume&&armed&&ctx.getSystemService(AudioManager.class).getMode()==m){paused=false;startTest(ctx,m);}
  };
  timer.postDelayed(restore,3000);
 }
 Runnable watch=new Runnable(){public void run(){
  int m=audio.getMode();
  if(m!=last){
   demo.updateMode(m);
   if(!armed && last!=-1)session=0;
   if(!call(m))session=0;
   if(last!=-1){scan.release();scan.message.setText("Audio mode changed. See Last detection for automatic scans.");}
  }
  target.setText(routeName());

  if(m!=last && last!=-1 && !armed)stopTest("A   ·   Original audio");
  last=m;
  syncing=true;auto.setChecked(armed);syncing=false;
  status.setText(labelText);info.setText(result+"\n"+getSharedPreferences("sound",0).getString("last","No call detected yet"));toggle.setText(eq==null?"Apply selected effect":"A   •   Restore now");
  AudioDeviceInfo d=audio.getCommunicationDevice();
  mode.setText(modeName(m)+(call(m)&&d!=null?"  /  "+route(d.getType()):""));
  if(eq!=null&&!eq.hasControl())stopTest("Effect control lost");
  timer.postDelayed(this,350);
 }};
 static String route(int t){switch(t){case 1:return "Earpiece";case 2:return "Speaker";case 7:case 26:return "Bluetooth";case 3:case 4:case 22:return "Headset"; default:return "Device "+t;}}
 static Runnable end=()->stopTest("A   ·   Original audio");
 void startTest(){startTest(this,audio.getMode());}
 static boolean effects(Context c){
  SharedPreferences prefs=c.getSharedPreferences("sound",0);
  return prefs.getBoolean("enhance",true)||prefs.getBoolean("reduce",false);
 }
 static void startTest(Context context,int last){
  if(eq!=null)return;
  SharedPreferences prefs=context.getSharedPreferences("sound",0);
  boolean reduce=prefs.getBoolean("reduce",false),enhance=prefs.getBoolean("enhance",true);
  if(!reduce&&!enhance){result="Both effects off";labelText="Original audio";return;}
  int engine=prefs.getInt("engine",0),gain=100*(1+prefs.getInt("steps",1));
  captured=false;
  try{
   eq=engine==2&&!reduce?new LoudnessEnhancer(session):new Equalizer(0,session);
   if(!eq.hasControl())throw new IllegalStateException("Effect busy");
   enabled=eq.getEnabled();
   if(eq instanceof Equalizer){
    Equalizer e=(Equalizer)eq;
    original=e.getProperties();captured=true;
    int changes=0,maximum=e.getBandLevelRange()[1];
    int[] bands=Curve.DEFAULT.clone();
    for(int j=0;j<bands.length;j++)bands[j]=prefs.getInt("band"+j,bands[j]);
    for(short i=0;i<original.numBands;i++){
     int freq=e.getCenterFreq(i)/1000;
     int delta=Curve.delta(freq,reduce,enhance,engine,gain,bands);
     int target=Math.max(e.getBandLevelRange()[0],Math.min(maximum,(enabled?original.bandLevels[i]:0)+delta));
     if(target!=original.bandLevels[i])e.setBandLevel(i,(short)target);
     if(e.getBandLevel(i)!=(enabled?original.bandLevels[i]:0))changes++;
    }
    if(changes==0)throw new IllegalStateException("No adjustable speech bands");
   }else{
    LoudnessEnhancer l=(LoudnessEnhancer)eq;
    oldGain=Math.round(l.getTargetGain());captured=true;
    if(enabled && oldGain>=gain)throw new IllegalStateException("Existing boost already higher");
    l.setTargetGain(gain);
   }
   if(eq.setEnabled(true)!=0||!eq.getEnabled())throw new IllegalStateException("Effect rejected");
   result=(reduce?"Noise EQ"+(enhance?" + ":""):"")+(enhance?names[engine]+(engine==3?"":"   +"+gain/100+" dB requested"):"")+(eq instanceof Equalizer?" · "+original.numBands+" device bands":"");
   labelText=call(last)&&armed?"Effect accepted":"12-second preview";
   if(!armed || !call(last))timer.postDelayed(end,12000);
  }catch(RuntimeException e){stopTest("Effect unavailable");result=(routeName()+" · "+e.toString());}
 }
 static void stopTest(String label){
  if(restore!=null)timer.removeCallbacks(restore);restore=null;probing=false;
  timer.removeCallbacks(end);
  if(eq!=null){
   try{if(captured&&eq.hasControl()){
    if(!enabled)eq.setEnabled(false);
    if(eq instanceof Equalizer)((Equalizer)eq).setProperties(original);else ((LoudnessEnhancer)eq).setTargetGain(oldGain);if(enabled)eq.setEnabled(true);
   }}catch(RuntimeException e){label="Check system EQ settings";}
   finally{eq.release();eq=null;original=null;captured=false;}
  }
  labelText=label;
 }
 protected void onResume(){super.onResume();scan.visible=true;last=-1;watch.run();}
 protected void onDestroy(){scan.close();super.onDestroy();}
 protected void onPause(){scan.visible=false;scan.release();if(!armed)session=0;demo.stop();timer.removeCallbacks(watch);if(!armed || !call(audio.getMode()))stopTest("A   ·   Original audio");super.onPause();}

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
