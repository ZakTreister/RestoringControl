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
    private String foreground = "";
    private final Runnable tick = new Runnable() {
        @Override public void run() { evaluate(); handler.postDelayed(this, 1000); }
    };
    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        wm = getSystemService(WindowManager.class);
        handler.removeCallbacks(tick); handler.post(tick);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        if (overlay != null && pkg.equals(getPackageName())) return;
        foreground = pkg; evaluate();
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
            if (!Schedule.blocked(LocalTime.now()) || checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) { hide(); return; }
            TelecomManager tm = getSystemService(TelecomManager.class);
            KeyguardManager km = getSystemService(KeyguardManager.class);
            PowerManager pm = getSystemService(PowerManager.class);
            if (tm == null || km == null || pm == null || !pm.isInteractive() || km.isKeyguardLocked() || tm.isInCall() || allowedPhone(foreground, tm)) { hide(); return; }
            show();
        } catch (RuntimeException ex) { hide(); }
    }
    private void show() {
        if (overlay != null || wm == null) return;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL); panel.setGravity(Gravity.CENTER);
        panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        panel.setBackgroundColor(Color.rgb(15,25,43)); panel.setClickable(true);
        int p = (int)(24 * getResources().getDisplayMetrics().density); panel.setPadding(p,p,p,p);
        TextView title = new TextView(this); title.setText("הטלפון במנוחת לילה"); title.setTextSize(30); title.setTextColor(Color.WHITE); title.setGravity(Gravity.CENTER); panel.addView(title);
        TextView note = new TextView(this); note.setText("השימוש חוזר ב־08:00\nשיחות טלפון זמינות כרגיל"); note.setTextColor(Color.LTGRAY); note.setTextSize(19); note.setGravity(Gravity.CENTER); note.setPadding(0,p,0,p); panel.addView(note);
        Button phone = new Button(this); phone.setText("פתיחת חייגן");
        phone.setOnClickListener(v -> openPhone()); panel.addView(phone);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1,-1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE);
        wm.addView(panel,lp); overlay = panel;
    }
    private void openPhone() {
        try {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:"));
            dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(dial);
        } catch (RuntimeException ex) { hide(); }
    }
    private void hide() {
        if (overlay == null) return;
        View old = overlay; overlay = null;
        try { if (wm != null) wm.removeViewImmediate(old); } catch (RuntimeException ignored) {}
    }
    @Override public void onInterrupt() { hide(); }
    @Override public boolean onUnbind(Intent intent) { handler.removeCallbacks(tick); hide(); return super.onUnbind(intent); }
    @Override public void onDestroy() { handler.removeCallbacks(tick); hide(); super.onDestroy(); }
}
