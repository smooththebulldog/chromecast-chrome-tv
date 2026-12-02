package fr.chrometv.raccourci;
public class PinSecurityTest {
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        for(String pin:new String[]{"0123","123456"}) {
            String saved=PinSecurity.create(pin);
            check(PinSecurity.verify(pin,saved)); check(!PinSecurity.verify("9999",saved));
            check(!saved.equals(PinSecurity.create(pin))); check(!saved.contains(":"+pin+":"));
        }
        for(String invalid:new String[]{"","123","12345","1234567","abcd","12 3"}) check(!PinSecurity.valid(invalid));
        check(!PinSecurity.verify("1234","bad")); check(!PinSecurity.verify("1234",null));
        check(PinSecurity.remaining(31000,1000)==30000); check(PinSecurity.remaining(31000,30000)==1000); check(PinSecurity.remaining(31000,31000)==0);
        check(PinSecurity.MAX_ERRORS==3);
        System.out.println("PIN: tests OK");
    }
}
