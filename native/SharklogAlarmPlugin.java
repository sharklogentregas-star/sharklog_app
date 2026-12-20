package com.sharklog.entregas;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

@CapacitorPlugin(name = "SharklogAlarm")
public class SharklogAlarmPlugin extends Plugin {
    static final String PREFS = "sharklog_native";

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @PluginMethod
    public void salvarConfig(PluginCall call) {
        String json = call.getString("json", "{}");
        try {
            new JSONObject(json);
            prefs(getContext()).edit().putString("alarme_config", json).apply();
            call.resolve();
        } catch (Exception e) {
            call.reject("Configuração do alarme inválida.", "SHARKLOG_CONFIG", e);
        }
    }

    @PluginMethod
    public void abrirAcessoNotificacoes(PluginCall call) {
        try {
            Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Não foi possível abrir as permissões de notificações.", "SHARKLOG_SETTINGS", e);
        }
    }

    @PluginMethod
    public void abrirBateria(PluginCall call) {
        try {
            Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Não foi possível abrir as opções de bateria.", "SHARKLOG_SETTINGS", e);
        }
    }

    @PluginMethod
    public void abrirPermissaoTelaCheia(PluginCall call) {
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= 34) {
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
            call.reject("Não foi possível abrir a permissão de tela cheia.", "SHARKLOG_SETTINGS", e);
        }
    }

    @PluginMethod
    public void acessoAtivo(PluginCall call) {
        String enabled = Settings.Secure.getString(
            getContext().getContentResolver(), Settings.Secure.ENABLED_NOTIFICATION_LISTENERS
        );
        boolean active = enabled != null && enabled.contains(getContext().getPackageName());
        JSObject result = new JSObject();
        result.put("ativo", active);
        call.resolve(result);
    }

    @PluginMethod
    public void testar(PluginCall call) {
        String mode = call.getString("modo", "dia");
        try {
            JSONObject config = new JSONObject(prefs(getContext()).getString("alarme_config", "{}"));
            JSONObject modeConfig = config.optJSONObject("noite");
            if (!"noite".equalsIgnoreCase(mode)) {
                modeConfig = config.optJSONObject("dia");
                mode = "dia";
            }
            int volume = modeConfig == null ? 80 : modeConfig.optInt("vol", 80);
            boolean vibrate = modeConfig == null || modeConfig.optBoolean("vib", false);
            SharklogAlarmSupport.disparar(getContext(), "TESTE SHARKLOG", "Alarme de teste — modo " + mode, mode, volume, vibrate);
            call.resolve();
        } catch (Exception e) {
            call.reject("Não foi possível iniciar o teste do alarme.", "SHARKLOG_ALARM", e);
        }
    }

    @PluginMethod
    public void salvarDownload(PluginCall call) {
        String name = call.getString("nome", "sharklog_arquivo");
        String mime = call.getString("mime", "application/octet-stream");
        String encoded = call.getString("base64", "");
        try {
            byte[] bytes = Base64.decode(encoded, Base64.DEFAULT);
            Context context = getContext();
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                values.put(MediaStore.Downloads.MIME_TYPE, mime);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                values.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IllegalStateException("O Android não criou o arquivo em Downloads.");
                try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                    if (out == null) throw new IllegalStateException("Não foi possível gravar o arquivo.");
                    out.write(bytes);
                    out.flush();
                }
                ContentValues done = new ContentValues();
                done.put(MediaStore.Downloads.IS_PENDING, 0);
                context.getContentResolver().update(uri, done, null, null);
            } else {
                File dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (dir == null) throw new IllegalStateException("Pasta Downloads indisponível.");
                if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Não foi possível criar a pasta Downloads.");
                File file = new File(dir, name);
                try (FileOutputStream out = new FileOutputStream(file)) {
                    out.write(bytes);
                    out.flush();
                }
            }
            call.resolve();
        } catch (Exception e) {
            call.reject("Falha ao salvar o arquivo: " + e.getMessage(), "SHARKLOG_FILE", e);
        }
    }

    @PluginMethod
    public void ativarAtalhos(PluginCall call) {
        prefs(getContext()).edit().putBoolean("atalhos_ativos", true).apply();
        postarAtalhos(getContext());
        call.resolve();
    }

    @PluginMethod
    public void desativarAtalhos(PluginCall call) {
        prefs(getContext()).edit().putBoolean("atalhos_ativos", false).apply();
        android.app.NotificationManager manager = (android.app.NotificationManager)
            getContext().getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(7701);
        call.resolve();
    }

    @PluginMethod
    public void atalhoPendente(PluginCall call) {
        SharedPreferences p = prefs(getContext());
        String action = p.getString("atalho_pendente", "");
        p.edit().remove("atalho_pendente").apply();
        JSObject result = new JSObject();
        result.put("acao", action);
        call.resolve(result);
    }

    static void postarAtalhos(Context context) {
        if (!prefs(context).getBoolean("atalhos_ativos", false)) return;
        if (Build.VERSION.SDK_INT >= 26) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(
                "sharklog_atalhos", "Sharklog — atalhos", android.app.NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Atalhos rápidos para registrar serviços no Sharklog.");
            android.app.NotificationManager nm = (android.app.NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(channel);
        }

        int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
        Intent open = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (open == null) open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        android.app.PendingIntent content = android.app.PendingIntent.getActivity(context, 7700, open, flags);

        android.app.Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new android.app.Notification.Builder(context, "sharklog_atalhos")
            : new android.app.Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Sharklog Entregas")
            .setContentText("Registrar rapidamente: Hospital, Avulsa ou Lanchonete")
            .setContentIntent(content)
            .setOngoing(true)
            .setAutoCancel(false);

        addShortcut(context, builder, "+ Hospital", "hospital", 7701, flags);
        addShortcut(context, builder, "+ Avulsa", "avulsa", 7702, flags);
        addShortcut(context, builder, "+ Lanchonete", "lanchonete", 7703, flags);

        android.app.NotificationManager manager = (android.app.NotificationManager)
            context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(7701, builder.build());
    }

    private static void addShortcut(Context context, android.app.Notification.Builder builder,
                                    String label, String action, int requestCode, int flags) {
        Intent intent = new Intent(context, SharklogActionReceiver.class);
        intent.setAction("com.sharklog.entregas.ACTION_" + action.toUpperCase());
        intent.putExtra("sharklog_action", action);
        android.app.PendingIntent pending = android.app.PendingIntent.getBroadcast(context, requestCode, intent, flags);
        builder.addAction(android.R.drawable.ic_input_add, label, pending);
    }
}
