# Monthly Budget — Android project

**அம்சங்கள்**
- LKR வருமானம் / செலவு சேர்த்தல்
- நடப்பு மாத வருமானம், செலவு, மீதித் தொகை கணக்கீடு
- பரிவர்த்தனை பட்டியல் மற்றும் நீக்குதல்
- Light / Dark theme மாற்றம்
- தரவு இந்த Android போனில் மட்டும் சேமிக்கப்படும் (SharedPreferences); இணைய அனுமதி தேவையில்லை
- தினசரி மற்றும் மாதாந்திர notification reminders (Android notification permission தேவை)
- Daily மற்றும் monthly expense limit; 80% / limit மீறல் நிலைக்கு Cartoon Boy வழிகாட்டல்
- Offline Cartoon Boy budget buddy (முன்கூட்டியே அமைக்கப்பட்ட விதிகளின் அடிப்படையில் ஆலோசனை; AI chatbot அல்ல)

## APK உருவாக்குவது
1. Android Studio-வை நிறுவி இந்த `MonthlyBudget` project folder-ஐ Open செய்யவும்.
2. Gradle sync முடிந்ததும் **Build → Build Bundle(s) / APK(s) → Build APK(s)** தேர்வு செய்யவும்.
3. APK பொதுவாக `app/build/outputs/apk/debug/app-debug.apk` இடத்தில் உருவாகும்.

**குறிப்பு:** Monthly reminder Android alarm-ல் சுமார் 30 நாள் இடைவெளியில் மீண்டும் வரும்; Android battery settings காரணமாக notification நேரம் மாறலாம். இந்த project source code தயார். இங்கு Android SDK/Gradle build environment இல்லாததால் APK-ஐ இங்கே compile செய்து சோதிக்க முடியவில்லை. Android Studio-வில் build செய்த பிறகே install செய்யக்கூடிய APK கிடைக்கும்.
