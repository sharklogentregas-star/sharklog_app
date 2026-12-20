package com.sharklog.entregas;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SharklogActionReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }

        String action = intent.getAction();
        if (SharklogAlarmPlugin.ACTION_STOP_ALARM.equals(action)) {
            SharklogAlarmPlugin.prefs(context).edit()
                    .putLong("alarme_silenciado_em", System.currentTimeMillis())
                    .apply();
            return;
        }

        if (action != null && !action.isEmpty()) {
            SharklogAlarmPlugin.prefs(context).edit()
                    .putString("atalho_pendente", action)
                    .apply();
        }
    }
}
