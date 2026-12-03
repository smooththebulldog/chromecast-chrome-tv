package fr.chrometv.raccourci;
final class GuardState {
    private static final String CHROME="com.android.chrome";
    private boolean chrome, unlocked;
    private long grantUntil;
    void grant(long now){grantUntil=now+10000L;}
    void cancel(){grantUntil=0;}
    void event(String pkg, boolean resumed, long now){
        if(!resumed){if(CHROME.equals(pkg)){chrome=false; unlocked=false;}return;}
        if(CHROME.equals(pkg)){
            if(!chrome){chrome=true; unlocked=grantUntil>0 && now<=grantUntil; grantUntil=0;}
        } else {chrome=false; unlocked=false;}
    }
    void reset(){chrome=false; unlocked=false; grantUntil=0;}
    boolean locked(){return chrome&&!unlocked;}
    void unlock(){if(chrome)unlocked=true;}
}
