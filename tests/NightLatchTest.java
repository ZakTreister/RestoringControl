import il.nightphone.guard.NightLatch;
import java.time.*;
public class NightLatchTest{
    static void check(boolean x){if(!x)throw new AssertionError();}
    public static void main(String[] args){
        ZoneId z=ZoneId.of("Asia/Jerusalem");
        ZonedDateTime evening=ZonedDateTime.of(2026,12,8,23,0,0,0,z), morning=evening.plusDays(1).withHour(8);
        long w=evening.toInstant().toEpochMilli(), end=NightLatch.morning(evening), e=10000, deadline=e+end-w;
        check(end==morning.toInstant().toEpochMilli());
        check(NightLatch.morning(evening.plusHours(3))==end);
        check(NightLatch.active(end,deadline,1,w,e,1));
        check(NightLatch.active(end,deadline,1,w+86400000,e+1000,1)); // wall clock jumped forward
        check(NightLatch.active(end,deadline,1,w-86400000,deadline-1,1));
        check(!NightLatch.active(end,deadline,1,w,deadline,1));
        check(NightLatch.active(end,deadline,1,end-1,10,2)); // reboot before morning
        check(!NightLatch.active(end,deadline,1,end,10,2));
        check(!NightLatch.active(0,0,1,w,e,1));
        check(NightLatch.active(end,deadline,1,w,0,-1));
        System.out.println("Passed 10 night latch deadline cases.");
    }
}
