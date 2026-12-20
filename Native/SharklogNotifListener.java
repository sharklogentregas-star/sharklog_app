package com.sharklog.entregas;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.Normalizer;
import java.util.Locale;

public class SharklogNotifListener extends NotificationListenerService {
    private long lastAlertAt = 0L;
    private String lastAlertKey = "";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String packageName = sbn.getPackageName();
        if (!"com.whatsapp".equals(packageName) && !"com.whatsapp.w4b".equals(packageName)) return;

        try {
            JSONObject config = new JSONObject(SharklogAlarmPlugin.prefs(this)
                .getString("alarme_config", "{}"));
            if (!config.optBoolean("ativo", true)) return;

            Notification notification = sbn.getNotification();
            if (notification == null || notification.extras == null) return;
            CharSequence titleValue = notification.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence textValue = notification.extras.getCharSequence(Notification.EXTRA_TEXT);
            String title = titleValue == null ? "WhatsApp" : titleValue.toString();
            String body = textValue == null ? "Novo chamado recebido." : textValue.toString();
            if (!contatoMonitorado(config.optJSONArray("contatos"), title)) return;

            long now = System.currentTimeMillis();
            String key = packageName + "|" + title + "|" + body;
            if (key.equals(lastAlertKey) && now - lastAlertAt < 15000L) return;
            lastAlertKey = key;
            lastAlertAt = now;

            boolean night = isNight(config.optString("noiteIni", "18:00"), config.optString("noiteFim", "06:00"));
            JSONObject modeConfig = config.optJSONObject(night ? "noite" : "dia");
            int volume = modeConfig == null ? (night ? 100 : 80) : modeConfig.optInt("vol", night ? 100 : 80);
            boolean vibrate = modeConfig != null && modeConfig.optBoolean("vib", night);
            SharklogAlarmSupport.disparar(this, title, body, night ? "noite" : "dia", volume, vibrate);
        } catch (Exception ignored) {
            // Notificações de outros formatos não devem interromper o serviço do Android.
        }
    }

    private boolean contatoMonitorado(JSONArray contacts, String title) {
        if (contacts == null || contacts.length() == 0) return false;
        String normalizedTitle = normalizar(title);
        for (int i = 0; i < contacts.length(); i++) {
            String contact = normalizar(contacts.optString(i, ""));
            if (!contact.isEmpty() && normalizedTitle.contains(contact)) return true;
        }
        return false;
    }

    private String normalizar(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim();
    }

    private boolean isNight(String start, String end) {
        String now = new java.text.SimpleDateFormat("HH:mm", Locale.ROOT).format(new java.util.Date());
        if (start.compareTo(end) < 0) return now.compareTo(start) >= 0 && now.compareTo(end) < 0;
        return now.compareTo(start) >= 0 || now.compareTo(end) < 0;
    }
}
