package com.example.scanner;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;

public class DiagnosticsActivity extends Activity {
    private TextView status;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { render(); handler.postDelayed(this,1000); }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = (int)(20*getResources().getDisplayMetrics().density);
        root.setPadding(p,p,p,p);
        root.setBackgroundColor(Color.rgb(20,25,32));
        TextView title = new TextView(this);
        title.setText("Сканер 1.1"); title.setTextColor(Color.WHITE); title.setTextSize(26);
        root.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText("DJI SDK · діагностика власного підключення");
        subtitle.setTextColor(0xff59d38e); subtitle.setTextSize(18); root.addView(subtitle);
        status = new TextView(this); status.setTextColor(Color.WHITE); status.setTextSize(18);
        ScrollView scroll = new ScrollView(this); scroll.addView(status);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout buttons = new LinearLayout(this); buttons.setGravity(Gravity.CENTER_VERTICAL);
        Button refresh = new Button(this); refresh.setText("Оновити");
        refresh.setOnClickListener(v -> { ((ScannerApp)getApplication()).retryRegistration(); render(); });
        buttons.addView(refresh,new LinearLayout.LayoutParams(0,-2,1));
        Button wifi = new Button(this); wifi.setText("Wi-Fi");
        wifi.setOnClickListener(v -> startActivity(new Intent(this,MainActivity.class)));
        buttons.addView(wifi,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(buttons);
        setContentView(root);
        render();
    }
    private void render() {
        ScannerApp app = (ScannerApp)getApplication();
        status.setText("\nSDK: "+app.sdkStatus+"\n\nРеєстрація: "+app.registration+
            "\n\nВласне з’єднання: "+app.connection+
            "\n\nНезалежне сканування спектра: не підтримується цією версією.\nЧастота, RSSI та напрямок: недоступні в цьому режимі.");
    }
    @Override protected void onStart() { super.onStart(); handler.post(tick); }
    @Override protected void onStop() { handler.removeCallbacks(tick); super.onStop(); }
}
