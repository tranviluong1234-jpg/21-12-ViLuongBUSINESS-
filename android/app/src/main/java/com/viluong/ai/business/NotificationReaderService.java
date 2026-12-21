package com.viluong.ai.business;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.os.Bundle;
import org.json.JSONObject;

public class NotificationReaderService extends NotificationListenerService {
    static volatile MainActivity activity;
    static volatile NotificationReaderService service;
    static volatile boolean pageReady = false;
    static void attach(MainActivity a) { activity = a; pageReady = false; }
    static void detach(MainActivity a) { if (activity == a) { activity = null; pageReady = false; } }
    static void markPageReady() { pageReady = true; }
    static void markPageNotReady() { pageReady = false; }
    static void dispatch(JSONObject payload) {
        MainActivity a = activity;
        if (a != null && pageReady) { MainActivity.deliverNotification(payload); return; }
        try {
            android.content.Context context = a != null ? a : service;
            if (context == null) return;
            android.content.SharedPreferences prefs = context.getSharedPreferences("vl_native", MODE_PRIVATE);
            org.json.JSONArray q = new org.json.JSONArray(prefs.getString("pending_notifications", "[]"));
            q.put(payload);
            while (q.length() > 50) q.remove(0);
            prefs.edit().putString("pending_notifications", q.toString()).apply();
        } catch (Exception ignored) {}
    }
    static void flushPending() {
        MainActivity a = activity;
        if (a == null || !pageReady) return;
        try {
            android.content.SharedPreferences prefs = a.getSharedPreferences("vl_native", MODE_PRIVATE);
            org.json.JSONArray q = new org.json.JSONArray(prefs.getString("pending_notifications", "[]"));
            prefs.edit().remove("pending_notifications").apply();
            for (int i = 0; i < q.length(); i++) MainActivity.deliverNotification(q.getJSONObject(i));
        } catch (Exception ignored) {}
    }

    @Override public void onListenerConnected() { super.onListenerConnected(); service = this; }
    @Override public void onListenerDisconnected() { service = null; super.onListenerDisconnected(); }
    static void readActive() {
        NotificationReaderService s = service;
        if (s == null) return;
        try { StatusBarNotification[] active = s.getActiveNotifications(); if (active != null) for (StatusBarNotification item : active) s.forward(item); }
        catch (Exception ignored) {}
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) { forward(sbn); }
    private void forward(StatusBarNotification sbn) {
        if (sbn == null || sbn.getPackageName().equals(getPackageName())) return;
        Notification n = sbn.getNotification();
        if (n == null) return;
        Bundle e = n.extras;
        if (e == null) return;
        CharSequence title = e.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = e.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (text == null) text = e.getCharSequence(Notification.EXTRA_TEXT);
        if (text == null) {
            CharSequence[] lines = e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (lines != null && lines.length > 0) text = lines[lines.length - 1];
        }
        String body = text == null ? "" : text.toString().trim();
        if (body.isEmpty() || !isSelected(sbn.getPackageName())) return;
        try {
            String label = appLabel(sbn.getPackageName());
            JSONObject p = new JSONObject();
            p.put("pkg", sbn.getPackageName());
            p.put("appName", label);
            p.put("title", title == null ? sbn.getPackageName() : title.toString());
            p.put("txt", body);
            p.put("postedAt", sbn.getPostTime());
            NotificationReaderService.dispatch(p);
        } catch (Exception ignored) {}
    }

    private boolean isSelected(String pkg) {
        try {
            String raw = getSharedPreferences("vl_native", MODE_PRIVATE).getString("notification_apps", "[\"Zalo\",\"Messenger\",\"Điện thoại\",\"Tin nhắn\"]");
            org.json.JSONArray selected = new org.json.JSONArray(raw);
            String label = appLabel(pkg).toLowerCase(java.util.Locale.ROOT);
            String p = pkg.toLowerCase(java.util.Locale.ROOT);
            for (int i = 0; i < selected.length(); i++) {
                String s = selected.optString(i, "").toLowerCase(java.util.Locale.ROOT);
                if (s.equals("tất cả") || label.contains(s) || (s.equals("zalo") && p.contains("zalo")) || (s.equals("messenger") && p.contains("orca")) || (s.equals("tin nhắn") && (p.contains("messaging") || p.contains("mms"))) || (s.equals("điện thoại") && (p.contains("dialer") || p.contains("phone"))) || (s.equals("vietcombank") && (p.contains("vcb") || p.contains("vietcom"))) || (s.equals("mb") && p.contains("mb")) || (s.equals("techcombank") && p.contains("techcom")) || (s.equals("bidv") && p.contains("bidv")) || (s.equals("agribank") && p.contains("agribank"))) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private String appLabel(String pkg) {
        try { return String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0))); }
        catch (Exception e) {
            if (pkg.contains("zalo")) return "Zalo";
            if (pkg.contains("orca")) return "Messenger";
            if (pkg.contains("messaging") || pkg.contains("mms")) return "Tin nhắn";
            return pkg;
        }
    }
}
