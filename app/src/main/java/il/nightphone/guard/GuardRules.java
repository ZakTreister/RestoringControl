package il.nightphone.guard;
import java.time.LocalTime;
import java.text.Normalizer;
import java.util.Locale;
public final class GuardRules {
    private GuardRules() {}
    public static String cityKey(String city) {
        return city == null ? "" : Normalizer.normalize(city,Normalizer.Form.NFKD)
            .replaceAll("\\p{M}","").toLowerCase(Locale.ROOT)
            .replaceAll("[\\p{P}\\p{Z}\\s]+","");
    }
    public static boolean night(LocalTime time,String home,String detected) {
        if(!Schedule.blocked(time)) return false;
        String wanted=cityKey(home);
        // At night, only a positively identified different city may exempt the device.
        String actual=cityKey(detected);
        return wanted.isEmpty() || actual.isEmpty() || wanted.equals(actual);
    }
    public static boolean blocked(LocalTime time,String home,String detected,long remaining) {
        return remaining>0 || night(time,home,detected);
    }
}
