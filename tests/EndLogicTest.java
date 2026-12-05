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
  check(EndLogic.rawTrustworthy(19800,20000,300),"raw end without timestamp");
  check(EndLogic.rawTrustworthy(19500,100,300),"raw loop without timestamp");
  check(!EndLogic.rawTrustworthy(1000,1000,300),"unchanged raw sample");
  check(!EndLogic.rawTrustworthy(19500,100,6000),"sample gap");
  check(!EndLogic.rawTrustworthy(-1,20000,300),"initial sample");
  check(!EndLogic.ended(20000,9000,100,true,true),"midvideo seek");
  check(EndLogic.recentProgress(1000,9000),"recent progress boundary");
  check(!EndLogic.recentProgress(1000,9001),"stale progress");
  check(!EndLogic.recentProgress(0,100),"missing progress");
  check(!EndLogic.recentProgress(1000,999),"future progress");
  System.out.println("20 end-detection assertions passed");
 }
}