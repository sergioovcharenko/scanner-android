package com.example.scanner;

import android.app.Application;
import android.content.Context;
import dji.v5.common.error.IDJIError;
import dji.v5.common.register.DJISDKInitEvent;
import dji.v5.manager.SDKManager;
import dji.v5.manager.interfaces.SDKManagerCallback;

public class ScannerApp extends Application {
    volatile String sdkStatus = "Ініціалізація SDK";
    volatile String registration = "Ще не підтверджено";
    volatile String connection = "Не підтверджено";
    volatile boolean initialized = false;
    private boolean helperReady;
    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        try { com.cySdkyc.clx.Helper.install(this); helperReady = true; }
        catch (Throwable e) { sdkStatus = "Помилка завантаження SDK: " + e.getClass().getSimpleName(); }
    }
    @Override public void onCreate() {
        super.onCreate();
        if (!helperReady) return;
        try {
            SDKManager.getInstance().init(this, new SDKManagerCallback() {
                public void onInitProcess(DJISDKInitEvent event, int progress) {
                    sdkStatus = "Ініціалізація: " + String.valueOf(event);
                    if (event == DJISDKInitEvent.INITIALIZE_COMPLETE) {
                        initialized = true;
                        sdkStatus = "SDK ініціалізовано";
                        retryRegistration();
                    }
                }
                public void onRegisterSuccess() { registration = "Успішно"; }
                public void onRegisterFailure(IDJIError error) { registration = "Помилка: " + String.valueOf(error); }
                public void onProductConnect(int id) { connection = "Обладнання підключено"; }
                public void onProductDisconnect(int id) { connection = "Обладнання відключено"; }
                public void onProductChanged(int id) { connection = "Зміна обладнання; перевіряється"; }
                public void onRemoteServerStateUpdated(dji.open.pilot.client.manager.ServerState state) { android.util.Log.i("ScannerSDK", "Remote service: " + String.valueOf(state)); }
                public void onRemoteServerCompatibleError(IDJIError error) { registration = "Помилка сумісності сервера DJI: " + String.valueOf(error); }
                public void onDatabaseDownloadProgress(long current, long total) { }
            });
        } catch (Throwable e) { sdkStatus = "Помилка SDK: " + e.getClass().getSimpleName(); }
    }
    public void retryRegistration() {
        if (!initialized) return;
        try {
            if (SDKManager.getInstance().isRegistered()) { registration = "Успішно"; return; }
            registration = "Перевірка App Key";
            SDKManager.getInstance().registerApp();
        } catch (Throwable e) { registration = "Помилка: " + e.getClass().getSimpleName(); }
    }
}
