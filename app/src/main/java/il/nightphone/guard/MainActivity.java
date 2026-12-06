package il.nightphone.guard;
import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
public class MainActivity extends Activity {
    private TextView status;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        int pad = (int)(24 * getResources().getDisplayMetrics().density);
        panel.setPadding(pad,pad,pad,pad);
        panel.setBackgroundColor(Color.rgb(239,244,250));
        TextView title = text("טלפון לילה", 32); panel.addView(title);
        panel.addView(text("בכל יום: 21:30–08:00\nשיחות טלפון נשארות זמינות.", 22));
        panel.addView(text("לפני ההפעלה: הגדר קיצור נגישות לכיבוי השירות במקרה חירום. השירות אינו קורא תוכן מסך, אינו שולח מידע ואינו מתחבר לאינטרנט.", 17));
        status = text("", 17); panel.addView(status);
        Button permission = new Button(this); permission.setText("1. אפשר זיהוי מצב שיחה");
        permission.setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE}, 1)); panel.addView(permission);
        Button accessibility = new Button(this); accessibility.setText("2. פתח הגדרות נגישות");
        accessibility.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))); panel.addView(accessibility);
        setContentView(panel);
    }
    private TextView text(String s, int sp) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(Color.rgb(20,40,64)); t.setPadding(0,12,0,12); return t;
    }
    @Override protected void onResume() { super.onResume(); updateStatus(); }
    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { super.onRequestPermissionsResult(r,p,g); updateStatus(); }
    private void updateStatus() {
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        ComponentName own = new ComponentName(this, NightService.class);
        boolean on = false;
        if (enabled != null) for (String s : enabled.split(":")) if (own.equals(ComponentName.unflattenFromString(s))) on = true;
        boolean permission = checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
        status.setText("הרשאת מצב שיחה: " + (permission ? "ניתנה" : "חסרה") + "\nשירות נגישות: " + (on ? "מופעל" : "כבוי"));
    }
}
