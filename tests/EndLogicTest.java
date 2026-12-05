package fr.shortsautonext;
public class EndLogicTest {
 static void check(boolean value,String label){if(!value)throw new AssertionError(label);}
 public static void main(String[] args){
  check(!EndLogic.eligible(180001),"long video ignored");
  check(EndLogic.eligible(180000),"three minutes accepted");
  check(!EndLogic.eligible(0),"unknown duration");
  check(EndLogic.ended(20000,19800,20000,true,true),"end");
  check(EndLogic.ended(20000,19500,100,true,true),"loop");
  check(!EndLogic.ended(20000,1000,2000,true,true),"normal playback");
  check(!EndLogic.ended(20000,-1,20000,true,true),"first sample");
  check(!EndLogic.ended(20000,19800,20000,false,true),"no progress");
  check(!EndLogic.ended(20000,19800,20000,true,false),"stale sample");
  check(!EndLogic.ended(200000,199800,200000,true,true),"long video");
  System.out.println("10 end-detection assertions passed");
 }
}