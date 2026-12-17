package com.plasticbuild.clarityprobe;
import java.io.*;
import java.util.*;
import java.util.zip.*;
class ComparisonTest {
 public static void main(String[] args)throws IOException{
  try(ZipFile apk=new ZipFile(args[0])){
   short[][] x=Comparison.load(name->apk.getInputStream(apk.getEntry("assets/"+name)));
   assert x.length==10;
   short[][] combos=Comparison.stack(x);
   Set<Integer> seen=new HashSet<>();
   for(short[] track:combos){
    assert track.length==Comparison.LENGTH;
    assert seen.add(Arrays.hashCode(track));
    for(short v:track)assert Math.abs(v)<32000;
   }
   assert seen.size()==42 && combos[0]==x[0] && combos[1]==x[7];
   assert combos[8]==x[1] && combos[15]==x[8] && Arrays.equals(combos[22],Comparison.alien(x[7]));
   System.out.println("42 sample combinations passed");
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
