package fr.chrometv.raccourci;
public class GuardPolicyTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(GuardPolicy.target("com.android.chrome").equals("chrome"));
        for(String p:new String[]{"com.android.tv.settings","com.google.android.tv.settings","com.android.settings"})check(GuardPolicy.target(p).equals("settings"));
        check(GuardPolicy.target("com.google.android.apps.tv.launcherx").isEmpty());
        check(GuardPolicy.requiresPin("chrome","",true,false,true));
        check(!GuardPolicy.requiresPin("chrome","chrome",true,true,true));
        check(!GuardPolicy.requiresPin("settings","",true,false,true));
        check(GuardPolicy.requiresPin("settings","",true,true,true));
        check(!GuardPolicy.requiresPin("chrome","",true,true,false));
        check(!GuardPolicy.requiresPin("","",true,true,true));
        System.out.println("GuardPolicy: tests OK");
    }
}
