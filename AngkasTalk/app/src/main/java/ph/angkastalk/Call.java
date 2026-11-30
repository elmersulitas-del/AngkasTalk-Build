package ph.angkastalk;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import java.io.*;
import java.net.*;

public class Call extends Service {
    static volatile String status="Handa na.";
    static final int PORT=37852, RATE=16000, FRAME=640;
    volatile boolean ended;
    Socket peer;
    ServerSocket listener;
    Thread worker;
    AudioManager manager;
    PowerManager.WakeLock wake;
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent i,int flags,int id){
        if(worker!=null || i==null) return START_NOT_STICKY;
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("call","Intercom",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,"call").setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Angkas Talk").setContentText("Buksan para makita o tapusin ang intercom.")
            .setContentIntent(open).setOngoing(true).build());
        wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"AngkasTalk:call");
        wake.acquire();
        manager=getSystemService(AudioManager.class);
        status="Kumokonekta…";
        worker=new Thread(()->runSession(i)); worker.start();
        return START_NOT_STICKY;
    }
    synchronized void own(Socket s) throws IOException {
        if(ended){s.close();throw new IOException("Natapos ang session.");}
        peer=s;
    }
    synchronized void own(ServerSocket s) throws IOException {
        if(ended){s.close();throw new IOException("Natapos ang session.");}
        listener=s;
    }
    synchronized void closeNetwork(){
        try{if(listener!=null)listener.close();}catch(IOException ignored){}
        try{if(peer!=null)peer.close();}catch(IOException ignored){}
    }
    Socket connect(Intent i) throws Exception {
        String pin=i.getStringExtra("pin");
        if(i.getBooleanExtra("host",false)){
            ServerSocket server=new ServerSocket(); own(server); server.setReuseAddress(true);
            server.bind(new InetSocketAddress(PORT));
            status="Naghihintay ng kasama.\nIP: "+Home.ips()+"\nCode: "+pin;
            while(!ended){
                Socket s=server.accept(); own(s);
                try {
                    s.setSoTimeout(4000);
                    boolean ok=pin.equals(new DataInputStream(s.getInputStream()).readUTF());
                    new DataOutputStream(s.getOutputStream()).writeBoolean(ok);
                    if(ok){server.close();return s;}
                } catch(IOException ignored){}
                s.close();
            }
            throw new EOFException();
        }
        InetAddress host=InetAddress.getByName(i.getStringExtra("ip"));
        if(!host.isSiteLocalAddress())throw new IOException("Gamitin ang private IPv4 ng hotspot.");
        Socket s=new Socket();own(s);s.connect(new InetSocketAddress(host,PORT),6000);s.setSoTimeout(6000);
        new DataOutputStream(s.getOutputStream()).writeUTF(pin);
        if(!new DataInputStream(s.getInputStream()).readBoolean())throw new IOException("Maling pairing code.");
        return s;
    }
    static boolean helmet(AudioDeviceInfo d){
        return d!=null && (d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_SCO || d.getType()==AudioDeviceInfo.TYPE_BLE_HEADSET);
    }
    void route() throws Exception {
        manager.setMode(AudioManager.MODE_IN_COMMUNICATION);
        for(AudioDeviceInfo d:manager.getAvailableCommunicationDevices()) if(helmet(d) && manager.setCommunicationDevice(d)){
            for(int n=0;n<50 && !ended;n++){
                if(helmet(manager.getCommunicationDevice()))return;
                Thread.sleep(100);
            }
        }
        throw new IOException("Walang Bluetooth call audio. Ikonekta ang headset at i-on ang Calls.");
    }
    void runSession(Intent i){
        AudioRecord mic=null; AudioTrack out=null; Thread sender=null;
        try{
            Socket s=connect(i);s.setTcpNoDelay(true);s.setSoTimeout(15000);
            status="Ikinokonekta ang headset…";route();
            int mono=AudioFormat.CHANNEL_IN_MONO, pcm=AudioFormat.ENCODING_PCM_16BIT;
            mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION,RATE,mono,pcm,
                Math.max(FRAME*4,AudioRecord.getMinBufferSize(RATE,mono,pcm)));
            int channel=AudioFormat.CHANNEL_OUT_MONO;
            out=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE).setEncoding(pcm).setChannelMask(channel).build())
                .setBufferSizeInBytes(Math.max(FRAME*4,AudioTrack.getMinBufferSize(RATE,channel,pcm))).build();
            mic.startRecording();out.play();
            OutputStream wire=s.getOutputStream();
            final AudioRecord input=mic;
            sender=new Thread(()->{
                byte[] frame=new byte[FRAME];
                try{
                    while(!ended && !s.isClosed()){
                        int n=input.read(frame,0,frame.length);
                        if(n<=0 || !helmet(input.getRoutedDevice()) || !helmet(manager.getCommunicationDevice()))
                            throw new IOException("Nawala ang helmet mic.");
                        wire.write(frame,0,n);
                    }
                }catch(Exception e){try{s.close();}catch(IOException ignored){}}
            });
            sender.start();
            DataInputStream wireIn=new DataInputStream(s.getInputStream());
            byte[] frame=new byte[FRAME];
            while(!ended){
                wireIn.readFully(frame);
                if(!helmet(manager.getCommunicationDevice()))throw new IOException("Nawala ang Bluetooth headset.");
                if(out.write(frame,0,FRAME)!=FRAME)throw new IOException("Hindi mag-play ang helmet audio.");
                status="Magkausap na kayo • Bluetooth";
            }
        } catch(Exception e){
            if(!ended)status="Naputol ang koneksyon. Tingnan ang hotspot at Bluetooth Calls, tapos mag-Host at Join ulit.\n"+
                (e.getMessage()==null?"":e.getMessage());
        }finally{
            closeNetwork();
            if(mic!=null){try{mic.stop();}catch(IllegalStateException ignored){}}
            if(sender!=null)try{sender.join();}catch(InterruptedException ignored){}
            if(mic!=null)mic.release();
            if(out!=null)out.release();
            manager.clearCommunicationDevice();manager.setMode(AudioManager.MODE_NORMAL);
            if(wake.isHeld())wake.release();
            stopSelf();
        }
    }
    public void onDestroy(){
        ended=true;closeNetwork();
        if(!status.startsWith("Naputol"))status="Tapos na ang intercom.";
        super.onDestroy();
    }
}
