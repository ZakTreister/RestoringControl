package il.nightphone.guard;
import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.telecom.TelecomManager;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityWindowInfo;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Build;
import java.util.ArrayList;
import java.util.List;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalTime;
import java.time.ZonedDateTime;
public class NightService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private View overlay;
    private TextView note;
    private GuardSettings guard;
    private CityTracker tracker;
    private static CityTracker activeTracker;
    static String diagnostic="השירות טרם התחבר";
    static String currentCity(){return activeTracker==null?"":activeTracker.city();}
    private Button dialButton;
    private final Runnable refreshWindows = this::evaluate;
    private final Runnable launchTimeout = () -> {
        if (overlay != null && dialButton != null) {
            dialButton.setEnabled(true);
            dialButton.setText("נסה לפתוח חייגן שוב");
        }
    };
    private final Runnable tick = new Runnable() {
        @Override public void run() { evaluate(); handler.postDelayed(this, 1000); }
    };
    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        wm = getSystemService(WindowManager.class);
        guard=new GuardSettings(this);
        if(tracker!=null)tracker.close();
        tracker=new CityTracker(this,this::evaluate);activeTracker=tracker;
        handler.removeCallbacks(tick); handler.post(tick);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        int type=event.getEventType();
        if(type!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && type!=AccessibilityEvent.TYPE_WINDOWS_CHANGED)return;
        // Re-read actual windows instead of caching the package from an event.
        handler.removeCallbacks(refreshWindows);
        handler.postDelayed(refreshWindows,80);
    }
    private boolean dialerInForeground(TelecomManager tm) {
        List<AccessibilityWindowInfo> windows=null;
        try {
            windows=getWindows();
            List<PhoneWindowPolicy.Window> candidates=new ArrayList<>();
            for(AccessibilityWindowInfo window:windows){
                if(window.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION)continue;
                if(window.isInPictureInPictureMode())continue;
                AccessibilityNodeInfo root=null;
                String pkg="";
                try {
                    // Read only the package identifier of the root. Never inspect text or children.
                    root=Build.VERSION.SDK_INT>=33?window.getRoot(0):window.getRoot();
                    if(root!=null && root.getPackageName()!=null)pkg=root.getPackageName().toString();
                }catch(RuntimeException ignored){}finally{
                    if(root!=null && Build.VERSION.SDK_INT<33)root.recycle();
                }
                candidates.add(new PhoneWindowPolicy.Window(pkg,window.getLayer(),window.isFocused()));
            }
            return PhoneWindowPolicy.dialerInForeground(candidates,tm.getDefaultDialerPackage());
        }catch(RuntimeException ignored){
            // Unknown window must not exempt a non-phone app; real calls are checked separately.
            return false;
        }finally{
            if(windows!=null && Build.VERSION.SDK_INT<33)
                for(AccessibilityWindowInfo window:windows)window.recycle();
        }
    }
    private void evaluate() {
        // Fail open if telephony state cannot be checked.
        try {
            if(guard==null||tracker==null)return;
            String home=guard.home();
            String city="";
            try{tracker.refresh(!home.isEmpty());city=tracker.city();}catch(RuntimeException ignored){}
            long remaining=guard.remaining();
            boolean night=guard.nightActive(ZonedDateTime.now(),city);
            if(!night&&remaining<=0){diagnostic=Schedule.blocked(LocalTime.now())?"זוהתה עיר אחרת":"מחוץ לשעות החסימה";hide();return;}
            if(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED){diagnostic="חסרה הרשאת טלפון";hide();return;}
            TelecomManager tm = getSystemService(TelecomManager.class);
            KeyguardManager km = getSystemService(KeyguardManager.class);
            PowerManager pm = getSystemService(PowerManager.class);
            if(tm==null||km==null||pm==null){diagnostic="שירות מערכת לא זמין";hide();return;}
            if(!pm.isInteractive()||km.isKeyguardLocked()||tm.isInCall()||dialerInForeground(tm)){diagnostic="מושהה: שיחה, חייגן או מסך נעילה";hide();return;}
            show();boolean unknownCity=night&&!GuardRules.cityKey(home).isEmpty()&&GuardRules.cityKey(city).isEmpty();
            diagnostic=night?"חסימת לילה נעולה עד 08:00":"חסימה פעילה";updateNote(remaining,night,unknownCity);
        } catch(RuntimeException ex){diagnostic="שגיאה: "+ex.getClass().getSimpleName();hide();}
    }
    private void show() {
        if (overlay != null || wm == null) return;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL); panel.setGravity(Gravity.CENTER);
        panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        panel.setBackgroundColor(Color.rgb(18,48,40)); panel.setClickable(true);
        int p = (int)(24 * getResources().getDisplayMetrics().density); panel.setPadding(p,p,p,p);
        android.widget.ImageView icon=new android.widget.ImageView(this); icon.setImageResource(R.drawable.brand_foreground);
        panel.addView(icon,new LinearLayout.LayoutParams(p*4,p*4));
        TextView title = new TextView(this); title.setText("מחזירים שליטה"); title.setTextSize(30); title.setTextColor(Color.WHITE); title.setGravity(Gravity.CENTER); panel.addView(title);
        note = new TextView(this); note.setTextColor(Color.LTGRAY); note.setTextSize(19); note.setGravity(Gravity.CENTER); note.setPadding(0,p,0,p); panel.addView(note);
        Button phone = new Button(this); dialButton = phone; phone.setText("פתיחת חייגן");
        phone.setAllCaps(false); phone.setTextColor(Color.WHITE);
        android.graphics.drawable.GradientDrawable phoneBg=new android.graphics.drawable.GradientDrawable();
        phoneBg.setColor(Color.rgb(23,107,84));phoneBg.setCornerRadius(p/2f);
        phone.setBackground(phoneBg); phone.setPadding(p,p/2,p,p/2);
        phone.setOnClickListener(v -> openPhone()); panel.addView(phone);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1,-1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE);
        wm.addView(panel,lp); overlay = panel;
    }
    private void updateNote(long remaining,boolean night,boolean unknownCity){
        if(note==null)return;
        note.setText((remaining>0?"חסימה ידנית: "+((remaining+59999)/60000)+" דקות נותרו\n":"")+(night?"חסימת לילה נעולה עד 08:00\n":"")+(unknownCity?"המיקום אינו מזוהה — החסימה נשארת פעילה\n":"")+"שיחות טלפון זמינות כרגיל");
    }
    private void closeTracker(){if(tracker!=null)tracker.close();if(activeTracker==tracker)activeTracker=null;tracker=null;diagnostic="שירות מנותק";}
    private void openPhone() {
        if(overlay==null)return;
        // If the dialer is already foreground, evaluation alone removes the overlay.
        evaluate();
        if(overlay==null)return;
        try {
            TelecomManager tm=getSystemService(TelecomManager.class);
            if(tm==null)return;
            handler.removeCallbacks(launchTimeout);
            if(dialButton!=null){dialButton.setEnabled(false);dialButton.setText("פותח חייגן…");}
            Intent dial=new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"));
            dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            String pkg=tm.getDefaultDialerPackage();
            if(pkg!=null){
                dial.setPackage(pkg);
                if(dial.resolveActivity(getPackageManager())==null)dial.setPackage(null);
            }
            startActivity(dial);
            // A reused task need not emit a window event; the recurring tick also checks.
            handler.removeCallbacks(refreshWindows);
            handler.postDelayed(refreshWindows,150);
            handler.postDelayed(launchTimeout,2500);
        }catch(RuntimeException ex){launchTimeout.run();}
    }
    private void hide() {
        handler.removeCallbacks(launchTimeout);
        if (overlay == null) return;
        View old = overlay; overlay = null; note=null; dialButton=null;
        try { if (wm != null) wm.removeViewImmediate(old); } catch (RuntimeException ignored) {}
    }
    @Override public void onInterrupt() { hide(); }
    @Override public boolean onUnbind(Intent intent) { handler.removeCallbacks(tick); handler.removeCallbacks(refreshWindows); hide(); closeTracker(); return super.onUnbind(intent); }
    @Override public void onDestroy() { handler.removeCallbacks(tick); handler.removeCallbacks(refreshWindows); hide(); closeTracker(); super.onDestroy(); }
}
