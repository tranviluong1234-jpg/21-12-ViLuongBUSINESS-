/* VĨ LƯƠNG BUSINESS — Native Android bridge. UI intentionally untouched. */
(function () {
  'use strict';
  var rawBridge = window.VLBridge;
  var nativeReady = !!(rawBridge && typeof rawBridge.postMessage === 'function');
  var bridge = null;
  var pending = Object.create(null);
  var sequence = 0;
  var notificationAccess = false;
  function sendNative(method, args, callback) {
    if (!nativeReady) return false;
    var id = String(++sequence);
    if (callback) pending[id] = callback;
    try { rawBridge.postMessage(JSON.stringify({ id: id, method: method, args: args || [] })); return true; }
    catch (e) { delete pending[id]; return false; }
  }
  if (nativeReady) {
    rawBridge.onmessage = function (event) {
      try {
        var response = JSON.parse(event.data || '{}');
        if (response.id && pending[response.id]) { var cb = pending[response.id]; delete pending[response.id]; cb(response.result, response.error); }
        if (response.error && typeof window.toast === 'function') window.toast('Android: ' + response.error);
      } catch (_) {}
    };
    bridge = {
      platform: function () { return 'android'; },
      listen: function () { return sendNative('listen'); },
      speak: function () { return sendNative('speak', Array.prototype.slice.call(arguments)); },
      stopSpeaking: function () { return sendNative('stopSpeaking'); },
      selectTtsEngine: function (name) { return sendNative('selectTtsEngine', [name]); },
      getAvailableTtsEngines: function (callback) { return sendNative('getAvailableTtsEngines', [], callback); },
      requestNotificationAccess: function () { return sendNative('requestNotificationAccess'); },
      hasNotificationAccess: function () { return notificationAccess; },
      checkNotificationAccess: function (callback) { return sendNative('hasNotificationAccess', [], function (value, error) { notificationAccess = value === true; if (callback) callback(notificationAccess, error); }); },
      readActiveNotifications: function () { return sendNative('readActiveNotifications'); },
      setNotificationApps: function (json) { return sendNative('setNotificationApps', [json]); },
      getInstalledNotificationApps: function (callback) { return sendNative('getInstalledNotificationApps', [], callback); },
      getPermissionStates: function (callback) { return sendNative('getPermissionStates', [], callback); },
      requestPermission: function (name) { return sendNative('requestPermission', [name]); },
      requestDndAccess: function () { return sendNative('requestDndAccess'); },
      setDnd: function () { return sendNative('setDnd', Array.prototype.slice.call(arguments)); },
      setPocketMode: function () { return sendNative('setPocketMode', Array.prototype.slice.call(arguments)); },
      isPocketCovered: function (callback) { return sendNative('isPocketCovered', [], callback); },
      setFlashlight: function () { return sendNative('setFlashlight', Array.prototype.slice.call(arguments)); },
      adjustVolume: function () { return sendNative('adjustVolume', Array.prototype.slice.call(arguments)); },
      setVolume: function () { return sendNative('setVolume', Array.prototype.slice.call(arguments)); },
      openInternetSettings: function () { return sendNative('openInternetSettings'); },
      openBluetoothSettings: function () { return sendNative('openBluetoothSettings'); },
      openLocationSettings: function () { return sendNative('openLocationSettings'); },
      openDisplaySettings: function () { return sendNative('openDisplaySettings'); },
      openSoundSettings: function () { return sendNative('openSoundSettings'); },
      openAppSettings: function () { return sendNative('openAppSettings'); },
      openBatterySettings: function () { return sendNative('openBatterySettings'); },
      openAirplaneSettings: function () { return sendNative('openAirplaneSettings'); },
      openDataUsageSettings: function () { return sendNative('openDataUsageSettings'); },
      openSecuritySettings: function () { return sendNative('openSecuritySettings'); },
      openTtsSettings: function () { return sendNative('openTtsSettings'); },
      openAccessibilitySettings: function () { return sendNative('openAccessibilitySettings'); },
      openDefaultAssistantSettings: function () { return sendNative('openDefaultAssistantSettings'); },
      setBrightness: function () { return sendNative('setBrightness', Array.prototype.slice.call(arguments)); },
      setAlarm: function () { return sendNative('setAlarm', Array.prototype.slice.call(arguments)); },
      setTimer: function () { return sendNative('setTimer', Array.prototype.slice.call(arguments)); },
      dialNumber: function () { return sendNative('dialNumber', Array.prototype.slice.call(arguments)); },
      openCamera: function () { return sendNative('openCamera'); },
      openHotspotSettings: function () { return sendNative('openHotspotSettings'); },
      openAppByName: function () { return sendNative('openAppByName', Array.prototype.slice.call(arguments)); },
      playMedia: function () { return sendNative('playMedia', Array.prototype.slice.call(arguments)); },
      pauseMedia: function () { return sendNative('pauseMedia'); },
      stopMedia: function () { return sendNative('stopMedia'); },
      setVideoPlaying: function () { return sendNative('setVideoPlaying', Array.prototype.slice.call(arguments)); }
    };
    window.AndroidBridge = bridge;
    sendNative('hasNotificationAccess', [], function (value) { notificationAccess = value === true; });
  }
  var originalSpeak = window.speak;
  var originalListen = window.listen;
  var originalRoute = window.route;
  var originalStopMedia = window.stopMedia;

  function sayStatus(message) {
    try {
      var stat = document.getElementById('stat');
      var reply = document.getElementById('reply');
      if (stat) stat.textContent = message;
      if (reply) reply.textContent = message;
      if (typeof window.toast === 'function') window.toast(message);
    } catch (_) {}
  }
  function nativeCall(method, args) {
    if (!nativeReady || !bridge || typeof bridge[method] !== 'function') return false;
    try { bridge[method].apply(bridge, args || []); return true; }
    catch (e) { sayStatus('Không thực hiện được: ' + (e && e.message || method)); return false; }
  }

  window.VLNative = {
    available: nativeReady,
    requestNotificationAccess: function () { return nativeCall('requestNotificationAccess'); },
    requestDndAccess: function () { return nativeCall('requestDndAccess'); },
    speak: function (text, rate, pitch, volume) { return nativeCall('speak', [String(text || ''), Number(rate || 1), Number(pitch || 1), Number(volume == null ? 1 : volume)]); },
    stopSpeaking: function () { return nativeCall('stopSpeaking'); },
    playMedia: function (url, title, artist) { return nativeCall('playMedia', [String(url || ''), String(title || 'Vĩ Lương Business'), String(artist || '')]); },
    pauseMedia: function () { return nativeCall('pauseMedia'); },
    stopMedia: function () { return nativeCall('stopMedia'); },
    hasNotificationAccess: function () { return nativeReady && notificationAccess; },
    checkNotificationAccess: function (callback) { if (!nativeReady) { if (callback) callback(false); return false; } return bridge.checkNotificationAccess(callback); },
    refreshPermissions: function () {
      if (!nativeReady) return;
      bridge.getPermissionStates(function (raw) {
        try { var states = JSON.parse(raw || '{}'); Object.keys(states).forEach(function (name) { if (states[name]) PG.add(name); else PG.delete(name); }); if (typeof rSet === 'function') rSet(); }
        catch (_) {}
      });
    },
    refreshTtsEngines: function () {
      if (!nativeReady) return;
      bridge.getAvailableTtsEngines(function (raw) {
        try { var engines = JSON.parse(raw || '[]'); HAVE.delete('Google Text-to-speech (vi-VN)'); HAVE.delete('Samsung TTS'); engines.forEach(function (name) { HAVE.add(name); }); if (typeof rSet === 'function') rSet(); }
        catch (_) {}
      });
    }
  };
  try { if (nativeReady && typeof selApps !== 'undefined') bridge.setNotificationApps(JSON.stringify(Array.from(selApps))); } catch (_) {}

  // Backward-compatible adapter used by the existing preview media layer.
  if (nativeReady) {
    window.AndroidAudioService = {
      start: function (title, artist, url) {
        if (url && /^https:\/\//i.test(url)) return nativeCall('playMedia', [url, title || 'Đang phát', artist || '']);
        // Demo tracks use vl:// placeholders; never pretend these are playable files.
        return false;
      },
      pause: function () { return nativeCall('pauseMedia'); },
      stop: function () { return nativeCall('stopMedia'); }
    };
  }

  // Native speech recognition returns its result through this callback.
  window.__VL_NATIVE_VOICE_RESULT__ = function (text, error) {
    var orb = document.getElementById('orb');
    var eq = document.getElementById('eq');
    if (orb) orb.classList.remove('on');
    if (eq) eq.classList.remove('on');
    if (error) { sayStatus('Không nhận diện được giọng nói: ' + error); return; }
    text = String(text || '').trim();
    if (!text) { sayStatus('Chưa nghe rõ câu lệnh. Anh thử nói lại nhé.'); return; }
    try {
      if (typeof window.route === 'function') window.route(text);
      else if (typeof originalRoute === 'function') originalRoute(text);
    } catch (_) { if (typeof originalRoute === 'function') originalRoute(text); }
  };

  // Use Android's SpeechRecognizer in the APK; retain Web Speech fallback in Preview.
  if (nativeReady) {
    window.listen = function () {
      var orb = document.getElementById('orb'), eq = document.getElementById('eq');
      if (typeof SET !== 'undefined' && SET.on === false) { sayStatus('Trợ lý đang tắt trong Cài đặt.'); return; }
      var beginListen = function (covered) {
        if (covered) { sayStatus('Đang tạm khóa nghe lệnh vì điện thoại ở trong túi.'); return; }
        if (orb) orb.classList.add('on');
        if (eq) eq.classList.add('on');
        sayStatus('Đang nghe lệnh tiếng Việt…');
        if (!nativeCall('listen')) {
          if (orb) orb.classList.remove('on');
          if (eq) eq.classList.remove('on');
          sayStatus('Không mở được nhận diện giọng nói.');
        }
      };
      if (bridge.isPocketCovered) bridge.isPocketCovered(function (covered) { beginListen(covered === true); });
      else beginListen(false);
    };
    var wake = document.getElementById('wake');
    if (wake) wake.onclick = function () { if (typeof window.go === 'function') window.go('tro'); window.listen(); };
    var orbButton = document.getElementById('orb');
    if (orbButton) orbButton.onclick = function () { window.listen(); };
  }

  // Prefer Android TextToSpeech in APK; browser speechSynthesis remains the Preview fallback.
  if (nativeReady && typeof originalSpeak === 'function') {
    window.speak = function (text, voice) {
      var clean = String(text || '').trim();
      if (!clean || (typeof SET !== 'undefined' && SET.say === false)) return;
      var rate = 1, pitch = 1, volume = 1;
      try {
        if (typeof SET !== 'undefined') { rate = Number(SET.rate || 1); volume = Number(SET.vol == null ? 75 : SET.vol) / 100; }
        if (typeof VP !== 'undefined' && typeof SET !== 'undefined' && VP[voice || SET.voice]) pitch = Number(VP[voice || SET.voice][0] || 1);
      } catch (_) {}
      if (!nativeCall('speak', [clean, rate, pitch, volume])) originalSpeak(clean, voice);
    };
  }

  function systemCommand(text) {
    var t = String(text || '').toLowerCase().normalize('NFC').trim();
    if (!nativeReady || !t) return false;
    var handled = function (method, response, args) {
      if (!nativeCall(method, args || [])) { sayStatus('Chức năng này chỉ hoạt động trong APK Android.'); return true; }
      sayStatus(response); if (window.speak) window.speak(response); return true;
    };
    var setAppToggle = function (key, value, inputId, response) {
      try { if (typeof SET !== 'undefined') SET[key] = value; var el = document.getElementById(inputId); if (el) el.checked = value; }
      catch (_) {}
      sayStatus(response); if (window.speak) window.speak(response); return true;
    };
    if (/^(tắt|dừng) trợ lý( ai)?$/.test(t)) return setAppToggle('on', false, 's_on', 'Đã tắt trợ lý giọng nói.');
    if (/^(bật|mở) trợ lý( ai)?$/.test(t)) return setAppToggle('on', true, 's_on', 'Đã bật trợ lý giọng nói.');
    if (/^(tắt|ngừng) đọc thông báo$/.test(t)) { var rdOff = document.getElementById('rd'); if (rdOff) { rdOff.checked = false; rdOff.dispatchEvent(new Event('change', {bubbles:true})); } return setAppToggle('rd', false, 'rd', 'Đã tắt đọc thông báo trong ứng dụng.'); }
    if (/^(bật|mở) đọc thông báo$/.test(t)) { var rdOn = document.getElementById('rd'); if (rdOn) { rdOn.checked = true; rdOn.dispatchEvent(new Event('change', {bubbles:true})); } return setAppToggle('rd', true, 'rd', 'Đã bật đọc thông báo. Nếu chưa cấp quyền Android, hãy bật quyền truy cập thông báo.'); }
    if (/^(tắt|ngừng) giọng nói trợ lý$/.test(t)) return setAppToggle('say', false, 's_say', 'Đã tắt phản hồi bằng giọng nói.');
    if (/^(bật|mở) giọng nói trợ lý$/.test(t)) return setAppToggle('say', true, 's_say', 'Đã bật phản hồi bằng giọng nói.');
    if (/^(bật|mở) đèn pin|đèn pin bật/.test(t)) return handled('setFlashlight', 'Đã gửi lệnh bật đèn pin. Nếu Android hỏi quyền Camera, hãy cấp quyền rồi nói lại.', [true]);
    if (/^(tắt) đèn pin|đèn pin tắt/.test(t)) return handled('setFlashlight', 'Đã gửi lệnh tắt đèn pin.', [false]);
    if (/tăng âm lượng|to âm lượng|âm lượng lớn/.test(t)) return handled('adjustVolume', 'Đã tăng âm lượng.', [1]);
    if (/giảm âm lượng|nhỏ âm lượng/.test(t)) return handled('adjustVolume', 'Đã giảm âm lượng.', [-1]);
    if (/tắt tiếng|im lặng âm thanh/.test(t)) return handled('setVolume', 'Đã tắt âm lượng media.', [0]);
    if (/bật tiếng|khôi phục âm lượng/.test(t)) return handled('setVolume', 'Đã khôi phục âm lượng media.', [0.7]);
    if (/wifi|wi-fi/.test(t) && /(bật|tắt|mở|cài đặt)/.test(t)) return handled('openInternetSettings', 'Đã mở bảng cài đặt kết nối. Anh xác nhận bật hoặc tắt Wi-Fi tại đó nhé.');
    if (/bluetooth/.test(t) && /(bật|tắt|mở|cài đặt)/.test(t)) return handled('openBluetoothSettings', 'Đã mở cài đặt Bluetooth để anh xác nhận.');
    if (/định vị|gps|vị trí/.test(t) && /(bật|tắt|mở|cài đặt)/.test(t)) return handled('openLocationSettings', 'Đã mở cài đặt vị trí để anh xác nhận.');
    if (/không làm phiền/.test(t) && /(bật|tắt)/.test(t)) return handled('setDnd', 'Đã gửi yêu cầu thay đổi Không làm phiền. Nếu chưa cấp quyền, hãy cho phép quyền truy cập.', [/bật/.test(t)]);
    if (/mở cài đặt (màn hình|độ sáng|hiển thị)/.test(t)) return handled('openDisplaySettings', 'Đã mở cài đặt màn hình.');
    if (/mở cài đặt (âm thanh|âm lượng)/.test(t)) return handled('openSoundSettings', 'Đã mở cài đặt âm thanh.');
    if (/mở cài đặt ứng dụng|quản lý ứng dụng/.test(t)) return handled('openAppSettings', 'Đã mở cài đặt ứng dụng.');
    if (/mở cài đặt pin|tiết kiệm pin/.test(t)) return handled('openBatterySettings', 'Đã mở cài đặt pin.');
    if (/chế độ máy bay/.test(t) && /(bật|tắt|mở|cài đặt)/.test(t)) return handled('openAirplaneSettings', 'Đã mở cài đặt chế độ máy bay để anh xác nhận.');
    if (/dữ liệu di động|4g|5g|mạng di động/.test(t) && /(bật|tắt|mở|cài đặt)/.test(t)) return handled('openDataUsageSettings', 'Đã mở cài đặt dữ liệu di động. Android yêu cầu anh xác nhận tại đây.');
    if (/tăng độ sáng|sáng màn hình/.test(t)) return handled('setBrightness', 'Đã yêu cầu tăng độ sáng. Nếu Android hỏi quyền sửa cài đặt, hãy cho phép.', [0.9]);
    if (/giảm độ sáng|tối màn hình/.test(t)) return handled('setBrightness', 'Đã yêu cầu giảm độ sáng.', [0.25]);
    if (/mở cài đặt bảo mật|quyền quản trị/.test(t)) return handled('openSecuritySettings', 'Đã mở cài đặt bảo mật.');
    if (/cài giọng đọc|cài tts|tải giọng tiếng việt/.test(t)) return handled('openTtsSettings', 'Đã mở cài đặt dữ liệu giọng nói. Chọn hoặc tải giọng tiếng Việt nếu thiết bị hỗ trợ.');
    if (/đặt làm trợ lý mặc định|trợ lý mặc định/.test(t)) return handled('openDefaultAssistantSettings', 'Đã mở cài đặt trợ lý mặc định. Anh chọn Vĩ Lương Business nếu Android cho phép.');
    if (/mở cài đặt thông báo|quyền đọc thông báo/.test(t)) return handled('requestNotificationAccess', 'Đã mở quyền truy cập thông báo. Hãy bật Vĩ Lương Business.');
    if (/đọc thông báo|thông báo mới/.test(t)) { if (typeof window.go === 'function') window.go('tb'); bridge.checkNotificationAccess(function (allowed) { if (!allowed) { nativeCall('requestNotificationAccess'); sayStatus('Đã mở quyền đọc thông báo. Hãy bật Vĩ Lương Business.'); } else { nativeCall('readActiveNotifications'); sayStatus('Đang lấy thông báo đang hiển thị và tiếp tục nhận thông báo mới.'); } }); return true; }
    var alarm = t.match(/(?:đặt|hẹn) báo thức(?: lúc)?\s*(\d{1,2})[: giờh]\s*(\d{0,2})?/);
    if (alarm) return handled('setAlarm', 'Đã chuyển yêu cầu đặt báo thức sang ứng dụng Đồng hồ.', [Number(alarm[1]), Number(alarm[2] || 0), 'Báo thức Vĩ Lương']);
    var timer = t.match(/(?:đặt|hẹn) giờ(?: trong)?\s*(\d+)\s*(giây|phút|phút nữa|giờ)?/);
    if (timer) { var unit = timer[2] || 'phút'; var seconds = Number(timer[1]) * (/giờ/.test(unit) ? 3600 : (/giây/.test(unit) ? 1 : 60)); return handled('setTimer', 'Đã chuyển yêu cầu hẹn giờ sang ứng dụng Đồng hồ.', [seconds, 'Hẹn giờ Vĩ Lương']); }
    var volume = t.match(/(?:âm lượng|volume)\s*(\d{1,3})\s*%/);
    if (volume) return handled('setVolume', 'Đã gửi mức âm lượng ' + Math.min(100, Number(volume[1])) + '%.', [Math.min(100, Number(volume[1])) / 100]);
    var brightness = t.match(/(?:độ sáng|sáng màn hình)\s*(\d{1,3})\s*%/);
    if (brightness) return handled('setBrightness', 'Đã gửi mức độ sáng ' + Math.min(100, Number(brightness[1])) + '%. Nếu Android yêu cầu quyền sửa cài đặt, hãy cho phép.', [Math.min(100, Number(brightness[1])) / 100]);
    if (/mở (camera|máy ảnh)|chụp ảnh/.test(t)) return handled('openCamera', 'Đã gửi yêu cầu mở máy ảnh.');
    if (/mở điểm phát wifi|mở hotspot|phát wifi/.test(t)) return handled('openHotspotSettings', 'Đã mở cài đặt điểm phát Wi-Fi để anh xác nhận.');
    var phone = t.match(/(?:gọi|bấm số)\s+(0[0-9 .+-]{8,14})/);
    if (phone) return handled('dialNumber', 'Đã mở trình gọi điện với số ' + phone[1] + '.', [phone[1]]);
    var app = t.match(/mở (?:ứng dụng )?(.+)/);
    if (app && /zalo|messenger|facebook|youtube|tiktok|camera|máy ảnh|điện thoại|tin nhắn|đồng hồ|chrome|cài đặt/i.test(app[1])) return handled('openAppByName', 'Đang tìm ứng dụng ' + app[1] + '.', [app[1]]);
    return false;
  }
  if (typeof originalRoute === 'function') {
    window.route = function (text) { if (systemCommand(text)) return; return originalRoute(text); };
  }
  if (nativeReady && typeof originalStopMedia === 'function') {
    window.stopMedia = function () { try { originalStopMedia(); } finally { nativeCall('stopMedia'); } };
  }

  // Online Gemini assistant: API key is read from the existing Settings field and kept in memory only.
  var geminiHistory = [];
  window.VL_GEMINI_ASK = async function (question) {
    var keyInput = document.getElementById('key');
    var apiKey = keyInput ? String(keyInput.value || '').trim() : '';
    if (!apiKey) { if (typeof window.say === 'function') window.say('Chưa nhập API key Gemini. Lệnh thiết bị cơ bản vẫn xử lý offline.'); return; }
    sayStatus('Gemini đang suy nghĩ…');
    var prompt = String(question || '').trim();
    if (!prompt) return;
    geminiHistory.push({ role: 'user', parts: [{ text: prompt }] });
    if (geminiHistory.length > 24) geminiHistory = geminiHistory.slice(-24);
    try {
      var response = await fetch('https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-goog-api-key': apiKey },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: 'Bạn là trợ lý tiếng Việt của ứng dụng Vĩ Lương Business. Trả lời rõ ràng, thực tế, ưu tiên hỗ trợ quản lý máy móc ngành giày da, ba lô, túi xách và hướng dẫn Android. Không tuyên bố đã thao tác trên điện thoại nếu chưa có xác nhận từ cầu nối Android. Các thao tác hệ thống phải được người dùng xác nhận khi Android yêu cầu.' }] },
          contents: geminiHistory,
          generationConfig: { temperature: 0.65, maxOutputTokens: 1200 }
        })
      });
      var data = await response.json();
      if (!response.ok) throw new Error(data && data.error && data.error.message ? data.error.message : ('HTTP ' + response.status));
      var answer = (((data.candidates || [])[0] || {}).content || {}).parts || [];
      answer = answer.map(function (p) { return p.text || ''; }).join('').trim();
      if (!answer) throw new Error('Gemini không trả về nội dung văn bản.');
      geminiHistory.push({ role: 'model', parts: [{ text: answer }] });
      if (typeof window.say === 'function') window.say(answer); else sayStatus(answer);
    } catch (error) {
      geminiHistory.pop();
      var message = String(error && error.message || error);
      if (/failed to fetch|networkerror/i.test(message)) message = 'Không kết nối được Gemini. Kiểm tra mạng hoặc quyền truy cập Internet.';
      if (typeof window.say === 'function') window.say('Gemini chưa trả lời được: ' + message); else sayStatus('Gemini chưa trả lời được: ' + message);
    }
  };

  // Allow Settings screen's notification button to request Android's real listener permission.
  document.addEventListener('click', function (event) {
    var target = event.target && event.target.closest ? event.target.closest('[data-vl-native="notification-access"]') : null;
    if (target) { event.preventDefault(); nativeCall('requestNotificationAccess'); }
  });
  if (nativeReady) {
    try { document.documentElement.dataset.vlNative = 'android'; } catch (_) {}
    var settings = document.getElementById('t-cai');
    if (settings) settings.addEventListener('change', function (event) {
      var id = event.target && event.target.id;
      if (id === 's_pkt') nativeCall('setPocketMode', [!!event.target.checked]);
      if (id === 'bgo' && typeof window.__VL_SET_BG_ENABLED__ === 'function') window.__VL_SET_BG_ENABLED__(!!event.target.checked);
      if (id === 's_lock' && event.target.checked) { event.target.checked = false; if (typeof SET !== 'undefined') SET.lock = false; sayStatus('Chưa hỗ trợ luôn nghe từ khóa khi khóa màn hình. Có thể thử đặt trợ lý mặc định, nhưng Android/thiết bị vẫn phải cho phép VoiceInteraction và hotword.'); nativeCall('openDefaultAssistantSettings'); }
    });
    var shakeAt = 0;
    window.addEventListener('devicemotion', function (event) {
      if (typeof SET === 'undefined' || !SET.shake || !SET.on) return;
      var a = event.accelerationIncludingGravity; if (!a) return;
      var magnitude = Math.sqrt((a.x || 0)*(a.x || 0) + (a.y || 0)*(a.y || 0) + (a.z || 0)*(a.z || 0));
      if (magnitude > 23) { var now = Date.now(); if (now - shakeAt < 1200) { shakeAt = 0; if (typeof window.go === 'function') window.go('tro'); window.listen(); } else shakeAt = now; }
    }, { passive: true });
    document.addEventListener('play', function (event) {
      if (event.target && event.target.tagName === 'VIDEO') nativeCall('setVideoPlaying', [true]);
    }, true);
    document.addEventListener('pause', function (event) {
      if (event.target && event.target.tagName === 'VIDEO') nativeCall('setVideoPlaying', [false]);
    }, true);
    document.addEventListener('ended', function (event) {
      if (event.target && event.target.tagName === 'VIDEO') nativeCall('setVideoPlaying', [false]);
    }, true);
    try { if (typeof SET !== 'undefined') nativeCall('setPocketMode', [!!SET.pocket]); } catch (_) {}
    window.VLNative.refreshPermissions();
    window.VLNative.refreshTtsEngines();
    document.addEventListener('visibilitychange', function () { if (!document.hidden) { window.VLNative.refreshPermissions(); window.VLNative.refreshTtsEngines(); } });
    sayStatus('Android native đã kết nối. Cấp quyền Micro, TTS và Đọc thông báo trong Cài đặt để sử dụng đầy đủ.');
  }
})();
