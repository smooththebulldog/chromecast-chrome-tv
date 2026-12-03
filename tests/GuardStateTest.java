package fr.chrometv.raccourci;
public class GuardStateTest {
    static void check(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        GuardState s=new GuardState();s.event("com.android.chrome",true,1);check(s.locked());s.unlock();check(!s.locked());
        s.event("com.android.tv.settings",true,2);s.event("com.android.chrome",true,3);check(s.locked());s.reset();
        s.grant(10);s.event("com.android.chrome",true,20);check(!s.locked());s.event("com.android.chrome",false,30);s.event("com.android.chrome",true,40);check(s.locked());s.reset();
        s.grant(10);s.event("com.android.chrome",true,10011);check(s.locked());s.reset();s.event("com.android.tv.settings",true,50);check(!s.locked());
        System.out.println("GuardState tests OK");
    }
}
