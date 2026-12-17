package com.plasticbuild.clarityprobe;
import java.io.*;
import java.util.*;
import java.util.zip.*;
class ComparisonTest {
 public static void main(String[] args)throws IOException{
  try(ZipFile apk=new ZipFile(args[0])){
   short[][] x=Comparison.load(name->apk.getInputStream(apk.getEntry("assets/"+name)));
   assert x.length==10;
   Set<Integer> unique=new HashSet<>();
   short[] frame=new short[Comparison.FRAME];
   for(int i=0;i<x.length;i++){
    assert unique.add(Arrays.hashCode(x[i]));
    double total=0; int peak=0;
    for(int k=0;k<Comparison.LENGTH;k+=800){
     double power=0;
     for(int j=k;j<k+800;j++)power+=(double)x[0][j]*x[0][j];
     for(int j=k;j<k+800;j++){
      peak=Math.max(peak,Math.abs(x[i][j]));
      if(power>=800.0*750*750)total+=(double)x[i][j]*x[i][j];
     }
    }
    assert peak<32000 && total>0;
    System.out.println(Comparison.names[i]+" "+10*Math.log10(total)+" peak "+peak);
    for(short[] y:x)for(int pos=0;pos<Comparison.LENGTH;pos+=frame.length){
     Comparison.mix(frame,x[i],y,pos);
     assert frame[0]==x[i][pos] && frame[319]==y[pos+319];
    }
   }
  }
 }
}
