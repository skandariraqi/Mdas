package com.example.meeting

enum class VideoQualityPreset(val labelAr: String, val maxResolution: Int, val audioOnly: Boolean) {
    HD("جودة فائقة HD", 720, false),
    DATA_SAVER("توفير البيانات", 360, false),
    AUDIO_ONLY("صوت فقط", 180, true)
}

data class PreJoinConfig(
    val displayName: String,
    val startAudioMuted: Boolean = false,
    val startVideoMuted: Boolean = false,
    val qualityPreset: VideoQualityPreset = VideoQualityPreset.HD,
    val passcode: String = "",
    val enableCaptionsOnJoin: Boolean = false
)

object JitsiHtmlBuilder {

    fun buildJitsiEmbedHtml(
        jitsiRoomName: String,
        displayName: String,
        email: String,
        isDarkMode: Boolean,
        startAudioMuted: Boolean = false,
        startVideoMuted: Boolean = false,
        qualityPreset: VideoQualityPreset = VideoQualityPreset.HD,
        roomPasscode: String = ""
    ): String {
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
                .retry-btn {
                  background: #0B6E5C;
                  color: #fff;
                  border: none;
                  padding: 12px 22px;
                  border-radius: 12px;
                  font-size: 15px;
                  font-weight: bold;
                }
              </style>
              <script src="https://meet.jit.si/external_api.js"></script>
            </head>
            <body>
              <div id="status-overlay">
                <div class="spinner"></div>
                <div id="status-text">جاري الاتصال بغرفة الاجتماع وتطبيق إعدادات الجودة والخصوصية...</div>
              </div>
              <div id="jitsi-root"></div>
              <script>
                let api = null;
                function hideOverlay() {
                  const ov = document.getElementById('status-overlay');
                  if (ov) ov.style.display = 'none';
                }
                function showError(msg) {
                  const ov = document.getElementById('status-overlay');
                  if (!ov) return;
                  ov.style.display = 'flex';
                  ov.innerHTML = '<div style="font-size:16px;margin-bottom:8px;">' + msg + '</div>' +
                    '<button class="retry-btn" onclick="location.reload()">إعادة المحاولة</button>';
                }
                function startJitsi() {
                  try {
                    if (typeof JitsiMeetExternalAPI === 'undefined') {
                      hideOverlay();
                      const root = document.getElementById('jitsi-root');
                      const iframe = document.createElement('iframe');
                      iframe.src = 'https://meet.jit.si/$safeRoom#config.prejoinPageEnabled=false&config.startWithAudioMuted=$startAudioMuted&config.startWithVideoMuted=$effectiveVideoMuted&userInfo.displayName=' + encodeURIComponent('$safeName');
                      iframe.allow = 'camera; microphone; fullscreen; display-capture; autoplay; clipboard-write';
                      iframe.style.width = '100%';
                      iframe.style.height = '100%';
                      iframe.style.border = '0';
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
                        startWithAudioMuted: $startAudioMuted,
                        startWithVideoMuted: $effectiveVideoMuted,
                        startAudioOnly: ${qualityPreset.audioOnly},
                        resolution: ${qualityPreset.maxResolution},
                        disableDeepLinking: true,
                        enableNoAudioDetection: true,
                        enableNoisyMicDetection: true
                      },
                      interfaceConfigOverwrite: {
                        SHOW_JITSI_WATERMARK: false,
                        SHOW_WATERMARK_FOR_GUESTS: false,
                        MOBILE_APP_PROMO: false,
                        TOOLBAR_BUTTONS: [
                          'microphone', 'camera', 'desktop', 'chat',
                          'raisehand', 'participants-pane', 'tileview',
                          'closedcaptions', 'security', 'fullscreen', 'hangup'
                        ]
                      }
                    };
                    api = new JitsiMeetExternalAPI('meet.jit.si', options);
                    setTimeout(hideOverlay, 1800);

                    api.addListener('videoConferenceJoined', function(e) {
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
                  } catch (err) {
                    showError('تعذر الاتصال بخادم الاجتماع المرئي. يرجى التحقق من اتصال الإنترنت.');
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
