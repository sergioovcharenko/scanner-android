package com.example.scanner;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.Editable;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private WifiManager wifi;
    private TextView status, count;
    private LinearLayout results, custom;
    private EditText from, to;
    private final List<ScanResult> data = new ArrayList<>();
    private int selected = 3;
    private boolean registered = false;
    private static final int PERMISSION = 10;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (WifiManager.SCAN_RESULTS_AVAILABLE_ACTION.equals(i.getAction())) {
                boolean fresh = i.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false);
                load(fresh ? "Результати оновлено" : "Нових результатів немає; показано кеш");
            }
        }
    };
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String s, int size) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE); return t; }
    private LinearLayout horizontal() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(android.view.Gravity.CENTER_VERTICAL); return l; }
    private LinearLayout vertical() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        wifi = (WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        LinearLayout root = vertical(); root.setPadding(dp(18),dp(12),dp(18),dp(12)); root.setBackgroundColor(Color.rgb(20,25,32));
        LinearLayout header = horizontal();
        TextView title = text("Сканер 1.0",25); header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button refresh = new Button(this); refresh.setText("Оновити"); refresh.setOnClickListener(v -> scan()); header.addView(refresh); root.addView(header);
        RadioGroup bands = new RadioGroup(this); bands.setOrientation(RadioGroup.HORIZONTAL);
        String[] names = {"2.4 ГГц","5.1 ГГц","5.8 ГГц","Усі","Власний"};
        for (int i=0;i<names.length;i++) { RadioButton rb = new RadioButton(this); rb.setId(100+i); rb.setText(names[i]); bands.addView(rb,new RadioGroup.LayoutParams(0,-2,1)); }
        bands.check(103); root.addView(bands);
        custom = horizontal(); from = field("2400"); to = field("5850"); custom.addView(text("Від, МГц",14)); custom.addView(from,new LinearLayout.LayoutParams(0,-2,1)); custom.addView(text("До, МГц",14)); custom.addView(to,new LinearLayout.LayoutParams(0,-2,1)); root.addView(custom); custom.setVisibility(View.GONE);
        status = text("Натисніть «Оновити» для пошуку Wi-Fi",14); root.addView(status);
        count = text("Мереж: 0",16); root.addView(count);
        ScrollView scroll = new ScrollView(this); results = vertical(); scroll.addView(results); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        TextView footer = text("Wi-Fi • не аналізатор радіоспектра",12); footer.setTextColor(0xffaab3c0); root.addView(footer); setContentView(root);
        bands.setOnCheckedChangeListener((g,id) -> { selected=id-100; custom.setVisibility(selected==4?View.VISIBLE:View.GONE); render(); });
        TextWatcher watcher = new TextWatcher(){ public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int a,int b,int c){ render(); } public void afterTextChanged(Editable e){} };
        from.addTextChangedListener(watcher); to.addTextChangedListener(watcher);
    }
    private EditText field(String value) { EditText e = new EditText(this); e.setInputType(InputType.TYPE_CLASS_NUMBER); e.setSingleLine(true); e.setText(value); return e; }
    @Override protected void onStart() { super.onStart(); if(!registered){ registerReceiver(receiver,new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)); registered=true; } }
    @Override protected void onStop() { if(registered){ unregisterReceiver(receiver); registered=false; } super.onStop(); }
    private boolean allowed(){ return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED; }
    private void scan(){
        if(wifi==null){ status.setText("Wi-Fi API недоступний"); return; }
        if(!wifi.isWifiEnabled()){ status.setText("Увімкніть Wi-Fi у налаштуваннях Android"); return; }
        if(!allowed()){ requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},PERMISSION); return; }
        try{ if(wifi.startScan()){ status.setText("Сканування Wi-Fi…"); } else { load("Android не дозволив нове сканування; показано кеш"); } }
        catch(SecurityException ex){ status.setText("Перевірте дозволи та увімкнення геолокації"); }
        catch(RuntimeException ex){ status.setText("Сканування недоступне: "+ex.getClass().getSimpleName()); }
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){ super.onRequestPermissionsResult(r,p,g); if(r==PERMISSION){ if(allowed())scan(); else status.setText("Для сканування Android вимагає дозвіл на точну геолокацію"); } }
    private void load(String message){
        if(!allowed() || wifi==null)return;
        try { List<ScanResult> list=wifi.getScanResults(); data.clear(); if(list!=null)data.addAll(list); data.sort((a,b)->Integer.compare(b.level,a.level)); status.setText(message); render(); }
        catch(RuntimeException ex){ status.setText("Не вдалося отримати результати Wi-Fi"); }
    }
    private boolean matches(int f){ switch(selected){ case 0:return f>=2400&&f<=2484;case 1:return f>=5150&&f<=5250;case 2:return f>=5725&&f<=5850;case 4:try{int a=Integer.parseInt(from.getText().toString()), b=Integer.parseInt(to.getText().toString());return a<=b&&f>=a&&f<=b;}catch(NumberFormatException e){return false;} default:return true;} }
    private void render(){
        if(results==null)return; results.removeAllViews(); int n=0;
        for(ScanResult s:data){ if(!matches(s.frequency))continue; n++;
            LinearLayout row=horizontal(); row.setPadding(0,dp(7),0,dp(7));
            TextView name=text((s.SSID==null||s.SSID.isEmpty())?"Прихована мережа":s.SSID,16); row.addView(name,new LinearLayout.LayoutParams(0,-2,2));
            row.addView(text(s.frequency+" МГц",15),new LinearLayout.LayoutParams(0,-2,1));
            TextView signal=text(s.level+" dBm",16); signal.setTextColor(s.level>=-65?0xff59d38e:s.level>=-80?0xffffc35c:0xffef7777); row.addView(signal,new LinearLayout.LayoutParams(dp(100),-2));
            results.addView(row); View line=new View(this); line.setBackgroundColor(0xff303943); results.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
        }
        count.setText("Мереж: "+n);
    }
}
