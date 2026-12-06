import il.nightphone.guard.GuardRules;
import java.time.LocalTime;
public class GuardRulesTest {
    private static void check(boolean e,boolean a){if(e!=a)throw new AssertionError("expected "+e+" got "+a);}
    public static void main(String[] args){
        LocalTime n=LocalTime.of(23,0),d=LocalTime.of(9,0);
        check(true,GuardRules.blocked(n,"","",0));
        check(false,GuardRules.blocked(n,"רחובות","ירושלים",0));
        check(true,GuardRules.blocked(n,"רחובות","רחובות",0));
        check(false,GuardRules.blocked(n,"רחובות","ירושלים",0));
        check(false,GuardRules.blocked(n,"רחובות","",0));
        check(false,GuardRules.blocked(d,"רחובות","רחובות",0));
        check(true,GuardRules.blocked(d,"רחובות","ירושלים",1));
        check(true,GuardRules.blocked(n,"רחובות","",900000));
        check(false,GuardRules.blocked(d,"רחובות","",0));
        check(true,GuardRules.night(n," תל-אביב ","תל אביב"));
        check(true,GuardRules.night(LocalTime.of(21,30),"רחובות","רחובות"));
        check(false,GuardRules.night(LocalTime.of(8,0),"רחובות","רחובות"));
        System.out.println("Passed 12 guard rules including arrival and departure.");
    }
}
