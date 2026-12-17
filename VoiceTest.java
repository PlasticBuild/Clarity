package com.plasticbuild.clarityprobe;
import java.nio.*;
import java.nio.file.*;
class VoiceTest{
 public static void main(String[] args)throws Exception{
  byte[] data=Files.readAllBytes(Paths.get("assets/rnnoise.pcm"));
  short[] x=new short[data.length/2];
  ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(x);
  for(boolean b:new boolean[]{false,true}){
   short[] y=Voice.enhance(x,b);
   assert y.length==84000;
   double a=0,c=0;
   for(int i=0;i<x.length;i++){
    assert Math.abs(y[i])<=29000;
    a+=x[i]*x[i];c+=y[i]*y[i];
   }
   assert Math.abs(10*Math.log10(c/a))<.1;
   for(short sample:Voice.enhance(new short[8000],b))assert sample==0;
   ByteBuffer out=ByteBuffer.allocate(data.length).order(ByteOrder.LITTLE_ENDIAN);
   out.asShortBuffer().put(y);Files.write(Paths.get(b?"balanced.pcm":"clear.pcm"),out.array());
  }
 }
}
