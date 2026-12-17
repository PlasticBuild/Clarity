package com.plasticbuild.clarityprobe;
final class Curve {
 static final int[] HZ={31,63,125,250,500,1000,2000,4000,8000,16000};
 static final int[] DEFAULT={0,0,-1,-2,-1,1,3,2,0,0};
 static int gain(int f,int[] db){
  if(f<=HZ[0])return db[0]*100;
  for(int i=1;i<HZ.length;i++)if(f<=HZ[i]){
   double ratio=Math.log((double)f/HZ[i-1])/Math.log((double)HZ[i]/HZ[i-1]);
   return (int)Math.round(100*(db[i-1]+ratio*(db[i]-db[i-1])));
  }
  return db[9]*100;
 }
}
