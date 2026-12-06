package il.nightphone.guard;
import java.time.LocalTime;
public final class Schedule {
    private Schedule() {}
    public static boolean blocked(LocalTime t) {
        return !t.isBefore(LocalTime.of(21, 30)) || t.isBefore(LocalTime.of(8, 0));
    }
}
