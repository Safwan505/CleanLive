# CleanLive — Android Live Player

Application Android (Kotlin) li katkhallik **ttfarj f live dyal TikTok** (ola ay link `.m3u8` / `.mp4`) f **full screen n9i** bla notifications, bla bars, m3a **Clean Mode** li kaykhbi l UI dyal TikTok web bach ykon wajd l **Screen Broadcast (Mobile Gaming)** f compte TikTok dyalk.

## Chno f l'app?
- **TikTok Live Mode**: Dakhal `@username` ola link dyal live TikTok (`https://www.tiktok.com/@user/live`).
- **Clean Mode (Auto)**: Kaykhbi header/chat/sidebars o kaykebber l video full screen (`100vw × 100vh`) b `object-fit: cover`.
- **Zoom / Rotate / Mute**: Control pill katban ghir ila cliquiti `•••` o katkhba bo7dha mn b3d 3.5s bach ma tbanach f live.
- **Direct URL Mode (ExoPlayer)**: Ila 3andek link `.m3u8` ola `.mp4` direct, katl3bou b Media3 ExoPlayer b Fill / Fit / Stretch.
- **Recent Lives**: Kat7fed akhir lives li fta7tihom bach trj3 lihom b click wa7d.
- **Screen Always On**: L'écran ma katttfaach mn dmo3 live.

## Kifach t-khdem biha m3a TikTok (bla Stream Key)?
1. Fta7 app **TikTok** rasmiya → `+` → **LIVE** → **Mobile Gaming** (Screen share) → **Go LIVE**.
2. Rj3 l **CleanLive**, dkhal `@username` dyal live li bghiti ttfarj fih (ola Paste Link).
3. Cliqui **Open Clean Live**.
4. Khalli **Clean Mode** mcha3el o stakhdam **Zoom** ila bghiti t-filli l'écran 100%.

## Kifach t-generi fichier APK?

### Tariqa 1: GitHub Actions (BLA ma t-installi Android Studio!)
1. Refa3 had dossier l repository jdid f GitHub.
2. Mchi l tab **Actions** → **Build Android APK** → **Run workflow**.
3. Mlli ykammel (2-3 d9ay9), telechargi **`CleanLive-debug-apk`** o installih f tel Android dyalk.

### Tariqa 2: Android Studio
1. Installi **Android Studio** f PC.
2. Fta7 had dossier (`c:\Users\ASUS\Desktop\application`).
3. Mchi l **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
