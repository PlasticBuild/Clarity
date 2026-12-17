package com.plasticbuild.clarityprobe;

import java.io.*;
import java.nio.*;

final class Comparison {
 static final String[] names={"Noisy call","RNNoise Balanced","DPDFNet2","DPDFNet8","GTCRN","DeepFilterNet3","Restoration","RNNoise Original","RNNoise Clear","WebRTC","SpeexDSP"};
 static final String[] files={"noisy","rnnoise","dpdfnet2","dpdfnet8","gtcrn_simple","deepfilter3","restore","rnnoise","rnnoise","webrtc","speex"};
 static final int RATE=16000, LENGTH=168000, FRAME=320;
 interface Source { InputStream open(String name)throws IOException; }

 // Interpolate legacy 8 kHz samples without shifting the original sample positions.
 static short[] interpolate(short[] x){
  short[] y=new short[2*x.length];
  for(int i=0;i<x.length;i++)y[2*i]=x[i];
  double[] mid=new double[x.length];
  for(int k=-11;k<=12;k++){
   double d=k-.5;
   double w=Math.sin(Math.PI*d)/(Math.PI*d)*(.54+.46*Math.cos(Math.PI*d/12));
   for(int i=Math.max(0,-k);i<x.length-Math.max(0,k);i++)mid[i]+=w*x[i+k];
  }
  for(int i=0;i<x.length;i++)y[2*i+1]=(short)Math.round(mid[i]);
  return y;
 }
 static short[][] load(Source src)throws IOException{
  short[][] clips=new short[names.length][];
  for(int i=0;i<names.length;i++){
   int n=(i>=2&&i<=6)?LENGTH:LENGTH/2;
   byte[] data=new byte[n*2];
   try(DataInputStream in=new DataInputStream(src.open(files[i]+".pcm"))){
    in.readFully(data);
    if(in.read()!=-1)throw new IOException("Wrong sample length");
   }
   short[] pcm=new short[n];
   ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
   if(i==1||i==8)pcm=Voice.enhance(pcm,i==1);
   clips[i]=n==LENGTH?pcm:interpolate(pcm);
  }
  // Match RMS over exactly the same active speech windows on all tracks.
  double[] energy=new double[names.length];
  for(int start=0;start<LENGTH;start+=800){
   double power=0;
   for(int j=start;j<start+800;j++)power+=(double)clips[0][j]*clips[0][j];
   if(power<800.0*750*750)continue;
   for(int i=0;i<clips.length;i++)
    for(int j=start;j<start+800;j++)energy[i]+=(double)clips[i][j]*clips[i][j];
  }
  for(int i=0;i<clips.length;i++){
   double scale=Math.sqrt(energy[7]/Math.max(1,energy[i]));
   for(int j=0;j<LENGTH;j++)
    clips[i][j]=(short)Math.round(Math.max(-32000,Math.min(32000,scale*clips[i][j])));
  }
  return clips;
 }
 static void mix(short[] out,short[] prev,short[] next,int pos){
  for(int i=0;i<FRAME;i++)out[i]=(short)((prev[pos+i]*(FRAME-1-i)+next[pos+i]*i)/(FRAME-1));
 }
}
