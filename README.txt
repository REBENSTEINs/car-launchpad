Car Launcher (Kotlin + Jetpack Compose), minSdk 31 (Android 12+), landscape.

1. Android Studio -> Open -> selectează folderul CarLauncher, așteaptă Gradle sync.
2. Build > Build APK(s)  (varianta release e semnată cu cheia debug, se instalează direct).
3. Instalează APK-ul pe navigație (USB / adb install app-release.apk).
4. Apasă Home -> alege "Car Launcher" -> "Întotdeauna".

--- Build pe GitHub (fără Android Studio) ---
1. Creează un repository nou pe github.com și urcă TOATE fișierele proiectului (inclusiv folderul .github).
2. Deschide tab-ul Actions -> "Build APK" -> Run workflow (pornește și singur la fiecare upload).
3. După 3-6 minute, intră în rularea terminată și descarcă "CarLauncher-apk" de la Artifacts (zip cu app-release.apk).
