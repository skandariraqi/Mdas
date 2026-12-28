package com.example.meeting

import android.net.Uri

enum class VideoQualityPreset(val labelAr: String, val maxResolution: Int, val audioOnly: Boolean) {
    HD("جودة فائقة HD", 720, false),
    DATA_SAVER("توفير البيانات", 360, false),
    AUDIO_ONLY("صوت فقط", 180, true)
}

data class MeetingServerPreset(
    val domain: String,
    val labelAr: String,
    val descriptionAr: String
)

data class PreJoinConfig(
    val displayName: String,
    val startAudioMuted: Boolean = false,
    val startVideoMuted: Boolean = false,
    val qualityPreset: VideoQualityPreset = VideoQualityPreset.HD,
    val passcode: String = "",
    val enableCaptionsOnJoin: Boolean = false
)

object JitsiHtmlBuilder {

    const val DEFAULT_MEETING_SERVER_DOMAIN = "meet.ffmuc.net"

    val OPEN_SERVER_PRESETS: List<MeetingServerPreset> = listOf(
        MeetingServerPreset(
            domain = "meet.ffmuc.net",
            labelAr = "الخادم المفتوح الرئيسي (موصى به)",
            descriptionAr = "مجاني بدون تسجيل مشرف أو حد زمني (أوروبا)"
        ),
        MeetingServerPreset(
            domain = "jitsi.riot.im",
            labelAr = "خادم مجتمعي احتياطي 1",
            descriptionAr = "خادم مفتوح وسريع بدون قيود تسجيل"
        ),
        MeetingServerPreset(
            domain = "meet.guifi.net",
            labelAr = "خادم مجتمعي احتياطي 2",
            descriptionAr = "خادم بديل مفتوح للغرف والاجتماعات"
        ),
        MeetingServerPreset(
            domain = "meet.jit.si",
            labelAr = "خادم Jitsi العام",
            descriptionAr = "قد يتطلب تسجيل مشرف بعد 5 دقائق"
        )
    )

    fun normalizeMeetingDomain(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .lowercase()
            .replace(Regex("[^a-z0-9.-]"), "")
        return if (cleaned.contains(".") && cleaned.length in 4..120 && !cleaned.startsWith(".") && !cleaned.endsWith(".")) {
            cleaned
        } else {
            DEFAULT_MEETING_SERVER_DOMAIN
        }
    }

    fun nextFallbackDomain(currentDomain: String): String {
        val normalized = normalizeMeetingDomain(currentDomain)
        val domains = OPEN_SERVER_PRESETS.map { it.domain }
        val idx = domains.indexOf(normalized)
        return if (idx >= 0) domains[(idx + 1) % domains.size] else DEFAULT_MEETING_SERVER_DOMAIN
    }

    /**
     * Strips Android WebView markers ("; wv" and "Version/x.y") from the User-Agent string
     * so WebRTC meeting servers recognize standard Chrome for Android and enable full camera/mic access.
     */
    fun sanitizeWebViewUserAgent(defaultUserAgent: String?): String {
        val base = defaultUserAgent.orEmpty().trim()
        if (base.isBlank()) {
            return "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
        return base
            .replace("; wv)", ")")
            .replace("; wv;", ";")
            .replace(Regex("\\sVersion/\\d+(?:\\.\\d+)?\\s"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    /**
     * Builds a direct top-level HTTPS meeting URL with JSON-formatted hash parameters.
     * Loading this URL directly via WebView.loadUrl() avoids nested-iframe Permissions-Policy
     * blocks so hardware camera and microphone open reliably on all Android devices.
     */
    fun buildDirectRoomUrl(
        jitsiRoomName: String,
        displayName: String,
        email: String = "",
        startAudioMuted: Boolean = false,
        startVideoMuted: Boolean = false,
        qualityPreset: VideoQualityPreset = VideoQualityPreset.HD,
        serverDomain: String = DEFAULT_MEETING_SERVER_DOMAIN
    ): String {
        val safeDomain = normalizeMeetingDomain(serverDomain)
        val safeRoom = jitsiRoomName.trim().replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "LiqaaRoom" }
        val effectiveVideoMuted = startVideoMuted || qualityPreset.audioOnly
        val cleanDisplayName = displayName.trim().ifBlank { "مستخدم مَدَى سَدْف" }.replace("\"", "")
        val cleanEmail = email.trim().replace("\"", "")

        val params = mutableListOf(
            "config.prejoinPageEnabled=false",
            "config.prejoinConfig.enabled=false",
            "config.disableDeepLinking=true",
            "config.enableWelcomePage=false",
            "config.disableInitialGUM=false",
            "config.startWithAudioMuted=$startAudioMuted",
            "config.startWithVideoMuted=$effectiveVideoMuted",
            "config.startAudioOnly=${qualityPreset.audioOnly}",
            "config.resolution=${qualityPreset.maxResolution}",
            "config.channelLastN=8",
            "config.disableAP=false",
            "config.enableNoAudioDetection=true",
            "config.enableNoisyMicDetection=true",
            "interfaceConfig.MOBILE_APP_PROMO=false",
            "interfaceConfig.SHOW_JITSI_WATERMARK=false",
            "interfaceConfig.SHOW_WATERMARK_FOR_GUESTS=false",
            "userInfo.displayName=%22${Uri.encode(cleanDisplayName)}%22"
        )
        if (cleanEmail.isNotBlank()) {
            params.add("userInfo.email=%22${Uri.encode(cleanEmail)}%22")
        }
        return "https://$safeDomain/$safeRoom#${params.joinToString("&")}"
    }

    /**
     * Builds JavaScript to control the live top-level meeting page (toggleAudio, toggleVideo, etc.)
     * using window.APP.conference with DOM button fallbacks.
     */
    fun buildDirectControlJs(command: String, argument: String? = null): String {
        val safeArg = argument?.let { escapeJs(it) } ?: ""
        return when (command) {
            "toggleAudio" -> """
                (function(){
                  try {
                    if (window.APP && APP.conference && APP.conference.toggleAudioMuted) {
                      APP.conference.toggleAudioMuted(); return 'ok';
                    }
                    var btn = document.querySelector('[aria-label*="microphone" i],[aria-label*="mute" i],[aria-label*="الميكروفون"],[aria-label*="كتم"],[data-testid="toolbox-audio"]');
                    if (btn) { btn.click(); return 'clicked'; }
                  } catch(e) {}
                  return 'noop';
                })();
            """.trimIndent()
            "toggleVideo" -> """
                (function(){
                  try {
                    if (window.APP && APP.conference && APP.conference.toggleVideoMuted) {
                      APP.conference.toggleVideoMuted(); return 'ok';
                    }
                    var btn = document.querySelector('[aria-label*="camera" i],[aria-label*="video" i],[aria-label*="الكاميرا"],[aria-label*="الفيديو"],[data-testid="toolbox-video"]');
                    if (btn) { btn.click(); return 'clicked'; }
                  } catch(e) {}
                  return 'noop';
                })();
            """.trimIndent()
            "toggleTileView" -> """
                (function(){
                  try {
                    var btn = document.querySelector('[aria-label*="tile" i],[aria-label*="الشبكة"],[data-testid="toolbox-tileview"]');
                    if (btn) { btn.click(); return 'clicked'; }
                  } catch(e) {}
                  return 'noop';
                })();
            """.trimIndent()
            "sendChatMessage" -> """
                (function(){
                  try {
                    if (window.APP && APP.conference && APP.conference.sendTextMessage) {
                      APP.conference.sendTextMessage('$safeArg'); return 'ok';
                    }
                  } catch(e) {}
                  return 'noop';
                })();
            """.trimIndent()
            "password" -> """
                (function(){
                  try {
                    if (window.APP && APP.conference && APP.conference.lockRoom) {
                      APP.conference.lockRoom('$safeArg'); return 'ok';
                    }
                  } catch(e) {}
                  return 'noop';
                })();
            """.trimIndent()
            else -> "void(0);"
        }
    }

    fun buildJitsiEmbedHtml(
        jitsiRoomName: String,
        displayName: String,
        email: String,
        isDarkMode: Boolean,
        startAudioMuted: Boolean = false,
        startVideoMuted: Boolean = false,
        qualityPreset: VideoQualityPreset = VideoQualityPreset.HD,
        roomPasscode: String = "",
        serverDomain: String = DEFAULT_MEETING_SERVER_DOMAIN
    ): String {
        val safeDomain = escapeJs(normalizeMeetingDomain(serverDomain))
        val safeRoom = escapeJs(jitsiRoomName)
        val safeName = escapeJs(displayName)
        val safeEmail = escapeJs(email)
        val safePass = escapeJs(roomPasscode)
        val bgHex = if (isDarkMode) "#0B1311" else "#10231F"
        val effectiveVideoMuted = startVideoMuted || qualityPreset.audioOnly

        return """
            <!DOCTYPE html>
            <html lang="ar" dir="rtl">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
              <style>
                html, body, #jitsi-root {
                  margin: 0;
                  padding: 0;
                  width: 100%;
                  height: 100%;
                  overflow: hidden;
                  background: $bgHex;
                  font-family: sans-serif;
                  color: #ffffff;
                }
                #status-overlay {
                  position: fixed;
                  inset: 0;
                  display: flex;
                  flex-direction: column;
                  align-items: center;
                  justify-content: center;
                  gap: 14px;
                  background: $bgHex;
                  z-index: 10;
                  text-align: center;
                  padding: 24px;
                }
                .spinner {
                  width: 42px;
                  height: 42px;
                  border: 4px solid rgba(86, 223, 196, 0.25);
                  border-top-color: #56DFC4;
                  border-radius: 50%;
                  animation: spin 0.9s linear infinite;
                }
                @keyframes spin { to { transform: rotate(360deg); } }
                .btn-row {
                  display: flex;
                  gap: 10px;
                  flex-wrap: wrap;
                  justify-content: center;
                }
                .retry-btn {
                  background: #0B6E5C;
                  color: #fff;
                  border: none;
                  padding: 12px 20px;
                  border-radius: 12px;
                  font-size: 14px;
                  font-weight: bold;
                }
                .alt-btn {
                  background: #C99B3B;
                  color: #082E27;
                  border: none;
                  padding: 12px 20px;
                  border-radius: 12px;
                  font-size: 14px;
                  font-weight: bold;
                }
                .server-pill {
                  font-size: 12px;
                  color: #A7D3C9;
                  background: rgba(255,255,255,0.08);
                  padding: 6px 12px;
                  border-radius: 999px;
                }
              </style>
              <script src="https://$safeDomain/external_api.js" onerror="window.__jitsiApiLoadError=true;"></script>
            </head>
            <body>
              <div id="status-overlay">
                <div class="spinner"></div>
                <div id="status-text">جاري الاتصال بغرفة الاجتماع وتهيئة الصوت والبث...</div>
                <div class="server-pill">الخادم: $safeDomain</div>
              </div>
              <div id="jitsi-root"></div>
              <script>
                let api = null;
                let joinedOnce = false;
                function hideOverlay() {
                  const ov = document.getElementById('status-overlay');
                  if (ov) ov.style.display = 'none';
                }
                function requestFallbackServer() {
                  if (window.LiqaaBridge && window.LiqaaBridge.onSwitchServerRequested) {
                    window.LiqaaBridge.onSwitchServerRequested();
                  } else {
                    location.reload();
                  }
                }
                function showError(msg) {
                  const ov = document.getElementById('status-overlay');
                  if (!ov) return;
                  ov.style.display = 'flex';
                  ov.innerHTML = '<div style="font-size:16px;margin-bottom:6px;line-height:1.6;">' + msg + '</div>' +
                    '<div class="server-pill">الخادم الحالي: $safeDomain</div>' +
                    '<div class="btn-row">' +
                    '<button class="retry-btn" onclick="location.reload()">إعادة المحاولة</button>' +
                    '<button class="alt-btn" onclick="requestFallbackServer()">التبديل لخادم بديل</button>' +
                    '</div>';
                }
                function startJitsi() {
                  try {
                    if (window.__jitsiApiLoadError || typeof JitsiMeetExternalAPI === 'undefined') {
                      hideOverlay();
                      const root = document.getElementById('jitsi-root');
                      const iframe = document.createElement('iframe');
                      iframe.src = 'https://$safeDomain/$safeRoom#config.prejoinPageEnabled=false&config.prejoinConfig.enabled=false&config.disableDeepLinking=true&config.startWithAudioMuted=$startAudioMuted&config.startWithVideoMuted=$effectiveVideoMuted&config.startAudioOnly=${qualityPreset.audioOnly}&userInfo.displayName=' + encodeURIComponent('$safeName');
                      iframe.allow = 'camera; microphone; fullscreen; display-capture; autoplay; clipboard-write';
                      iframe.style.width = '100%';
                      iframe.style.height = '100%';
                      iframe.style.border = '0';
                      iframe.onerror = function() {
                        showError('تعذر الاتصال بخادم البث الحالي. يمكنك التبديل لخادم بديل فوراً.');
                      };
                      root.appendChild(iframe);
                      if (window.LiqaaBridge) window.LiqaaBridge.onConferenceJoined('$safeName');
                      return;
                    }
                    const options = {
                      roomName: '$safeRoom',
                      width: '100%',
                      height: '100%',
                      parentNode: document.getElementById('jitsi-root'),
                      lang: 'ar',
                      userInfo: {
                        displayName: '$safeName',
                        email: '$safeEmail'
                      },
                      configOverwrite: {
                        prejoinPageEnabled: false,
                        prejoinConfig: { enabled: false },
                        enableWelcomePage: false,
                        startWithAudioMuted: $startAudioMuted,
                        startWithVideoMuted: $effectiveVideoMuted,
                        startAudioOnly: ${qualityPreset.audioOnly},
                        resolution: ${qualityPreset.maxResolution},
                        channelLastN: 8,
                        disableDeepLinking: true,
                        enableNoAudioDetection: true,
                        enableNoisyMicDetection: true,
                        disableAP: false
                      },
                      interfaceConfigOverwrite: {
                        SHOW_JITSI_WATERMARK: false,
                        SHOW_WATERMARK_FOR_GUESTS: false,
                        MOBILE_APP_PROMO: false,
                        DISABLE_JOIN_LEAVE_NOTIFICATIONS: false,
                        TOOLBAR_BUTTONS: [
                          'microphone', 'camera', 'chat',
                          'raisehand', 'participants-pane', 'tileview',
                          'closedcaptions', 'security', 'fullscreen', 'hangup'
                        ]
                      }
                    };
                    api = new JitsiMeetExternalAPI('$safeDomain', options);
                    setTimeout(hideOverlay, 2200);

                    api.addListener('videoConferenceJoined', function(e) {
                      joinedOnce = true;
                      hideOverlay();
                      if ('$safePass'.length > 0) {
                        try { api.executeCommand('password', '$safePass'); } catch (ex) {}
                      }
                      if (window.LiqaaBridge) {
                        window.LiqaaBridge.onConferenceJoined(e.displayName || '$safeName');
                      }
                    });
                    api.addListener('participantJoined', function(p) {
                      if (window.LiqaaBridge) {
                        window.LiqaaBridge.onParticipantJoined(p.id || '', p.displayName || 'مشارك');
                      }
                    });
                    api.addListener('participantLeft', function(p) {
                      if (window.LiqaaBridge) {
                        window.LiqaaBridge.onParticipantLeft(p.id || '');
                      }
                    });
                    api.addListener('incomingMessage', function(m) {
                      if (window.LiqaaBridge) {
                        window.LiqaaBridge.onIncomingMessage(m.from || 'مشارك', m.message || '');
                      }
                    });
                    api.addListener('audioMuteStatusChanged', function(s) {
                      if (window.LiqaaBridge) window.LiqaaBridge.onAudioMuteChanged(Boolean(s.muted));
                    });
                    api.addListener('videoMuteStatusChanged', function(s) {
                      if (window.LiqaaBridge) window.LiqaaBridge.onVideoMuteChanged(Boolean(s.muted));
                    });
                    api.addListener('screenSharingStatusChanged', function(s) {
                      if (window.LiqaaBridge) window.LiqaaBridge.onScreenShareChanged(Boolean(s.on));
                    });
                    api.addListener('tileViewChanged', function(s) {
                      if (window.LiqaaBridge) window.LiqaaBridge.onTileViewChanged(Boolean(s.enabled));
                    });
                    api.addListener('readyToClose', function() {
                      if (window.LiqaaBridge) window.LiqaaBridge.onReadyToClose();
                    });
                    api.addListener('errorOccurred', function(err) {
                      if (!joinedOnce) {
                        showError('تعذر الانضمام عبر الخادم الحالي. جرّب التبديل لخادم بديل.');
                      }
                    });
                  } catch (err) {
                    showError('تعذر الاتصال بخادم الاجتماع المرئي. يرجى التحقق من اتصال الإنترنت أو التبديل لخادم بديل.');
                  }
                }
                window.liqaaCommand = function(cmd, arg) {
                  if (!api) return;
                  try {
                    if (arg !== undefined && arg !== null) {
                      api.executeCommand(cmd, arg);
                    } else {
                      api.executeCommand(cmd);
                    }
                  } catch (e) {}
                };
                startJitsi();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeJs(value: String): String =
        value.replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", " ")
}
