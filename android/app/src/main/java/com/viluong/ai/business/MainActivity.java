package com.viluong.ai.business;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.app.AlarmManager;
import android.os.PowerManager;
import android.app.Activity;
import android.provider.AlarmClock;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import android.view.View;
import android.widget.FrameLayout;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import androidx.webkit.JavaScriptReplyProxy;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {
    private static final int REQ_SPEECH = 7101;
    private static final int REQ_AUDIO = 7102;
    private static final int REQ_FILE = 7105;
    private WebView webView;
    private FrameLayout rootLayout;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private ValueCallback<android.net.Uri[]> fileChooserCallback;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean vietnameseTtsReady = false;
    private boolean pendingListen = false;
    private volatile boolean videoPlaying = false;
    private SensorManager sensorManager;
    private Sensor proximitySensor;
    private volatile boolean pocketNear = false;
    private boolean pocketModeEnabled = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF172554);
        getWindow().setNavigationBarColor(0xFF101827);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        rootLayout = new FrameLayout(this);
        webView = new WebView(this);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setAllowFileAccess(true);
        ws.setAllowContentAccess(true);
        ws.setSupportMultipleWindows(false);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) { callback.onCustomViewHidden(); return; }
                customView = view;
                customViewCallback = callback;
                webView.setVisibility(View.GONE);
                rootLayout.addView(customView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            }
            @Override public void onHideCustomView() { hideCustomView(); }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<android.net.Uri[]> callback, FileChooserParams params) {
                if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
                fileChooserCallback = callback;
                try { startActivityForResult(params.createIntent(), REQ_FILE); return true; }
                catch (ActivityNotFoundException e) { fileChooserCallback = null; callback.onReceiveValue(null); Toast.makeText(MainActivity.this, "Không tìm thấy trình chọn tệp.", Toast.LENGTH_LONG).show(); return false; }
            }
        });
        WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
            .build();
        webView.setWebViewClient(new WebViewClient() {
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, android.webkit.WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url != null && url.startsWith("https://appassets.androidplatform.net/assets/www/")) {
                    NotificationReaderService.markPageReady();
                    NotificationReaderService.flushPending();
                    NotificationReaderService.readActive();
                } else NotificationReaderService.markPageNotReady();
            }
        });
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(webView, "VLBridge", java.util.Collections.singleton("https://appassets.androidplatform.net"),
                (view, message, sourceOrigin, isMainFrame, replyProxy) -> {
                    if (!isMainFrame || sourceOrigin == null || !"https://appassets.androidplatform.net".equals(sourceOrigin.toString())) return;
                    handleBridgeMessage(message.getData(), replyProxy);
                });
        } else {
            Toast.makeText(this, "Android System WebView quá cũ; hãy cập nhật WebView để bật cầu nối trợ lý native an toàn.", Toast.LENGTH_LONG).show();
        }
        setContentView(rootLayout);
        rootLayout.addView(webView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html");
        initTts(null);
        NotificationReaderService.attach(this);
        requestPostNotificationsIfNeeded();
    }

    private void initTts(String enginePackage) {
        ttsReady = false;
        vietnameseTtsReady = false;
        TextToSpeech.OnInitListener listener = status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            if (ttsReady && tts != null) {
                int result = tts.setLanguage(new Locale("vi", "VN"));
                vietnameseTtsReady = result >= TextToSpeech.LANG_AVAILABLE;
                if (!vietnameseTtsReady) runOnUiThread(() -> Toast.makeText(MainActivity.this, "Engine này chưa có dữ liệu tiếng Việt. Hãy tải voice data trong cài đặt TTS.", Toast.LENGTH_LONG).show());
            }
        };
        tts = enginePackage == null ? new TextToSpeech(this, listener) : new TextToSpeech(this, listener, enginePackage);
    }

    private void requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7103);
        }
    }

    private void js(String script) {
        runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(script, null); });
    }

    private void callbackVoice(String text, String error) {
        try { js("window.__VL_NATIVE_VOICE_RESULT__ && window.__VL_NATIVE_VOICE_RESULT__(" + JSONObject.quote(text == null ? "" : text) + "," + (error == null ? "null" : JSONObject.quote(error)) + ")"); }
        catch (Exception ignored) {}
    }

    private void startListen() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingListen = true;
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
            return;
        }
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN");
            i.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false);
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Vĩ Lương Business đang nghe lệnh");
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
            startActivityForResult(i, REQ_SPEECH);
        } catch (ActivityNotFoundException e) { callbackVoice("", "Thiết bị chưa có dịch vụ nhận diện giọng nói"); }
        catch (Exception e) { callbackVoice("", e.getMessage()); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE) {
            if (fileChooserCallback != null) {
                android.net.Uri[] results = resultCode == RESULT_OK ? WebChromeClient.FileChooserParams.parseResult(resultCode, data) : null;
                fileChooserCallback.onReceiveValue(results);
                fileChooserCallback = null;
            }
            return;
        }
        if (requestCode == REQ_SPEECH) {
            if (resultCode == RESULT_OK && data != null) {
                ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                callbackVoice(results != null && !results.isEmpty() ? results.get(0) : "", null);
            } else callbackVoice("", "Người dùng hủy hoặc không nhận diện được");
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_AUDIO && pendingListen) {
            pendingListen = false;
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startListen();
            else callbackVoice("", "Chưa cấp quyền micro");
        }
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (event != null && event.sensor.getType() == Sensor.TYPE_PROXIMITY) {
            pocketNear = event.values != null && event.values.length > 0 && event.values[0] < proximitySensor.getMaximumRange();
        }
    }
    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    @Override public void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (Build.VERSION.SDK_INT >= 26 && videoPlaying) {
            try { enterPictureInPictureMode(new android.app.PictureInPictureParams.Builder().setAspectRatio(new android.util.Rational(16, 9)).build()); }
            catch (Exception ignored) {}
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (ttsReady && tts != null) {
            int result = tts.setLanguage(new Locale("vi", "VN"));
            vietnameseTtsReady = result >= TextToSpeech.LANG_AVAILABLE;
        }
    }

    private void hideCustomView() {
        if (customView == null) return;
        rootLayout.removeView(customView);
        customView = null;
        webView.setVisibility(View.VISIBLE);
        if (customViewCallback != null) customViewCallback.onCustomViewHidden();
        customViewCallback = null;
    }

    @Override public void onBackPressed() {
        if (customView != null) { hideCustomView(); return; }
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        NotificationReaderService.detach(this);
        if (sensorManager != null) sensorManager.unregisterListener(this);
        if (tts != null) { tts.stop(); tts.shutdown(); }
        if (fileChooserCallback != null) { fileChooserCallback.onReceiveValue(null); fileChooserCallback = null; }
        if (webView != null) { webView.destroy(); }
        super.onDestroy();
    }

    private void handleBridgeMessage(String raw, JavaScriptReplyProxy reply) {
        JSONObject response = new JSONObject();
        String id = "";
        try {
            JSONObject request = new JSONObject(raw);
            id = request.optString("id", "");
            String method = request.optString("method", "");
            org.json.JSONArray args = request.optJSONArray("args");
            AndroidBridge b = new AndroidBridge();
            Object result = null;
            switch (method) {
                case "platform": result = "android"; break;
                case "listen": b.listen(); break;
                case "speak": b.speak(argString(args,0), argFloat(args,1,1f), argFloat(args,2,1f), argFloat(args,3,1f)); break;
                case "stopSpeaking": b.stopSpeaking(); break;
                case "requestNotificationAccess": b.requestNotificationAccess(); break;
                case "hasNotificationAccess": result = b.hasNotificationAccess(); break;
                case "readActiveNotifications": b.readActiveNotifications(); break;
                case "setNotificationApps": b.setNotificationApps(argString(args,0)); break;
                case "getInstalledNotificationApps": result = b.getInstalledNotificationApps(); break;
                case "getPermissionStates": result = b.getPermissionStates(); break;
                case "selectTtsEngine": b.selectTtsEngine(argString(args,0)); break;
                case "getAvailableTtsEngines": result = b.getAvailableTtsEngines(); break;
                case "requestPermission": b.requestPermission(argString(args,0)); break;
                case "requestDndAccess": b.requestDndAccess(); break;
                case "setDnd": b.setDnd(argBoolean(args,0)); break;
                case "setPocketMode": b.setPocketMode(argBoolean(args,0)); break;
                case "isPocketCovered": result = b.isPocketCovered(); break;
                case "setFlashlight": b.setFlashlight(argBoolean(args,0)); break;
                case "adjustVolume": b.adjustVolume(argInt(args,0)); break;
                case "setVolume": b.setVolume(argFloat(args,0,0.7f)); break;
                case "openInternetSettings": b.openInternetSettings(); break;
                case "openBluetoothSettings": b.openBluetoothSettings(); break;
                case "openLocationSettings": b.openLocationSettings(); break;
                case "openDisplaySettings": b.openDisplaySettings(); break;
                case "openSoundSettings": b.openSoundSettings(); break;
                case "openAppSettings": b.openAppSettings(); break;
                case "openBatterySettings": b.openBatterySettings(); break;
                case "openAirplaneSettings": b.openAirplaneSettings(); break;
                case "openDataUsageSettings": b.openDataUsageSettings(); break;
                case "openSecuritySettings": b.openSecuritySettings(); break;
                case "openTtsSettings": b.openTtsSettings(); break;
                case "openAccessibilitySettings": b.openAccessibilitySettings(); break;
                case "openDefaultAssistantSettings": b.openDefaultAssistantSettings(); break;
                case "setBrightness": b.setBrightness(argFloat(args,0,0.5f)); break;
                case "setAlarm": b.setAlarm(argInt(args,0), argInt(args,1), argString(args,2)); break;
                case "setTimer": b.setTimer(argInt(args,0), argString(args,1)); break;
                case "dialNumber": b.dialNumber(argString(args,0)); break;
                case "openCamera": b.openCamera(); break;
                case "openHotspotSettings": b.openHotspotSettings(); break;
                case "openAppByName": b.openAppByName(argString(args,0)); break;
                case "playMedia": b.playMedia(argString(args,0), argString(args,1), argString(args,2)); break;
                case "pauseMedia": b.pauseMedia(); break;
                case "stopMedia": b.stopMedia(); break;
                case "setVideoPlaying": b.setVideoPlaying(argBoolean(args,0)); break;
                default: throw new IllegalArgumentException("Unsupported native method: " + method);
            }
            response.put("id", id);
            response.put("result", result == null ? JSONObject.NULL : result);
        } catch (Exception e) {
            try { response.put("id", id); response.put("error", e.getMessage() == null ? "Native bridge error" : e.getMessage()); }
            catch (Exception ignored) {}
        }
        reply.postMessage(response.toString());
    }
    private String argString(org.json.JSONArray a, int i) { return a == null || a.isNull(i) ? "" : a.optString(i, ""); }
    private int argInt(org.json.JSONArray a, int i) { return a == null ? 0 : a.optInt(i, 0); }
    private float argFloat(org.json.JSONArray a, int i, float fallback) { return a == null ? fallback : (float) a.optDouble(i, fallback); }
    private boolean argBoolean(org.json.JSONArray a, int i) { return a != null && a.optBoolean(i, false); }

    public class AndroidBridge {
        @JavascriptInterface public String platform() { return "android"; }
        @JavascriptInterface public void listen() { runOnUiThread(MainActivity.this::startListen); }
        @JavascriptInterface public void speak(String text, float rate, float pitch, float volume) {
            runOnUiThread(() -> {
                if (!ttsReady || tts == null) { Toast.makeText(MainActivity.this, "TTS Android chưa sẵn sàng.", Toast.LENGTH_LONG).show(); return; }
                if (!vietnameseTtsReady) { Toast.makeText(MainActivity.this, "Thiết bị chưa có dữ liệu giọng tiếng Việt. Hãy cài giọng Việt trong cài đặt TTS.", Toast.LENGTH_LONG).show(); open(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); return; }
                tts.setSpeechRate(Math.max(0.5f, Math.min(2f, rate)));
                tts.setPitch(Math.max(0.5f, Math.min(2f, pitch)));
                if (Build.VERSION.SDK_INT >= 21) tts.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build());
                Bundle params = new Bundle();
                params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, Math.max(0f, Math.min(1f, volume)));
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "vl-tts-" + System.currentTimeMillis());
            });
        }
        @JavascriptInterface public void stopSpeaking() { runOnUiThread(() -> { if (tts != null) tts.stop(); }); }
        @JavascriptInterface public String getAvailableTtsEngines() {
            org.json.JSONArray out = new org.json.JSONArray();
            PackageManager pm = getPackageManager();
            try { pm.getPackageInfo("com.google.android.tts", 0); out.put("Google Text-to-speech (vi-VN)"); } catch (Exception ignored) {}
            try { pm.getPackageInfo("com.samsung.SMT", 0); out.put("Samsung TTS"); } catch (Exception ignored) {}
            return out.toString();
        }
        @JavascriptInterface public void selectTtsEngine(String name) {
            String pkg;
            if ("Google Text-to-speech (vi-VN)".equals(name)) pkg = "com.google.android.tts";
            else if ("Samsung TTS".equals(name)) pkg = "com.samsung.SMT";
            else { toast(name + " là dịch vụ TTS đám mây; cần API/tài khoản riêng, chưa được tích hợp engine này."); return; }
            try {
                getPackageManager().getPackageInfo(pkg, 0);
                if (tts != null) tts.shutdown();
                initTts(pkg);
                toast("Đang chuyển engine TTS sang " + name + ". Nếu thiếu giọng Việt, tải dữ liệu trong cài đặt TTS.");
            } catch (PackageManager.NameNotFoundException e) {
                toast("Chưa cài engine " + name + ". Mở cài đặt TTS để cài engine/voice data.");
                open(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA));
            }
        }
        @JavascriptInterface public void requestNotificationAccess() { open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
        @JavascriptInterface public boolean hasNotificationAccess() {
            String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            return enabled != null && enabled.contains(getPackageName());
        }
        @JavascriptInterface public void readActiveNotifications() { NotificationReaderService.readActive(); }
        @JavascriptInterface public void setNotificationApps(String labelsJson) {
            getSharedPreferences("vl_native", MODE_PRIVATE).edit().putString("notification_apps", labelsJson == null ? "[]" : labelsJson).apply();
        }
        @JavascriptInterface public String getPermissionStates() {
            org.json.JSONObject state = new org.json.JSONObject();
            try {
                state.put("Micro", ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED);
                state.put("Thông báo", Build.VERSION.SDK_INT < 33 || ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
                state.put("Vị trí", ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED);
                state.put("Danh bạ", ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED);
                state.put("Truy cập thông báo", hasNotificationAccess());
                state.put("Hiện trên ứng dụng khác", Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(MainActivity.this));
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                state.put("Bỏ qua tối ưu pin", Build.VERSION.SDK_INT < 23 || (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())));
                state.put("Tự khởi chạy", false);
                state.put("Chạy nền", Build.VERSION.SDK_INT < 23 || (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())));
                AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
                state.put("Báo thức chính xác", Build.VERSION.SDK_INT < 31 || (am != null && am.canScheduleExactAlarms()));
                state.put("Thiết bị ở gần (Bluetooth)", Build.VERSION.SDK_INT < 31 || ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED);
            } catch (Exception ignored) {}
            return state.toString();
        }
        @JavascriptInterface public void requestPermission(String name) {
            switch (name) {
                case "Micro": requestRuntime(Manifest.permission.RECORD_AUDIO, 7110); break;
                case "Thông báo": if (Build.VERSION.SDK_INT >= 33) requestRuntime(Manifest.permission.POST_NOTIFICATIONS, 7111); break;
                case "Vị trí": requestRuntime(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 7112); break;
                case "Danh bạ": requestRuntime(Manifest.permission.READ_CONTACTS, 7113); break;
                case "Truy cập thông báo": requestNotificationAccess(); break;
                case "Hiện trên ứng dụng khác": if (Build.VERSION.SDK_INT >= 23) open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()))); break;
                case "Bỏ qua tối ưu pin": if (Build.VERSION.SDK_INT >= 23) open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + getPackageName()))); break;
                case "Tự khởi chạy": open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getPackageName()))); toast("Quyền tự khởi chạy tùy hãng máy; tìm mục Tự khởi động trong cài đặt ứng dụng."); break;
                case "Chạy nền": openBatterySettings(); break;
                case "Báo thức chính xác": if (Build.VERSION.SDK_INT >= 31) open(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + getPackageName()))); break;
                case "Thiết bị ở gần (Bluetooth)": if (Build.VERSION.SDK_INT >= 31) requestRuntime(Manifest.permission.BLUETOOTH_CONNECT, 7114); else openBluetoothSettings(); break;
                default: toast("Chưa có luồng cấp quyền cho mục: " + name);
            }
        }
        private void requestRuntime(String permission, int code) { if (ActivityCompat.checkSelfPermission(MainActivity.this, permission) != PackageManager.PERMISSION_GRANTED) ActivityCompat.requestPermissions(MainActivity.this, new String[]{permission}, code); }
        private void requestRuntime(String[] permissions, int code) { ActivityCompat.requestPermissions(MainActivity.this, permissions, code); }

        @JavascriptInterface public String getInstalledNotificationApps() {
            org.json.JSONArray out = new org.json.JSONArray();
            try {
                PackageManager pm = getPackageManager();
                for (android.content.pm.ApplicationInfo info : pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
                    String label = String.valueOf(pm.getApplicationLabel(info));
                    String low = label.toLowerCase(new Locale("vi", "VN"));
                    String pkg = info.packageName.toLowerCase(Locale.ROOT);
                    if (low.contains("zalo") || low.contains("messenger") || low.contains("tin nhắn") || low.contains("message") || low.contains("sms") || low.contains("vietcom") || low.contains("vcb") || low.contains("vietin") || low.contains("bidv") || low.contains("agribank") || low.contains("techcom") || low.equals("mb") || low.contains("mb bank") || low.contains("vpbank") || low.contains("sacombank") || low.contains("tpbank") || pkg.contains("zalo") || pkg.contains("orca") || pkg.contains("messaging") || pkg.contains("vcb") || pkg.contains("vietcom") || pkg.contains("bidv") || pkg.contains("agribank") || pkg.contains("techcom")) out.put(label);
                }
            } catch (Exception ignored) {}
            return out.toString();
        }

        @JavascriptInterface public void requestDndAccess() { open(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); }
        @JavascriptInterface public void setPocketMode(boolean enabled) {
            pocketModeEnabled = enabled;
            pocketNear = false;
            if (sensorManager == null || proximitySensor == null) { toast("Thiết bị không có cảm biến tiệm cận; chế độ bỏ túi không khả dụng."); return; }
            if (enabled) sensorManager.registerListener(MainActivity.this, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL);
            else sensorManager.unregisterListener(MainActivity.this, proximitySensor);
        }
        @JavascriptInterface public boolean isPocketCovered() { return pocketModeEnabled && pocketNear; }
        @JavascriptInterface public void setDnd(boolean enabled) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            try {
                if (Build.VERSION.SDK_INT >= 23 && nm != null && nm.isNotificationPolicyAccessGranted()) {
                    nm.setInterruptionFilter(enabled ? NotificationManager.INTERRUPTION_FILTER_NONE : NotificationManager.INTERRUPTION_FILTER_ALL);
                } else requestDndAccess();
            } catch (SecurityException e) { requestDndAccess(); }
        }
        @JavascriptInterface public void setFlashlight(boolean enabled) {
            if (ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(MainActivity.this, new String[]{Manifest.permission.CAMERA}, 7104);
                toast("Cần cấp quyền Camera để điều khiển đèn pin, sau đó nói lại lệnh.");
                return;
            }
            try {
                CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
                String[] ids = cm.getCameraIdList();
                for (String id : ids) {
                    android.hardware.camera2.CameraCharacteristics c = cm.getCameraCharacteristics(id);
                    Boolean flash = c.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    Integer facing = c.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);
                    if (Boolean.TRUE.equals(flash) && (facing == null || facing == android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK)) { cm.setTorchMode(id, enabled); return; }
                }
                toast("Thiết bị không có đèn pin khả dụng");
            } catch (CameraAccessException | SecurityException e) { toast("Không điều khiển được đèn pin: " + e.getMessage()); }
        }
        @JavascriptInterface public void adjustVolume(int direction) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
        }
        @JavascriptInterface public void setVolume(float value) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) { int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC); am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.max(0, Math.min(max, Math.round(max * value))), AudioManager.FLAG_SHOW_UI); }
        }
        @JavascriptInterface public void openInternetSettings() { if (Build.VERSION.SDK_INT >= 29) open(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)); else open(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
        @JavascriptInterface public void openBluetoothSettings() { open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
        @JavascriptInterface public void openLocationSettings() { open(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)); }
        @JavascriptInterface public void openDisplaySettings() { open(new Intent(Settings.ACTION_DISPLAY_SETTINGS)); }
        @JavascriptInterface public void openSoundSettings() { open(new Intent(Settings.ACTION_SOUND_SETTINGS)); }
        @JavascriptInterface public void openAppSettings() { open(new Intent(Settings.ACTION_APPLICATION_SETTINGS)); }
        @JavascriptInterface public void openBatterySettings() { open(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)); }
        @JavascriptInterface public void openAirplaneSettings() { open(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)); }
        @JavascriptInterface public void openDataUsageSettings() { open(new Intent(Settings.ACTION_DATA_USAGE_SETTINGS)); }
        @JavascriptInterface public void openSecuritySettings() { open(new Intent(Settings.ACTION_SECURITY_SETTINGS)); }
        @JavascriptInterface public void openTtsSettings() { open(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); }
        @JavascriptInterface public void setVideoPlaying(boolean playing) { videoPlaying = playing; }
        @JavascriptInterface public void openAccessibilitySettings() { open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        @JavascriptInterface public void openDefaultAssistantSettings() { open(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)); }
        @JavascriptInterface public void setBrightness(float value) {
            if (!Settings.System.canWrite(MainActivity.this)) { open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + getPackageName()))); return; }
            int v = Math.max(10, Math.min(255, Math.round(value * 255f)));
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, v);
        }
        @JavascriptInterface public void setTimer(int seconds, String message) {
            Intent i = new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, Math.max(1, seconds)).putExtra(AlarmClock.EXTRA_MESSAGE, message).putExtra(AlarmClock.EXTRA_SKIP_UI, false);
            open(i);
        }
        @JavascriptInterface public void dialNumber(String number) {
            String safe = number == null ? "" : number.replaceAll("[^0-9+*#]", "");
            if (safe.isEmpty()) { toast("Chưa có số điện thoại để gọi."); return; }
            open(new Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + safe)));
        }
        @JavascriptInterface public void openCamera() { open(new Intent("android.media.action.IMAGE_CAPTURE")); }
        @JavascriptInterface public void openHotspotSettings() { open(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); }
        @JavascriptInterface public void setAlarm(int hour, int minute, String message) {
            Intent i = new Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, hour).putExtra(AlarmClock.EXTRA_MINUTES, minute).putExtra(AlarmClock.EXTRA_MESSAGE, message).putExtra(AlarmClock.EXTRA_SKIP_UI, false);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); open(i);
        }
        @JavascriptInterface public void openAppByName(String label) {
            try {
                PackageManager pm = getPackageManager();
                for (android.content.pm.ApplicationInfo info : pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
                    String name = String.valueOf(pm.getApplicationLabel(info));
                    if (name.toLowerCase(new Locale("vi", "VN")).contains(label.toLowerCase(new Locale("vi", "VN")))) {
                        Intent i = pm.getLaunchIntentForPackage(info.packageName);
                        if (i != null) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); return; }
                    }
                }
                toast("Không tìm thấy ứng dụng " + label);
            } catch (Exception e) { toast("Không mở được ứng dụng: " + e.getMessage()); }
        }
        @JavascriptInterface public void playMedia(String url, String title, String artist) {
            if (url == null || !url.startsWith("https://")) { toast("Nguồn phát chưa phải URL media hợp lệ"); return; }
            Intent i = new Intent(MainActivity.this, MediaPlaybackService.class).setAction(MediaPlaybackService.ACTION_PLAY).putExtra("url", url).putExtra("title", title).putExtra("artist", artist);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        }
        @JavascriptInterface public void pauseMedia() { startService(new Intent(MainActivity.this, MediaPlaybackService.class).setAction(MediaPlaybackService.ACTION_PAUSE)); }
        @JavascriptInterface public void stopMedia() { startService(new Intent(MainActivity.this, MediaPlaybackService.class).setAction(MediaPlaybackService.ACTION_STOP)); }
        private void open(Intent i) { try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); } catch (Exception e) { toast("Không mở được trang cài đặt: " + e.getMessage()); } }
        private void toast(String s) { runOnUiThread(() -> Toast.makeText(MainActivity.this, s, Toast.LENGTH_LONG).show()); }
    }

    public static void deliverNotification(JSONObject payload) {
        MainActivity a = NotificationReaderService.activity;
        if (a != null) a.js("window.__VL_ON_NATIVE_NOTIFICATION__ && window.__VL_ON_NATIVE_NOTIFICATION__(" + JSONObject.quote(payload.toString()) + ")");
    }
}
