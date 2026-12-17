package com.plasticbuild.clarityprobe;
final class Curve {
 static final int[] HZ={31,63,125,250,500,1000,2000,4000,8000,16000};
 static final int[] DEFAULT={0,0,-1,-2,-1,1,3,2,0,0};
 static final int[] CUT={-10,-8,-5,-2,0,0,0,-1,-6,-9};
 static int delta(int hz,boolean noise,boolean voice,int engine,int boost,int[] custom){
  int cut=noise?gain(hz,CUT):0;
  if(!voice)return cut;
  if(engine==3)return cut+gain(hz,custom);
  boolean speech=engine==0?hz>=750&&hz<=4800:hz>=200&&hz<=1500;
  return cut+(engine==2||speech?boost:0);
 }
 static int gain(int f,int[] db){
  if(f<=HZ[0])return db[0]*100;
  for(int i=1;i<HZ.length;i++)if(f<=HZ[i]){
   double ratio=Math.log((double)f/HZ[i-1])/Math.log((double)HZ[i]/HZ[i-1]);
   return (int)Math.round(100*(db[i-1]+ratio*(db[i]-db[i-1])));
  }
  return db[9]*100;
 }
}
