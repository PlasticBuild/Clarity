package com.plasticbuild.clarityprobe;
final class RoutingTest {
 public static void main(String[] args){
  String voice="  AudioPlaybackConfiguration piid:88 deviceIds:[4] type:AudioTrack u/pid:1000/2000 state:started attr:AudioAttributes: usage=USAGE_VOICE_COMMUNICATION content=CONTENT_TYPE_SPEECH sessionId:471 mutedState:none";
  VoiceSessions v=new VoiceSessions();
  v.add("history: "+voice);assert v.result()==-3;
  for(String entry:new String[]{voice.replace("started","paused"),voice.replace("COMMUNICATION","COMMUNICATION_SIGNALLING"),voice.replace("VOICE_COMMUNICATION","MEDIA"),voice.replace("471","0"),voice.replace("471","-1"),voice.replace("471","9999999999999")}){
   v.add(entry);assert v.result()==0;
  }
  v.add(voice);v.add(voice);assert v.result()==471;
  v.add(voice.replace("471","482"));assert v.result()==-2;
  for(int i=0;i<10;i++)assert Curve.gain(Curve.HZ[i],Curve.DEFAULT)==100*Curve.DEFAULT[i];
  assert Curve.gain(1414,Curve.DEFAULT)==200;
  for(int engine=0;engine<4;engine++)for(int hz:Curve.HZ){
   assert Curve.delta(hz,false,false,engine,300,Curve.DEFAULT)==0;
   int noise=Curve.delta(hz,true,false,engine,300,Curve.DEFAULT);
   int enhancement=Curve.delta(hz,false,true,engine,300,Curve.DEFAULT);
   assert noise<=0 && (hz!=63 || noise==-800);
   assert Curve.delta(hz,true,true,engine,300,Curve.DEFAULT)==noise+enhancement;
  }
  System.out.println("Routing and curve tests passed");
 }
}
