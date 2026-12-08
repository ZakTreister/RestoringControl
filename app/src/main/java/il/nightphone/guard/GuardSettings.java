package il.nightphone.guard;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import java.time.ZonedDateTime;
final class GuardSettings {
    private final Context context;
    private final SharedPreferences prefs;
    GuardSettings(Context c){context=c; prefs=c.getSharedPreferences("guard_settings",Context.MODE_PRIVATE);}
    String home(){return prefs.getString("home_city","");}
    void home(String city){prefs.edit().putString("home_city",city.trim()).apply();}
    private int boot(){return Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
    boolean nightActive(ZonedDateTime now,String city){
        long wall=now.toInstant().toEpochMilli(), elapsed=SystemClock.elapsedRealtime();
        int b=boot();
        if(NightLatch.active(prefs.getLong("night_wall_end",0),prefs.getLong("night_elapsed_end",0),
            prefs.getInt("night_boot",-2),wall,elapsed,b))return true;
        if(!GuardRules.night(now.toLocalTime(),home(),city))return false;
        long end=NightLatch.morning(now);
        // Persist before showing the overlay, so a service restart cannot release the session.
        prefs.edit().putLong("night_wall_end",end).putLong("night_elapsed_end",elapsed+Math.max(0,end-wall))
            .putInt("night_boot",b).commit();
        return true;
    }
    void start(int minutes){
        if(minutes!=15 && minutes!=30 && minutes!=60)throw new IllegalArgumentException();
        long d=minutes*60000L;
        prefs.edit().putLong("elapsed_end",SystemClock.elapsedRealtime()+d)
            .putLong("wall_end",System.currentTimeMillis()+d).putInt("boot",boot()).apply();
    }
    long remaining(){
        int b=boot();
        long r=b>=0 && b==prefs.getInt("boot",-2)
            ?prefs.getLong("elapsed_end",0)-SystemClock.elapsedRealtime()
            :prefs.getLong("wall_end",0)-System.currentTimeMillis();
        return Math.max(0,Math.min(3600000L,r));
    }
}
