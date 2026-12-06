package il.nightphone.guard;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
public class MainActivity extends Activity {
    private TextView status;
    private EditText home;
    private GuardSettings guard;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable refresh=new Runnable(){public void run(){updateStatus();handler.postDelayed(this,1000);}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);guard=new GuardSettings(this);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p=(int)(24*getResources().getDisplayMetrics().density);panel.setPadding(p,p,p,p);panel.setBackgroundColor(Color.rgb(239,244,250));
        panel.addView(text("טלפון לילה",32));
        panel.addView(text("חסימת לילה: 21:30–08:00. שיחות טלפון נשארות זמינות.",20));
        status=text("",16);panel.addView(status);
        button(panel,"אפשר זיהוי מצב שיחה",()->requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE},1));
        button(panel,"פתח הגדרות נגישות",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        panel.addView(text("הגדר קיצור נגישות לכיבוי במקרה הצורך.",16));
        panel.addView(text("חסימה מיידית בכל מקום",22));
        for(int m:new int[]{15,30,60}){
            button(panel,m==60?"חסום לשעה":"חסום ל־"+m+" דקות",()->{
                if(!enabled()||checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED){
                    Toast.makeText(this,"יש להפעיל נגישות והרשאת טלפון",Toast.LENGTH_LONG).show();return;
                }
                new AlertDialog.Builder(this).setTitle("התחלת חסימה").setMessage("לחסום למשך "+m+" דקות? שיחות יישארו זמינות.")
                    .setNegativeButton("ביטול",null).setPositiveButton("התחל",(d,w)->{guard.start(m);updateStatus();}).show();
            });
        }
        panel.addView(text("עיר מגורים — חסימת לילה בלבד",22));
        home=new EditText(this);home.setSingleLine(true);home.setHint("שם העיר בעברית");home.setText(guard.home());panel.addView(home);
        button(panel,"שמור עיר מגורים",()->{
            String c=home.getText().toString().trim();
            if(GuardRules.cityKey(c).isEmpty()){Toast.makeText(this,"הזן שם עיר",Toast.LENGTH_SHORT).show();return;}
            guard.home(c);updateStatus();
        });
        button(panel,"הסר עיר — חסום בלילה בכל מקום",()->new AlertDialog.Builder(this).setMessage("להחזיר חסימת לילה בכל מקום?")
            .setNegativeButton("ביטול",null).setPositiveButton("אישור",(d,w)->{guard.home("");home.setText("");updateStatus();}).show());
        button(panel,"אפשר מיקום משוער",()->requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},2));
        button(panel,"אפשר גישה למיקום כל הזמן",()->{
            if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){Toast.makeText(this,"אפשר תחילה מיקום משוער",Toast.LENGTH_LONG).show();return;}
            if(Build.VERSION.SDK_INT==29)requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},3);
            else if(Build.VERSION.SDK_INT>=30)startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
        });
        panel.addView(text("בחר בהרשאות: מיקום ← אפשר כל הזמן. בעת כניסה לעיר בלילה החסימה תופעל עם זיהוי העיר. אם העיר אינה ידועה, חסימת הלילה מושהית. זיהוי העיר משתמש בשירות המיקום של Android.",16));
        ScrollView scroll=new ScrollView(this);scroll.addView(panel);setContentView(scroll);
    }
    private void button(LinearLayout panel,String label,Runnable action){Button b=new Button(this);b.setText(label);b.setOnClickListener(v->action.run());panel.addView(b);}
    private TextView text(String s,int sp){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(Color.rgb(20,40,64));t.setPadding(0,12,0,12);return t;}
    private boolean enabled(){
        String e=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        ComponentName own=new ComponentName(this,NightService.class);
        if(e!=null)for(String s:e.split(":"))if(own.equals(ComponentName.unflattenFromString(s)))return true;
        return false;
    }
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(refresh);handler.post(refresh);}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);updateStatus();}
    private void updateStatus(){
        if(status==null)return;
        String c=NightService.currentCity();long remaining=guard.remaining();
        status.setText("הרשאת מצב שיחה: "+(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED?"ניתנה":"חסרה")
            +"\nשירות נגישות: "+(enabled()?"מופעל":"כבוי")
            +"\nעיר מגורים: "+(guard.home().isEmpty()?"לא הוגדרה — כל מקום":guard.home())
            +"\nמיקום ברקע: "+(CityTracker.allowed(this)?"מותר":"לא הותר")
            +"\nעיר מזוהה: "+(c.isEmpty()?"לא ידועה":c)
            +(remaining>0?"\nחסימה ידנית: "+((remaining+59999)/60000)+" דקות נותרו":"")
            +"\nמצב: "+NightService.diagnostic);
    }
}
