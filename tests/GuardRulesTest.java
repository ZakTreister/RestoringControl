import il.nightphone.guard.GuardRules;
import java.time.LocalTime;
public class GuardRulesTest {
    private static int cases=0;
    private static void check(boolean e,boolean a){cases++;if(e!=a)throw new AssertionError("Case "+cases+": expected "+e+" got "+a);}
    public static void main(String[] args){
        LocalTime n=LocalTime.of(23,0),d=LocalTime.of(9,0);
        check(true,GuardRules.blocked(n,"","",0));
        check(false,GuardRules.blocked(n,"רחובות","ירושלים",0));
        check(true,GuardRules.blocked(n,"רחובות","רחובות",0));
        check(true,GuardRules.blocked(n,"רחובות","",0)); // Location disabled or stale.
        check(true,GuardRules.blocked(n,"רחובות",null,0));
        check(true,GuardRules.blocked(n,"רחובות","  ",0));
        check(false,GuardRules.blocked(d,"רחובות","רחובות",0));
        check(true,GuardRules.blocked(d,"רחובות","ירושלים",1));
        check(true,GuardRules.blocked(n,"רחובות","",900000));
        check(false,GuardRules.blocked(d,"רחובות","",0));
        check(true,GuardRules.night(n," תל-אביב ","תל אביב"));
        check(true,GuardRules.night(LocalTime.of(21,30),"רחובות","רחובות"));
        check(false,GuardRules.night(LocalTime.of(8,0),"רחובות","רחובות"));
        check(true,GuardRules.night(LocalTime.of(21,30),"רחובות",""));
        check(true,GuardRules.night(LocalTime.of(7,59),"רחובות",""));
        check(false,GuardRules.night(LocalTime.of(8,0),"רחובות",""));
        check(false,GuardRules.night(LocalTime.of(21,29),"רחובות",""));
        // Regression: at home -> turn location off -> turn it on -> confirmed outside.
        for(String city:new String[]{"רחובות","","רחובות","ירושלים",""}){
            check(!"ירושלים".equals(city),GuardRules.night(n,"רחובות",city));
        }
        check(true,GuardRules.blocked(n,"רחובות","ירושלים",300000)); // Manual block unaffected.
        System.out.println("Passed "+cases+" guard rules including loss of location and time boundaries.");
    }
}
