import il.nightphone.guard.Schedule;
import java.time.LocalTime;
public class ScheduleTest {
    public static void main(String[] args) {
        int checked = 0;
        for (int minute = 0; minute < 1440; minute++) {
            boolean expected = minute < 480 || minute >= 1290;
            if (Schedule.blocked(LocalTime.of(minute / 60, minute % 60)) != expected) throw new AssertionError("minute: " + minute);
            checked++;
        }
        System.out.println("Passed " + checked + " minute-by-minute schedule checks.");
    }
}
