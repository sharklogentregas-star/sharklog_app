package com.sharklog.entregas;

import android.app.Activity;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SharklogAlarmActivity extends Activity {
    private MediaPlayer player;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prepararTelaBloqueada();
        montarTela();
        iniciarAlarme();
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        pararAlarme();
        montarTela();
        iniciarAlarme();
    }

    private void prepararTelaBloqueada() {
        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        );
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
    }

    private void montarTela() {
        String title = getIntent().getStringExtra("title");
        String body = getIntent().getStringExtra("body");
        String mode = getIntent().getStringExtra("mode");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        int pad = (int) (28 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);
        layout.setBackgroundColor(0xFF071327);

        TextView heading = new TextView(this);
        heading.setText("🦈  SHARKLOG — NOVO CHAMADO");
        heading.setTextColor(0xFF67E8F9);
        heading.setTextSize(23);
        heading.setGravity(Gravity.CENTER);
        layout.addView(heading, new LinearLayout.LayoutParams(-1, -2));

        TextView contact = new TextView(this);
        contact.setText(title == null ? "Chamado recebido" : title);
        contact.setTextColor(0xFFFFFFFF);
        contact.setTextSize(28);
        contact.setGravity(Gravity.CENTER);
        contact.setPadding(0, pad, 0, pad / 2);
        layout.addView(contact, new LinearLayout.LayoutParams(-1, -2));

        TextView message = new TextView(this);
        message.setText(body == null ? "Verifique o WhatsApp." : body);
        message.setTextColor(0xFFDCE7F7);
        message.setTextSize(18);
        message.setGravity(Gravity.CENTER);
        layout.addView(message, new LinearLayout.LayoutParams(-1, -2));

        TextView modeLabel = new TextView(this);
        modeLabel.setText("Alarme " + ("noite".equals(mode) ? "noturno" : "diurno"));
        modeLabel.setTextColor(0xFF94A3B8);
        modeLabel.setTextSize(14);
        modeLabel.setGravity(Gravity.CENTER);
        modeLabel.setPadding(0, pad, 0, pad);
        layout.addView(modeLabel, new LinearLayout.LayoutParams(-1, -2));

        Button dismiss = new Button(this);
        dismiss.setText("DISPENSAR ALARME");
        dismiss.setTextSize(17);
        dismiss.setOnClickListener(v -> finish());
        layout.addView(dismiss, new LinearLayout.LayoutParams(-1, -2));

        setContentView(layout);
    }

    private void iniciarAlarme() {
        int volume = Math.max(1, Math.min(100, getIntent().getIntExtra("volume", 80)));
        boolean vibrate = getIntent().getBooleanExtra("vibrate", false);
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            if (uri != null) {
                player = new MediaPlayer();
                player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
                player.setDataSource(this, uri);
                player.setLooping(true);
                float level = volume / 100.0f;
                player.setVolume(level, level);
                player.setOnPreparedListener(MediaPlayer::start);
                player.prepareAsync();
            }
        } catch (Exception ignored) {
            // O alerta visual continua disponível mesmo sem toque padrão configurado.
        }

        if (vibrate) {
            try {
                vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (vibrator != null && vibrator.hasVibrator()) {
                    long[] pattern = {0, 700, 400, 700, 400};
                    if (Build.VERSION.SDK_INT >= 26) {
                        vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                    } else {
                        vibrator.vibrate(pattern, 0);
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    private void pararAlarme() {
        if (player != null) {
            try { if (player.isPlaying()) player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
        if (vibrator != null) {
            try { vibrator.cancel(); } catch (Exception ignored) {}
            vibrator = null;
        }
    }

    @Override
    protected void onDestroy() {
        pararAlarme();
        super.onDestroy();
    }
}
