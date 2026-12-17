package com.plasticbuild.clarityprobe;
import java.util.regex.*;
final class VoiceSessions {
 static final Pattern live=Pattern.compile("\\bstate[:=]\\s*started\\b",2);
 static final Pattern voice=Pattern.compile("\\bUSAGE_VOICE_COMMUNICATION\\b",2);
 static final Pattern sid=Pattern.compile("\\bsessionId[:=]\\s*([0-9]+)\\b",2);
 int id=0; boolean seen;
 void add(String line){
  if(!line.trim().startsWith("AudioPlaybackConfiguration "))return;
  seen=true;
  if(!live.matcher(line).find()||!voice.matcher(line).find())return;
  Matcher m=sid.matcher(line);
  if(!m.find())return;
  try{int value=Integer.parseInt(m.group(1));if(value>0)id=(id==0||id==value)?value:-2;}catch(NumberFormatException ignored){}
 }
 int result(){return seen?id:-3;}
}
