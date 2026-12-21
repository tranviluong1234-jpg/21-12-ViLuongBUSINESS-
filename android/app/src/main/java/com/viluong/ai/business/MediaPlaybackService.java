package com.viluong.ai.business;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.AudioFocusRequest;
import android.os.Bundle;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import androidx.media.app.NotificationCompat.MediaStyle;

public class MediaPlaybackService extends Service {
    public static final String ACTION_PLAY = "com.viluong.ai.business.MEDIA_PLAY";
    public static final String ACTION_PAUSE = "com.viluong.ai.business.MEDIA_PAUSE";
    public static final String ACTION_RESUME = "com.viluong.ai.business.MEDIA_RESUME";
    public static final String ACTION_STOP = "com.viluong.ai.business.MEDIA_STOP";
    private static final String CHANNEL = "vl_media_playback";
    private static final int NOTIFICATION_ID = 7301;
    private MediaPlayer player;
    private String title = "Vĩ Lương Business";
    private String artist = "Đang phát nền";
    private boolean prepared = false;
    private AudioManager audioManager;
    private AudioManager.OnAudioFocusChangeListener focusListener;
    private AudioFocusRequest focusRequest;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        focusListener = change -> {
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) pause();
            else if (change == AudioManager.AUDIOFOCUS_GAIN) resume();
        };
        if (Build.VERSION.SDK_INT >= 26) {
            AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs).setOnAudioFocusChangeListener(focusListener).setAcceptsDelayedFocusGain(false).build();
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? "" : intent.getAction();
        if (ACTION_PLAY.equals(action)) {
            String url = intent.getStringExtra("url");
            title = intent.getStringExtra("title") == null ? "Đang phát" : intent.getStringExtra("title");
            artist = intent.getStringExtra("artist") == null ? "Vĩ Lương Business" : intent.getStringExtra("artist");
            play(url);
        } else if (ACTION_PAUSE.equals(action)) pause();
        else if (ACTION_RESUME.equals(action)) resume();
        else if (ACTION_STOP.equals(action)) { stopPlayer(); stopForeground(true); stopSelf(); }
        return START_NOT_STICKY;
    }

    private void play(String url) {
        if (url == null || !(url.startsWith("https://"))) { stopSelf(); return; }
        try {
            stopPlayer();
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setDataSource(url);
            player.setOnPreparedListener(mp -> {
                prepared = true;
                int focus = Build.VERSION.SDK_INT >= 26 ? audioManager.requestAudioFocus(focusRequest) : audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
                if (focus == AudioManager.AUDIOFOCUS_REQUEST_GRANTED || focus == AudioManager.AUDIOFOCUS_GAIN) { mp.start(); updateNotification(true); }
                else { updateNotification(false); }
            });
            player.setOnCompletionListener(mp -> { stopPlayer(); stopForeground(true); stopSelf(); });
            player.setOnErrorListener((mp, what, extra) -> { stopPlayer(); stopForeground(true); stopSelf(); return true; });
            startForeground(NOTIFICATION_ID, notification(false));
            player.prepareAsync();
        } catch (Exception e) { stopPlayer(); stopForeground(true); stopSelf(); }
    }
    private void pause() { if (player != null && prepared && player.isPlaying()) player.pause(); updateNotification(false); }
    private void resume() { if (player != null && prepared && !player.isPlaying()) { player.start(); updateNotification(true); } }
    private void stopPlayer() {
        if (player != null) { try { player.stop(); } catch (Exception ignored) {} player.release(); player = null; }
        prepared = false;
        if (audioManager != null) {
            if (Build.VERSION.SDK_INT >= 26 && focusRequest != null) audioManager.abandonAudioFocusRequest(focusRequest);
            else if (focusListener != null) audioManager.abandonAudioFocus(focusListener);
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "Phát nhạc nền", NotificationManager.IMPORTANCE_LOW);
            c.setDescription("Điều khiển nhạc và âm thanh đang phát");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private PendingIntent action(String action, int request) {
        Intent i = new Intent(this, MediaPlaybackService.class).setAction(action);
        return PendingIntent.getService(this, request, i, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
    }
    private Notification notification(boolean playing) {
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        return new NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title).setContentText(artist).setContentIntent(content)
            .setOngoing(playing).setOnlyAlertOnce(true)
            .addAction(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play, playing ? "Tạm dừng" : "Tiếp tục", action(playing ? ACTION_PAUSE : ACTION_RESUME, 2))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dừng", action(ACTION_STOP, 3))
            .setStyle(new MediaStyle().setShowActionsInCompactView(0, 1))
            .build();
    }
    private void updateNotification(boolean playing) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIFICATION_ID, notification(playing));
    }
    @Override public void onDestroy() { stopPlayer(); super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
