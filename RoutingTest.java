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
  System.out.println("Routing and curve tests passed");
 }
}
