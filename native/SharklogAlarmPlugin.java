package com.sharklog.entregas;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "SharklogAlarm")
public class SharklogAlarmPlugin extends Plugin {

    private static final String SETTING_ENABLED_LISTENERS = "enabled_notification_listeners";

    @PluginMethod
    public void isListenerEnabled(PluginCall call) {
        JSObject result = new JSObject();
        result.put("enabled", isNotificationListenerEnabled());
        call.resolve(result);
    }

    @PluginMethod
    public void openListenerSettings(PluginCall call) {
        try {
            Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Falha ao abrir configurações de notificação", e);
        }
    }

    @PluginMethod
    public void canUseFullScreenIntent(PluginCall call) {
        boolean allowed = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            NotificationManager nm = (NotificationManager) getContext().getSystemService(Context.NOTIFICATION_SERVICE);
            allowed = nm != null && nm.canUseFullScreenIntent();
        }
        JSObject result = new JSObject();
        result.put("allowed", allowed);
        call.resolve(result);
    }

    @PluginMethod
    public void openFullScreenIntentSettings(PluginCall call) {
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                intent = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
                intent.setData(Uri.parse("package:" + getContext().getPackageName()));
            } else {
                intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + getContext().getPackageName()));
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Falha ao abrir permissão de tela cheia", e);
        }
    }

    @PluginMethod
    public void isIgnoringBatteryOptimizations(PluginCall call) {
        boolean ignoring = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
            ignoring = pm != null && pm.isIgnoringBatteryOptimizations(getContext().getPackageName());
        }
        JSObject result = new JSObject();
        result.put("ignoring", ignoring);
        call.resolve(result);
    }

    @PluginMethod
    public void requestIgnoreBatteryOptimizations(PluginCall call) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(Uri.parse("package:" + getContext().getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(intent);
            }
            call.resolve();
        } catch (Exception e) {
            call.reject("Falha ao solicitar exceção de bateria", e);
        }
    }

    @PluginMethod
    public void triggerAlarm(PluginCall call) {
        String title = call.getString("title", "Novo chamado Sharklog");
        String body = call.getString("body", "Verifique o despacho hospitalar.");
        String source = call.getString("source", "whatsapp");

        try {
            Intent intent = new Intent(getContext(), SharklogAlarmActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            intent.putExtra("title", title);
            intent.putExtra("body", body);
            intent.putExtra("source", source);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Falha ao disparar alarme", e);
        }
    }

    @PluginMethod
    public void stopAlarm(PluginCall call) {
        try {
            Intent intent = new Intent(getContext(), SharklogActionReceiver.class);
            intent.setAction("com.sharklog.entregas.STOP_ALARM");
            getContext().sendBroadcast(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Falha ao parar alarme", e);
        }
    }

    private boolean isNotificationListenerEnabled() {
        Context context = getContext();
        if (context == null) {
            return false;
        }
        ContentResolver resolver = context.getContentResolver();
        String listeners = Settings.Secure.getString(resolver, SETTING_ENABLED_LISTENERS);
        if (TextUtils.isEmpty(listeners)) {
            return false;
        }

        String packageName = context.getPackageName();
        String[] entries = listeners.split(":");
        for (String entry : entries) {
            ComponentName component = ComponentName.unflattenFromString(entry);
            if (component != null && TextUtils.equals(component.getPackageName(), packageName)) {
                return true;
            }
        }
        return false;
    }
}
