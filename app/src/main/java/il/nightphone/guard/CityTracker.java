package il.nightphone.guard;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
final class CityTracker implements LocationListener {
    private static final long FRESH=20*60000L, INTERVAL=60000L;
    private final Context context;
    private final LocationManager manager;
    private final Runnable changed;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean listening,closed,busy;
    private int generation;
    private String city="";
    private long cityFix=-1, attemptedFix=-1, lastAttempt=-60000L, lastPoll=-60000L;
    private Location pending;
    private boolean locationUnavailable;
    private long minimumFix=-1;
    CityTracker(Context c,Runnable callback){context=c;manager=c.getSystemService(LocationManager.class);changed=callback;}
    static boolean allowed(Context c){
        return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
            && (Build.VERSION.SDK_INT<29 || c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)==PackageManager.PERMISSION_GRANTED);
    }
    private boolean locationOn(){
        if(manager==null)return false;
        try{
            return Build.VERSION.SDK_INT>=28?manager.isLocationEnabled():manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)||manager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        }catch(RuntimeException e){return false;}
    }
    private long fix(Location l){return l.getElapsedRealtimeNanos()/1000000L;}
    String city(){return allowed(context)&&locationOn()&&cityFix>=0&&SystemClock.elapsedRealtime()-cityFix<=FRESH?city:"";}
    void refresh(boolean needed){
        if(closed)return;
        boolean available=allowed(context)&&locationOn();
        if(!available){
            if(!locationUnavailable){
                // After location is restored, pre-disable cached fixes cannot unlock the phone.
                locationUnavailable=true; minimumFix=SystemClock.elapsedRealtime();
                invalidate();
            }
            return;
        }
        if(locationUnavailable){
            locationUnavailable=false; minimumFix=SystemClock.elapsedRealtime(); lastPoll=-INTERVAL;
        }
        if(!needed){
            if(listening||cityFix>=0||pending!=null)invalidate();
            return;
        }
        if(!listening){
            try{
                for(String provider:manager.getProviders(true)){
                    if(LocationManager.PASSIVE_PROVIDER.equals(provider))continue;
                    try{manager.requestLocationUpdates(provider,INTERVAL,0,this,Looper.getMainLooper());listening=true;}catch(RuntimeException ignored){}
                }
            }catch(RuntimeException ignored){}
        }
        long now=SystemClock.elapsedRealtime();
        if(now-lastPoll>=INTERVAL){
            lastPoll=now;
            Location best=null;
            try{
                for(String p:manager.getProviders(true)){
                    try{Location l=manager.getLastKnownLocation(p);if(l!=null&&(best==null||fix(l)>fix(best)))best=l;}catch(RuntimeException ignored){}
                }
            }catch(RuntimeException ignored){}
            if(best!=null)onLocationChanged(best);
        }
        resolvePending();
    }
    @Override public void onLocationChanged(Location location){
        if(closed||!allowed(context)||!locationOn()||fix(location)<minimumFix||SystemClock.elapsedRealtime()-fix(location)>FRESH)return;
        if(pending==null||fix(location)>fix(pending))pending=new Location(location);
        resolvePending();
    }
    private void resolvePending(){
        if(busy||pending==null||closed||!Geocoder.isPresent())return;
        final Location loc=pending;
        final long f=fix(loc),now=SystemClock.elapsedRealtime();
        if(now-f>FRESH||f<attemptedFix||(f==attemptedFix&&(!city.isEmpty()||now-lastAttempt<INTERVAL)))return;
        attemptedFix=f;lastAttempt=now;busy=true;final int gen=generation;
        worker.execute(()->{
            String found="";
            try{
                List<Address> a=new Geocoder(context,Locale.forLanguageTag("he-IL")).getFromLocation(loc.getLatitude(),loc.getLongitude(),1);
                if(a!=null&&!a.isEmpty()&&a.get(0).getLocality()!=null)found=a.get(0).getLocality();
            }catch(Exception ignored){}
            final String resolved=found;
            main.post(()->{
                busy=false;
                if(closed||gen!=generation||f<minimumFix||!allowed(context)||!locationOn())return;
                city=resolved;cityFix=f;
                changed.run();
                resolvePending();
            });
        });
    }
    @Override public void onProviderEnabled(String provider){lastPoll=-INTERVAL;}
    @Override public void onProviderDisabled(String provider){lastPoll=-INTERVAL;if(!locationOn()){locationUnavailable=true;minimumFix=SystemClock.elapsedRealtime();invalidate();changed.run();}}
    @Override public void onStatusChanged(String provider,int status,Bundle extras){}
    private void invalidate(){stop();generation++;city="";cityFix=-1;pending=null;attemptedFix=-1;lastPoll=-INTERVAL;}
    private void stop(){if(listening&&manager!=null)try{manager.removeUpdates(this);}catch(RuntimeException ignored){}listening=false;}
    void close(){closed=true;generation++;stop();worker.shutdownNow();}
}
