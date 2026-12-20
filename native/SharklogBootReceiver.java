package com.sharklog.entregas;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SharklogBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharklogAlarmPlugin.postarAtalhos(context);
        }
    }
}
