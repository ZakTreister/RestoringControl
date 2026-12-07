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
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalTime;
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
    private String foreground = "";
    private String homePackage = "";
    private boolean waitingForHome;
    private Button dialButton;
    private final Runnable launchAfterHome = this::launchDialer;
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
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        if (overlay != null && pkg.equals(getPackageName())) return;
        foreground = pkg; evaluate();
        if (waitingForHome && !homePackage.isEmpty() && homePackage.equals(pkg)) {
            // Wait briefly for the launcher's transition to settle.
            handler.removeCallbacks(launchAfterHome);
            handler.postDelayed(launchAfterHome, 150);
        }
    }
    private boolean allowedPhone(String pkg, TelecomManager tm) {
        String dialer = tm.getDefaultDialerPackage();
        return (dialer != null && dialer.equals(pkg))
            || "com.samsung.android.dialer".equals(pkg)
            || "com.samsung.android.incallui".equals(pkg)
            || "com.android.incallui".equals(pkg)
            || "com.android.server.telecom".equals(pkg)
            || "com.android.phone".equals(pkg)
            || "com.android.dialer".equals(pkg);
    }
    private void evaluate() {
        // Fail open if telephony state cannot be checked.
        try {
            if(guard==null||tracker==null)return;
            String home=guard.home();
            tracker.refresh(!home.isEmpty());
            String city=tracker.city();
            long remaining=guard.remaining();
            boolean night=GuardRules.night(LocalTime.now(),home,city);
            if(!night&&remaining<=0){diagnostic=Schedule.blocked(LocalTime.now())?"העיר אינה תואמת או אינה ידועה":"מחוץ לשעות החסימה";hide();return;}
            if(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED){diagnostic="חסרה הרשאת טלפון";hide();return;}
            TelecomManager tm = getSystemService(TelecomManager.class);
            KeyguardManager km = getSystemService(KeyguardManager.class);
            PowerManager pm = getSystemService(PowerManager.class);
            if(tm==null||km==null||pm==null){diagnostic="שירות מערכת לא זמין";hide();return;}
            if(!pm.isInteractive()||km.isKeyguardLocked()||tm.isInCall()||(!waitingForHome&&allowedPhone(foreground,tm))){diagnostic="מושהה: שיחה, חייגן או מסך נעילה";hide();return;}
            show();diagnostic="חסימה פעילה";updateNote(remaining,night);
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
    private void updateNote(long remaining,boolean night){
        if(note==null)return;
        note.setText((remaining>0?"חסימה ידנית: "+((remaining+59999)/60000)+" דקות נותרו\n":"")+(night?"חסימת לילה עד 08:00\n":"")+"שיחות טלפון זמינות כרגיל");
    }
    private void closeTracker(){if(tracker!=null)tracker.close();if(activeTracker==tracker)activeTracker=null;tracker=null;diagnostic="שירות מנותק";}
    private void openPhone() {
        if (overlay == null || waitingForHome) return;
        try {
            TelecomManager tm = getSystemService(TelecomManager.class);
            if (tm == null || tm.isInCall()) { evaluate(); return; }
            handler.removeCallbacks(launchTimeout);
            if (dialButton != null) {
                dialButton.setEnabled(false);
                dialButton.setText("פותח חייגן…");
            }
            // An already-running dialer may receive onNewIntent without a new
            // window event. Move to HOME behind the overlay first, then relaunch.
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            android.content.pm.ResolveInfo resolved = getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
            homePackage = resolved != null && resolved.activityInfo != null ? resolved.activityInfo.packageName : "";
            waitingForHome = true;
            boolean moved = performGlobalAction(GLOBAL_ACTION_HOME);
            handler.removeCallbacks(launchAfterHome);
            // Fallback for launchers that do not emit a window-state event.
            handler.postDelayed(launchAfterHome, moved ? 750 : 0);
        } catch (RuntimeException ex) {
            waitingForHome = false;
            launchTimeout.run();
        }
    }
    private void launchDialer() {
        if (!waitingForHome || overlay == null) return;
        waitingForHome = false;
        handler.removeCallbacks(launchAfterHome);
        try {
            TelecomManager tm = getSystemService(TelecomManager.class);
            if (tm == null || tm.isInCall()) { evaluate(); return; }
            // Do not trust the foreground value from before the HOME handoff.
            // Only an observed dialer window (or a real call) can remove the overlay.
            foreground = "";
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:"));
            dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            String defaultDialer = tm.getDefaultDialerPackage();
            if (defaultDialer != null) {
                dial.setPackage(defaultDialer);
                if (dial.resolveActivity(getPackageManager()) == null) dial.setPackage(null);
            }
            startActivity(dial);
            handler.postDelayed(launchTimeout, 2500);
        } catch (RuntimeException ex) {
            // A failed launch must not unlock other apps.
            launchTimeout.run();
        }
    }
    private void cancelDialerLaunch() {
        waitingForHome = false;
        handler.removeCallbacks(launchAfterHome);
        handler.removeCallbacks(launchTimeout);
    }
    private void hide() {
        cancelDialerLaunch();
        if (overlay == null) return;
        View old = overlay; overlay = null; note=null; dialButton=null;
        try { if (wm != null) wm.removeViewImmediate(old); } catch (RuntimeException ignored) {}
    }
    @Override public void onInterrupt() { hide(); }
    @Override public boolean onUnbind(Intent intent) { handler.removeCallbacks(tick); hide(); closeTracker(); return super.onUnbind(intent); }
    @Override public void onDestroy() { handler.removeCallbacks(tick); hide(); closeTracker(); super.onDestroy(); }
}
