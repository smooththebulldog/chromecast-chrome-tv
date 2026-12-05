package fr.shortsautonext;
final class EndLogic {
 static boolean eligible(long duration){return duration>=1000&&duration<=180000;}
 static boolean ended(long d,long prev,long cur,boolean advanced,boolean trustworthy){
  if(!eligible(d)||prev<0||cur<0||!advanced||!trustworthy)return false;
  boolean loop=prev>=Math.max(d-1500,d*8/10)&&cur<Math.min(1500,d/3)&&prev-cur>=1000;
  return loop||(prev<d&&cur>=d);
 }
 static boolean recentProgress(long last,long now){return last>0&&now>=last&&now-last<=8000;}
 static boolean rawTrustworthy(long prev,long cur,long gap){return prev>=0&&cur>=0&&prev!=cur&&gap>0&&gap<=5000;}
}