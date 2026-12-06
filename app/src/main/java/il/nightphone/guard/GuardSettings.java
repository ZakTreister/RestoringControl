package il.nightphone.guard;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
final class GuardSettings {
    private final Context context;
    private final SharedPreferences prefs;
    GuardSettings(Context c){context=c; prefs=c.getSharedPreferences("guard_settings",Context.MODE_PRIVATE);}
    String home(){return prefs.getString("home_city","");}
    void home(String city){prefs.edit().putString("home_city",city.trim()).apply();}
    private int boot(){return Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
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
