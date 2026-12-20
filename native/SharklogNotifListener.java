package com.sharklog.entregas;

import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

public class SharklogNotifListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) {
            return;
        }

        String pkg = sbn.getPackageName();
        if (TextUtils.isEmpty(pkg)) {
            return;
        }

        Bundle extras = sbn.getNotification() != null ? sbn.getNotification().extras : null;
        String title = extras != null ? String.valueOf(extras.getCharSequence("android.title", "")) : "";
        String text = extras != null ? String.valueOf(extras.getCharSequence("android.text", "")) : "";
        String combined = (title + " " + text).toLowerCase(Locale.ROOT).trim();

        boolean enabled = SharklogAlarmPlugin.prefs(this).getBoolean("alarm_enabled", true);
        if (!enabled) {
            return;
        }

        String rawConfig = SharklogAlarmPlugin.prefs(this).getString("alarm_config_json", "{}");
        boolean matchedPackage = false;
        boolean matchedKeyword = false;

        try {
            JSONObject config = new JSONObject(rawConfig);
            JSONArray packages = config.optJSONArray("packages");
            if (packages != null) {
                for (int i = 0; i < packages.length(); i++) {
                    String allowedPkg = packages.optString(i, "");
                    if (!TextUtils.isEmpty(allowedPkg) && pkg.equalsIgnoreCase(allowedPkg)) {
                        matchedPackage = true;
                        break;
                    }
                }
            }

            JSONArray keywords = config.optJSONArray("keywords");
            if (keywords != null && keywords.length() > 0) {
                for (int i = 0; i < keywords.length(); i++) {
                    String kw = keywords.optString(i, "").toLowerCase(Locale.ROOT).trim();
                    if (!TextUtils.isEmpty(kw) && combined.contains(kw)) {
                        matchedKeyword = true;
                        break;
                    }
                }
            } else {
                matchedKeyword = true;
            }
        } catch (Exception ignored) {
            matchedPackage = pkg.contains("whatsapp");
            matchedKeyword = combined.contains("plantao")
                    || combined.contains("chamado")
                    || combined.contains("hemosc")
                    || combined.contains("hospital");
        }

        if (!matchedPackage && !pkg.contains("whatsapp")) {
            return;
        }
        if (!matchedKeyword) {
            return;
        }

        SharklogAlarmPlugin.prefs(this).edit()
                .putString("ultimo_alerta_pkg", pkg)
                .putString("ultimo_alerta_titulo", title)
                .putString("ultimo_alerta_texto", text)
                .putLong("ultimo_alerta_ts", System.currentTimeMillis())
                .apply();

        Intent intent = new Intent(this, SharklogAlarmActivity.class);
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
        );
        intent.putExtra("title", TextUtils.isEmpty(title) ? "Novo chamado Sharklog" : title);
        intent.putExtra("body", TextUtils.isEmpty(text) ? "Notificacao recebida no WhatsApp." : text);
        intent.putExtra("source", pkg);
        startActivity(intent);
    }
}
