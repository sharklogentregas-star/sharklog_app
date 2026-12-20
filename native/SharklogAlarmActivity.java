package com.sharklog.entregas;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SharklogAlarmActivity extends Activity {

    private MediaPlayer mediaPlayer;
    private Vibrator vibrator;
    private boolean receiverRegistered = false;

    private final BroadcastReceiver stopReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && SharklogAlarmPlugin.ACTION_STOP_ALARM.equals(intent.getAction())) {
                stopAlarmAndFinish();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            );
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        Intent intent = getIntent();
        String title = intent != null ? intent.getStringExtra("title") : null;
        String body = intent != null ? intent.getStringExtra("body") : null;
        String source = intent != null ? intent.getStringExtra("source") : null;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 64, 48, 64);
        root.setBackgroundColor(Color.parseColor("#111827"));

        TextView tvBadge = new TextView(this);
        tvBadge.setText(source != null && !source.isEmpty() ? source.toUpperCase() : "SHARKLOG");
        tvBadge.setTextColor(Color.parseColor("#38BDF8"));
        tvBadge.setTextSize(14f);
        tvBadge.setGravity(Gravity.CENTER);
        root.addView(tvBadge);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title != null && !title.isEmpty() ? title : "Chamado de entrega");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(26f);
        tvTitle.setPadding(0, 24, 0, 16);
        tvTitle.setGravity(Gravity.CENTER);
        root.addView(tvTitle);

        TextView tvBody = new TextView(this);
        tvBody.setText(body != null && !body.isEmpty() ? body : "Verifique o despacho agora.");
        tvBody.setTextColor(Color.parseColor("#D1D5DB"));
        tvBody.setTextSize(18f);
        tvBody.setPadding(0, 0, 0, 48);
        tvBody.setGravity(Gravity.CENTER);
        root.addView(tvBody);

        Button btnStop = new Button(this);
        btnStop.setText("SILENCIAR ALARME");
        btnStop.setTextColor(Color.WHITE);
        btnStop.setBackgroundColor(Color.parseColor("#DC2626"));
        btnStop.setPadding(48, 32, 48, 32);
        btnStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopAlarmAndFinish();
            }
        });
        root.addView(btnStop);

        setContentView(root);

        IntentFilter filter = new IntentFilter(SharklogAlarmPlugin.ACTION_STOP_ALARM);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stopReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stopReceiver, filter);
        }
        receiverRegistered = true;

        startAlarmSoundAndVibration();
    }

    private void startAlarmSoundAndVibration() {
        try {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
            );
            mediaPlayer.setDataSource(this, alarmUri);
            mediaPlayer.setLooping(true);
            mediaPlayer.prepare();
            mediaPlayer.start();
        } catch (Exception ignored) {
        }

        try {
            long[] pattern = new long[]{0, 800, 400, 800, 400};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = vm != null ? vm.getDefaultVibrator() : null;
            } else {
                @SuppressWarnings("deprecation")
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                vibrator = v;
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    @SuppressWarnings("deprecation")
                    long unused = 0;
                    vibrator.vibrate(pattern, 0);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void stopAlarmAndFinish() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }
        if (vibrator != null) {
            try {
                vibrator.cancel();
            } catch (Exception ignored) {
            }
            vibrator = null;
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        stopAlarmAndFinish();
        if (receiverRegistered) {
            try {
                unregisterReceiver(stopReceiver);
            } catch (Exception ignored) {
            }
            receiverRegistered = false;
        }
        super.onDestroy();
    }
}
