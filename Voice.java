package com.plasticbuild.clarityprobe;

/** Offline 8 kHz mono speech enhancement for the RNNoise comparison track. */
final class Voice {
 // Centered windowed-sinc FIR. Centering keeps the comparison tracks synchronized.
 static double[] low(short[] x,double hz){
  double[] y=new double[x.length];
  for(int k=-24;k<=24;k++){
   double c=(k==0?hz/4000:Math.sin(Math.PI*k*hz/4000)/(Math.PI*k))
      *(.54+.46*Math.cos(Math.PI*k/24));
   for(int i=Math.max(0,-k);i<x.length-Math.max(0,k);i++)y[i]+=c*x[i+k];
  }
  return y;
 }
 static short[] enhance(short[] x,boolean balance){
  int n=x.length;
  double[] bass=low(x,650),mid=low(x,1250),upper=low(x,2450),y=new double[n];
  double energy=0,processed=0,peak=0,blend=0,gain=1;
  for(int offset=0;offset<n;offset+=80){
   int end=Math.min(offset+80,n);
   double sum=0;
   for(int i=offset;i<end;i++)sum+=(double)x[i]*x[i];
   double rms=Math.sqrt(sum/(end-offset));
   // Avoid raising residual hiss between words. Smooth transitions sample by sample.
   double target=Math.max(0,Math.min(1,(rms-110)/420));
   double boost=balance?1+target*Math.min(.65,Math.max(0,Math.pow(1850/(rms+1),.32)-1)):1;
   for(int i=offset;i<end;i++){
    blend+=(target-blend)*(target>blend?.035:.009);
    gain+=(boost-gain)*(boost>gain?.012:.04);
    double detail=(upper[i]-mid[i])*(balance?.7:1.05)+.27*(mid[i]-bass[i])-.10*bass[i];
    y[i]=(x[i]+blend*detail)*gain;
    if(rms>350){energy+=(double)x[i]*x[i];processed+=y[i]*y[i];}
    peak=Math.max(peak,Math.abs(y[i]));
   }
  }
  double scale=Math.min(29000/Math.max(1,peak),Math.sqrt(energy/Math.max(1,processed)));
  short[] out=new short[n];
  for(int i=0;i<n;i++)out[i]=(short)Math.round(y[i]*scale);
  return out;
 }
}
