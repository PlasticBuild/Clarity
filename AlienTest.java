package com.plasticbuild.clarityprobe;
class AlienTest {
 public static void main(String[] args){
  short[] x=new short[16000];
  assert Comparison.db(x,0,x.length)==-60;
  for(int i=0;i<x.length;i++)x[i]=(short)(16384*Math.sin(2*Math.PI*200*i/16000));
  short[] y=Comparison.alien(x);
  int crosses=0;
  for(int i=1;i<y.length;i++)if(y[i]>0&&y[i-1]<=0)crosses++;
  System.out.println(crosses+" Hz, "+Comparison.db(y,0,y.length)+" dBFS");
  assert Math.abs(crosses-400)<=2 && Comparison.db(y,0,y.length)==-9;
 }
}
