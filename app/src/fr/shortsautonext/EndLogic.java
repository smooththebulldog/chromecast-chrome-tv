package fr.shortsautonext;
final class EndLogic {
 static boolean eligible(long duration){return duration>=1000&&duration<=180000;}
 static boolean ended(long duration,long previous,long current,boolean advanced,boolean fresh){
  if(!eligible(duration)||previous<0||current<0||!advanced||!fresh)return false;
  boolean loop=previous>=Math.max(duration-1500,duration*8/10)&&current<Math.min(1500,duration/3)&&previous-current>=1000;
  boolean end=previous<duration&&current>=duration;
  return loop||end;
 }
}