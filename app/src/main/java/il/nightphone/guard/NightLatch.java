package il.nightphone.guard;
import java.time.*;
public final class NightLatch {
    private NightLatch(){}
    public static boolean active(long wallEnd,long elapsedEnd,int savedBoot,long wallNow,long elapsedNow,int boot){
        if(wallEnd<=0)return false;
        // Same boot: monotonic time resists clock and time-zone changes.
        if(boot>=0&&boot==savedBoot&&elapsedEnd>0)return elapsedNow<elapsedEnd;
        // After a reboot the monotonic clock resets; persisted wall deadline is the fallback.
        return wallNow<wallEnd;
    }
    public static long morning(ZonedDateTime now){
        LocalDate day=now.toLocalDate();
        if(!now.toLocalTime().isBefore(LocalTime.of(21,30)))day=day.plusDays(1);
        return day.atTime(8,0).atZone(now.getZone()).toInstant().toEpochMilli();
    }
}
