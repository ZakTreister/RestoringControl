package il.nightphone.guard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class MainActivity extends Activity {
    private static final int BG=0xfff2f5f3, INK=0xff162e2a, MUTED=0xff526761,
        PRIMARY=0xff176b54, WHITE=Color.WHITE, BORDER=0xffdce7e1, SOFT=0xffe5f2eb, WARN=0xff985522;
    private TextView state, detail, cityStatus, phoneButton, accessibilityButton, locationButton, backgroundButton;
    private EditText home;
    private GuardSettings guard;
    private int pad=12, gap=8, controlHeight=44;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable refresh=new Runnable(){public void run(){updateStatus();handler.postDelayed(this,1000);}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        guard=new GuardSettings(this);
        boolean compact=getResources().getConfiguration().screenHeightDp<720;
        pad=compact?10:12; gap=compact?6:9; controlHeight=44;
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        LinearLayout panel=column();
        panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        panel.setPadding(dp(14),dp(gap),dp(14),dp(gap));
        panel.setBackgroundColor(BG);
        panel.setFocusableInTouchMode(true);
        LinearLayout header=row();
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.brand_icon);
        logo.setContentDescription(null);
        header.addView(logo,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout brand=column();LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.setMarginStart(dp(10));header.addView(brand,bp);
        brand.addView(text("מחזירים שליטה",24,INK,true));
        brand.addView(text("פחות מסך. יותר זמן לעצמך.",13,MUTED,false));
        panel.addView(header,new LinearLayout.LayoutParams(-1,-2));

        LinearLayout hero=column();hero.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));hero.setBackground(round(PRIMARY,18,0));
        state=text("",18,WHITE,true);hero.addView(state);
        detail=text("",12,0xffdcefe6,false);hero.addView(detail);
        add(panel,hero,gap);

        LinearLayout timer=card();
        timer.addView(text("זמן לעצמי",17,INK,true));
        timer.addView(text("חסימה מיידית, בכל מקום",12,MUTED,false));
        LinearLayout durations=row();
        for(int minutes:new int[]{15,30,60}){
            TextView duration=button(minutes==60?"שעה":minutes+" דקות",true,()->startBlock(minutes));
            weighted(durations,duration,minutes!=15,controlHeight);
        }
        add(timer,durations,6);add(panel,timer,gap);

        LinearLayout night=card();
        LinearLayout nightTitle=row();
        TextView nt=text("שקט בלילה",17,INK,true);
        nightTitle.addView(nt,new LinearLayout.LayoutParams(0,-2,1));
        TextView time=text("21:30 – 08:00",14,PRIMARY,true);
        time.setTextDirection(View.TEXT_DIRECTION_LTR);nightTitle.addView(time);
        night.addView(nightTitle);
        night.addView(text("עיר מגורים · ריק = חסימה בכל מקום",12,MUTED,false));
        LinearLayout cityRow=row();
        home=new EditText(this);
        home.setSingleLine(true);home.setTextSize(15);home.setTextColor(INK);home.setHintTextColor(MUTED);
        home.setHint("שם העיר בעברית");home.setText(guard.home());
        home.setContentDescription("עיר מגורים");
        home.setPadding(dp(10),0,dp(10),0);home.setBackground(round(BG,10,BORDER));
        home.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        home.setOnEditorActionListener((v,id,event)->{saveCity();return true;});
        cityRow.addView(home,new LinearLayout.LayoutParams(0,dp(controlHeight),1));
        TextView save=button("שמור",true,this::saveCity);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(72),dp(controlHeight));sp.setMarginStart(dp(6));cityRow.addView(save,sp);
        add(night,cityRow,5);
        cityStatus=text("",12,MUTED,false);add(night,cityStatus,4);
        add(panel,night,gap);

        LinearLayout permissions=card();
        permissions.addView(text("הרשאות וחיבור",17,INK,true));
        LinearLayout pr1=row(),pr2=row();
        phoneButton=button("טלפון",false,()->requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE},1));
        accessibilityButton=button("נגישות",false,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        locationButton=button("מיקום משוער",false,()->requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},2));
        backgroundButton=button("מיקום ברקע",false,this::backgroundPermission);
        weighted(pr1,phoneButton,false,controlHeight);weighted(pr1,accessibilityButton,true,controlHeight);
        weighted(pr2,locationButton,false,controlHeight);weighted(pr2,backgroundButton,true,controlHeight);
        add(permissions,pr1,5);add(permissions,pr2,5);
        add(permissions,text("ללא זיהוי מיקום, חסימת הלילה נשארת פעילה.",12,MUTED,false),4);
        add(panel,permissions,gap);
        TextView help=text("עזרה ובטיחות  ·  גרסה 1.2.5",12,PRIMARY,true);
        help.setGravity(Gravity.CENTER);help.setMinHeight(dp(38));help.setOnClickListener(v->showHelp());
        add(panel,help,0);

        // Scroll is a fallback for large accessibility fonts, landscape and the keyboard.
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(BG);scroll.addView(panel,new ScrollView.LayoutParams(-1,-2));
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                android.graphics.Insets ime=insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,ime.bottom));
                return WindowInsets.CONSUMED;
            }
            return insets;
        });
        if(Build.VERSION.SDK_INT<35)scroll.setFitsSystemWindows(true);
        setContentView(scroll);scroll.requestApplyInsets();panel.requestFocus();
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout card(){LinearLayout l=column();l.setBackground(round(WHITE,16,BORDER));l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));return l;}
    private void add(LinearLayout parent,View child,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(child,p);
    }
    private void weighted(LinearLayout parent,View child,boolean margin,int height){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(height),1);if(margin)p.setMarginStart(dp(6));parent.addView(child,p);
    }
    private GradientDrawable round(int color,int radius,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private TextView button(String label,boolean primary,Runnable action){
        Button t=new Button(this);t.setAllCaps(false);t.setText(label);t.setTextSize(14);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setTextColor(primary?WHITE:PRIMARY);t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);
        t.setMinHeight(0);t.setMinimumHeight(0);t.setMinWidth(0);t.setMinimumWidth(0);
        t.setPadding(dp(5),0,dp(5),0);t.setMaxLines(2);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22000000),round(primary?PRIMARY:SOFT,10,0),null));
        t.setOnClickListener(v->action.run());return t;
    }
    private void startBlock(int minutes){
        if(!enabled()||!phoneAllowed()){Toast.makeText(this,"יש לאפשר טלפון ונגישות תחילה",Toast.LENGTH_LONG).show();return;}
        new AlertDialog.Builder(this).setTitle("זמן לעצמי").setMessage("להפעיל חסימה למשך "+minutes+" דקות? שיחות יישארו זמינות.")
            .setNegativeButton("ביטול",null).setPositiveButton("התחל",(d,w)->{guard.start(minutes);updateStatus();}).show();
    }
    private void saveCity(){
        String c=home.getText().toString().trim();
        if(!c.isEmpty()&&GuardRules.cityKey(c).isEmpty()){home.setError("הזן שם עיר תקין");return;}
        if(c.isEmpty()&&!guard.home().isEmpty()){
            new AlertDialog.Builder(this).setMessage("להחזיר חסימת לילה בכל מקום?")
                .setNegativeButton("ביטול",null).setPositiveButton("אישור",(d,w)->storeCity("")).show();
        }else storeCity(c);
    }
    private void storeCity(String c){
        guard.home(c);home.setText(c);home.clearFocus();
        InputMethodManager keyboard=getSystemService(InputMethodManager.class);
        if(keyboard!=null)keyboard.hideSoftInputFromWindow(home.getWindowToken(),0);
        updateStatus();Toast.makeText(this,"ההגדרה נשמרה",Toast.LENGTH_SHORT).show();
    }
    private boolean phoneAllowed(){return checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED;}
    private boolean coarseAllowed(){return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private void backgroundPermission(){
        if(!coarseAllowed()){Toast.makeText(this,"אפשר תחילה מיקום משוער",Toast.LENGTH_LONG).show();return;}
        if(Build.VERSION.SDK_INT==29)requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},3);
        else if(Build.VERSION.SDK_INT>=30)startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
    }
    private void showHelp(){
        new AlertDialog.Builder(this).setTitle("עזרה ובטיחות")
            .setMessage("הפעל הרשאת טלפון ושירות נגישות. זיהוי החייגן מחייב גישה לחלונות דרך נגישות; האפליקציה משתמשת רק במזהה החבילה ולא קוראת טקסט או רכיבי מסך. בהגדרות נגישות הגדר קיצור דרך לכיבוי במקרה הצורך.\n\nלהגבלת הלילה לעיר, שמור את שם העיר בעברית והפעל מיקום משוער ומיקום ברקע (הרשאות ← מיקום ← אפשר כל הזמן). החסימה תתחיל עם זיהוי העיר בלילה. מרגע שחסימת הלילה הופעלה, היא נעולה עד 08:00 גם אם יוצאים מהעיר או מכבים את המיקום. כשאין זיהוי מיקום בלילה, החסימה מתחילה כברירת מחדל.\n\nבדוק ששיחות נכנסות ויוצאות פועלות. החסימה אינה בלתי ניתנת לעקיפה.")
            .setPositiveButton("הבנתי",null).show();
    }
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
        if(state==null)return;
        String city=NightService.currentCity();long remaining=guard.remaining();
        boolean phone=phoneAllowed(),access=enabled(),coarse=coarseAllowed(),background=CityTracker.allowed(this);
        boolean ready=phone&&access&&(guard.home().isEmpty()||background);
        state.setText(remaining>0?"נותרו "+((remaining+59999)/60000)+" דקות":ready?"מוכנים לשמור על הזמן":"נדרשת הגדרה");
        detail.setText(!phone||!access?"יש להשלים את הרשאות הטלפון והנגישות":!ready?"יש לאפשר מיקום ברקע":NightService.diagnostic);
        cityStatus.setText("נשמר: "+(guard.home().isEmpty()?"כל מקום":guard.home())+"  ·  זוהה: "+(city.isEmpty()?"לא ידוע":city));
        permissionLabel(phoneButton,"טלפון",phone);permissionLabel(accessibilityButton,"נגישות",access);
        permissionLabel(locationButton,"מיקום משוער",coarse);permissionLabel(backgroundButton,"מיקום ברקע",background);
    }
    private void permissionLabel(TextView button,String name,boolean ok){
        button.setText((ok?"✓  ":"○  ")+name);
        button.setTextColor(ok?PRIMARY:WARN);
        button.setContentDescription(name+(ok?" — מאושר":" — דורש אישור"));
    }
}
