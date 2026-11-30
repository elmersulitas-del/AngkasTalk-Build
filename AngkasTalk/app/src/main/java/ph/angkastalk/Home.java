package ph.angkastalk;

import android.Manifest;
import android.app.Activity;
import android.os.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.widget.*;
import android.view.View;
import java.security.SecureRandom;
import java.net.*;
import java.util.*;

public class Home extends Activity {
    final Handler handler = new Handler(Looper.getMainLooper());
    TextView status;
    EditText address, pin;
    final Runnable refresh = new Runnable() {
        public void run() { status.setText(Call.status); handler.postDelayed(this, 400); }
    };
    public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        int pad = (int)(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad,pad,pad,pad);
        scroll.addView(box); setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets bars = i.getInsets(android.view.WindowInsets.Type.systemBars());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return i;
        });
        TextView title = new TextView(this); title.setText("Angkas Talk"); title.setTextSize(30); box.addView(title);
        label(box,"Ikonekta ang helmet sa Bluetooth at i-on ang Calls. Sa Samsung, buksan ang password-protected hotspot. Ikonekta rito ang Infinix.");
        button(box,"Host sa phone na may hotspot",v -> start(true));
        label(box,"Sa kabilang phone, ilagay ang hotspot IP at code na makikita sa host.");
        address = new EditText(this); address.setSingleLine(); address.setHint("Hotspot IPv4 address"); box.addView(address);
        pin = new EditText(this); pin.setInputType(2); pin.setHint("6-digit code"); box.addView(pin);
        button(box,"Join intercom",v -> start(false));
        status = new TextView(this); status.setTextSize(18); box.addView(status);
        button(box,"End intercom",v -> stopService(new Intent(this,Call.class)));
    }
    void label(LinearLayout b,String s){TextView t=new TextView(this);t.setText(s);b.addView(t);}
    void button(LinearLayout b,String s,View.OnClickListener l){Button t=new Button(this);t.setText(s);t.setOnClickListener(l);b.addView(t);}
    void start(boolean host){
        String[] perms={Manifest.permission.RECORD_AUDIO, Manifest.permission.BLUETOOTH_CONNECT};
        for(String p:perms) if(checkSelfPermission(p)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(perms,1); Toast.makeText(this,"Pagka-allow, pindutin ulit ang Host o Join.",Toast.LENGTH_LONG).show(); return;
        }
        String ip=address.getText().toString().trim(), code=pin.getText().toString().trim();
        if(!host && (!android.util.Patterns.IP_ADDRESS.matcher(ip).matches() || !ip.contains(".") || !code.matches("[0-9]{6}"))){
            Toast.makeText(this,"Tingnan ang IPv4 address at 6-digit code.",Toast.LENGTH_LONG).show();return;
        }
        if(host) code=String.format(Locale.US,"%06d",new SecureRandom().nextInt(1000000));
        startForegroundService(new Intent(this,Call.class).putExtra("host",host).putExtra("ip",ip).putExtra("pin",code));
    }
    static String ips() throws SocketException {
        List<String> ips=new ArrayList<>();
        for(NetworkInterface n:Collections.list(NetworkInterface.getNetworkInterfaces()))
            for(InetAddress a:Collections.list(n.getInetAddresses()))
                if(a instanceof Inet4Address && a.isSiteLocalAddress()) ips.add(a.getHostAddress());
        return android.text.TextUtils.join(" / ",ips);
    }
    protected void onResume(){super.onResume();refresh.run();}
    protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
}
