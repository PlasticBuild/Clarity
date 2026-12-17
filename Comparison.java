package com.plasticbuild.clarityprobe;

import java.io.*;
import java.nio.*;

final class Comparison {
 static final String[] names={"Noisy call","RNNoise Balanced","DPDFNet2","DPDFNet8","GTCRN","DeepFilterNet3","Restoration","RNNoise Original","RNNoise Clear","Alien"};
 static final String[] files={"noisy","rnnoise","dpdfnet2","dpdfnet8","gtcrn_simple","deepfilter3","restore","rnnoise","rnnoise","rnnoise"};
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
  clips[9]=alien(clips[7]);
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
 // Precompute combinations off the UI thread so switching only needs a crossfade.
 static short[][] stack(short[][] tracks){
  short[][] result=new short[42][];
  for(int i=0;i<21;i++){
   int model=i%7,style=i/7;
   short[] dry=tracks[model==1?7:model];
   result[i]=style==0?dry:model==1?tracks[style==1?1:8]:presence(dry,style);
   result[i+21]=alien(result[i]);
  }
  return result;
 }
 // Peaking EQ centered at 2 kHz, with energy matching and peak headroom.
 static short[] presence(short[] x,int style){
  double a=Math.pow(10,(style==1?4:7)/40.0),w=2*Math.PI*2000/RATE;
  double alpha=Math.sin(w)/1.6,c=-2*Math.cos(w),den=1+alpha/a;
  double prev=0,older=0,input=0,output=0,peak=1;
  double[] y=new double[x.length];
  for(int i=0;i<x.length;i++){
   double v=((1+alpha*a)*x[i]+c*((i>0?x[i-1]:0)-prev)
     +(1-alpha*a)*(i>1?x[i-2]:0)-(1-alpha/a)*older)/den;
   older=prev;prev=y[i]=v;
   input+=(double)x[i]*x[i];output+=v*v;peak=Math.max(peak,Math.abs(v));
  }
  double scale=Math.min(31000/peak,Math.sqrt(input/Math.max(1,output)));
  short[] z=new short[x.length];
  for(int i=0;i<x.length;i++)z[i]=(short)Math.round(y[i]*scale);
  return z;
 }
 // Two overlapping 40 ms grains read at double speed. Keep the loop length fixed.
 static short[] alien(short[] x){
  short[] y=new short[x.length];
  final int hop=320;
  for(int i=0;i<x.length;i++){
   int k=i%hop;
   double w=.5-.5*Math.cos(Math.PI*k/hop);
   int early=i+k-hop,late=i+k;
   double v=(early<0?0:x[early])*(1-w)+(late>=x.length?0:x[late])*w;
   y[i]=(short)Math.round(v);
  }
  return y;
 }
 static int db(short[] samples,int start,int count){
  double sum=0;
  for(int j=start;j<start+count;j++)sum+=(double)samples[j]*samples[j];
  return (int)Math.round(10*Math.log10(Math.max(1e-6,sum/count/1073741824.0)));
 }
 static void mix(short[] out,short[] prev,short[] next,int pos){
  for(int i=0;i<FRAME;i++)out[i]=(short)((prev[pos+i]*(FRAME-1-i)+next[pos+i]*i)/(FRAME-1));
 }
}
