package il.nightphone.guard;
import java.util.List;
public final class PhoneWindowPolicy {
    private PhoneWindowPolicy(){}
    public static final class Window {
        final String pkg; final int layer; final boolean focused;
        public Window(String pkg,int layer,boolean focused){this.pkg=pkg;this.layer=layer;this.focused=focused;}
    }
    static boolean phone(String pkg,String dialer){
        if(pkg==null||pkg.isEmpty())return false;
        return pkg.equals(dialer)||pkg.equals("com.samsung.android.dialer")
            ||pkg.equals("com.samsung.android.incallui")||pkg.equals("com.android.incallui")
            ||pkg.equals("com.android.server.telecom")||pkg.equals("com.android.phone")||pkg.equals("com.android.dialer");
    }
    public static boolean dialerInForeground(List<Window> windows,String defaultDialer){
        Window top=null;
        for(Window w:windows)if(top==null||w.layer>top.layer)top=w;
        if(top==null||!phone(top.pkg,defaultDialer))return false;
        // Conservative when split screen, an unknown window or another interactive app is present:
        // removing a full-screen overlay would also expose that other application.
        for(Window w:windows)if(!phone(w.pkg,defaultDialer))return false;
        return true;
    }
}
