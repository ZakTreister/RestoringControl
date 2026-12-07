import il.nightphone.guard.PhoneWindowPolicy;
import il.nightphone.guard.PhoneWindowPolicy.Window;
import java.util.List;
public class PhoneWindowPolicyTest {
    static final String PHONE="com.samsung.android.dialer", HOME="com.sec.android.app.launcher", OTHER="com.example.browser";
    static Window w(String p,int layer,boolean focused){return new Window(p,layer,focused);}
    static void check(boolean expected,Window... windows){
        boolean actual=PhoneWindowPolicy.dialerInForeground(List.of(windows),PHONE);
        if(expected!=actual)throw new AssertionError("Expected "+expected+" got "+actual);
    }
    public static void main(String[] args){
        check(false);
        check(true,w(PHONE,10,true));
        check(true,w(PHONE,10,false)); // Overlay may hold focus.
        check(true,w(PHONE,10,true)); // No new event needed to reach same decision.
        check(false,w(HOME,10,true));
        check(false,w(OTHER,10,true),w(PHONE,5,false));
        check(false,w(PHONE,10,true),w(OTHER,5,false)); // No split-screen bypass.
        check(false,w("",10,true),w(PHONE,5,false));
        check(true,w("com.samsung.android.incallui",10,true));
        check(true,w(PHONE,10,true),w(PHONE,11,false));
        check(false,w("il.nightphone.guard",10,true));
        System.out.println("Passed 11 foreground dialer policy cases.");
    }
}
