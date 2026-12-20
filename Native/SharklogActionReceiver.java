package com.sharklog.entregas;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SharklogActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getStringExtra("sharklog_action");
        if (action == null || !(action.equals("hospital") || action.equals("avulsa") || action.equals("lanchonete"))) return;
        SharklogAlarmPlugin.prefs(context).edit().putString("atalho_pendente", action).apply();
        Intent open = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (open == null) open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        context.startActivity(open);
    }
}
