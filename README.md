# NeonDialer

تطبيق هاتف واتصال افتراضي لنظام Android مبني بلغة **Kotlin** و **Jetpack Compose** بتصميم **Liquid Glass** مستوحى من iOS 26، مع تركيز كامل على الخصوصية (يعمل بالكامل دون اتصال بالإنترنت).

---

## المزايا الرئيسية

- **خصوصية صارمة:**
  - بدون إذن `INTERNET` (محذوف صراحةً عبر `tools:node="remove"`).
  - بدون خدمات Google Play (`GMS`) وبدون أي تحليلات أو تتبع.
  - `android:allowBackup="false"`.
- **واجهة Liquid Glass وتخصيص كامل:**
  - 3 أنماط واجهة: `GLASS`، `NEON`، `EXPRESSIVE`.
  - أوضاع السمة: `SYSTEM`، `LIGHT` (افتراضي)، `DARK`.
  - مجموعات ألوان (`AccentPalette`) و 11 خلفية للقوائم (`ListBg`) بما فيها `PREMIUM_GLASS` مع دعم اختيار خلفية مخصصة من الجهاز.
  - تمويه زجاجي حي عبر `dev.chrisbanes.haze:haze-blur:2.2.0` مع خيار `Auto / Off` وتراجع آمن على Android أقل من 12 أو الأجهزة الضعيفة (`BlurPolicy`).
  - شريط تنقل سفلي عائم (`LiquidDock`) بعدسة زجاجية متحركة لـ 4 تبويبات: المفضلة، الأخيرة، جهات الاتصال، لوحة المفاتيح (مع عزل AGSL Shader لإصدار Android 13+ في `LensShaderApi33.kt`).
- **الاتصال والمكالمات:**
  - إدارة كاملة للمكالمات (`NeonInCallService` + `CallManager`): مكالمات واردة وصادرة، انتظار، دمج، مؤتمر، تبديل بين مكالمتين، كتم، توجيه الصوت (سماعة الأذن / مكبر الصوت / Bluetooth / السماعات السلكية)، DTMF، واختيار شريحة **Dual-SIM**.
  - 5 أنماط أزرار داخل المكالمة (`IOS26`, `CLASSIC`, `HARMONY`, `NOTHING`, `PREMIUM_GLASS`) مع شكل (`ROUND` / `SQUIRCLE`) وتعبئة (`GLASS` / `SOLID`).
  - 6 أنماط رد/رفض (`IOS`, `PIXEL`, `HUAWEI`, `ASUS`, `HONOR`, `NOTHING`) مع إيماءات سحب واهتزاز ودعم RTL.
  - 3 خلفيات شاشة مكالمة: `MATTE`، صورة جهة اتصال مموهة، أو خلفية مخصصة مع شريط تحكم بدرجة التمويه (`callBlur`).
  - إشعارات صامتة عالية الأولوية (`CallNotifier`) لمنع إخفاء أزرار الرد/الرفض على واجهات MIUI/ColorOS/EMUI، مع عدم عرض الشاشة الكاملة والشريط العلوي معًا أبدًا.
  - تنبيه فلاش الكاميرا (`FlashAlert`) أثناء الرنين.
- **لوحة المفاتيح والبحث الذكي:**
  - 6 ثيمات لوحة مفاتيح (`IOS`, `PIXEL`, `HUAWEI`, `NOTHING`, `CLASSIC`, `PREMIUM_GLASS`) قابلة للتحجيم (`0.8x–1.3x`).
  - خطوط مدمجة محليًا في `res/font/`: `Vazirmatn`، `Nunito`، `Inter`، `JetBrains Mono`، `DotGothic16` (مع دعم خط مخصص).
  - بحث **T9** للأحرف اللاتينية والعربية والفارسية مع توحيد الأرقام (العربية/الفارسية إلى ASCII) ومطابقة الأرقام الدولية والمحلية المتكافئة (`+212` / `+98` / `0...`).
- **جهات الاتصال والمكالمات الأخيرة:**
  - تجميع المكالمات حسب اليوم في تمريرة واحدة مع فلتر الكل/الفائتة وبحث فوري وإيماءات سحب قابلة للتخصيص.
  - ملف جهة اتصال مع زر **مكالمة فيديو** يكتشف تطبيقات الفيديو المتاحة (WhatsApp، WhatsApp Business، Telegram، Signal، Google Meet، Viber، Botim، imo، Skype + فيديو الشبكة)، وزر محادثة **WhatsApp** مباشر (`https://wa.me/...`).
  - سجل مكالمات كامل لكل رقم مع إمكانية حذف سجل الرقم بالكامل.
  - فهرس جانبي أبجدي (لاتيني وعربي/فارسي) وإجراءات الضغط المطوّل.
- **تسجيل المكالمات الاختياري (معطّل افتراضيًا):**
  - تسجيل بصيغة AAC `.m4a` مع تجربة مصادر الصوت تلقائيًا (`VOICE_CALL` → `VOICE_RECOGNITION` → `VOICE_COMMUNICATION` → `MIC`) وفحص الصمت في الثانية الأولى.
  - حفظ في `Recordings/Neon Dialer` (Android 12+) أو `Music/Neon Dialer` (Android 7–11) أو مجلد يختاره المستخدم عبر SAF مع إشعار عند التراجع التلقائي.
  - مشغل صوت مدمج داخل صف المكالمة المسجلة (`RecordingPlayer`) ومطابقة تلقائية بالتوقيت والرقم الموحّد بالإضافة لنمط الاسم القديم.
  - خدمة مساعدة اختيارية (`RecordingHelperService`) لا تقرأ محتوى الشاشة (`canRetrieveWindowContent="false"`).
- **7 أيقونات تطبيق قابلة للتبديل** عبر `<activity-alias>`:
  `GLASS_WHITE`، `NEON`، `BUBBLE`، `MATERIAL`، `GLASS_BLACK`، `SUNSET`، `DOT_MATRIX`.
- **11 لغة مع دعم RTL/LTR والتقويم الجلالي:**
  الإنجليزية (`en`)، العربية (`ar`)، الفارسية (`fa` مع تقويم جلالي تلقائي)، الألمانية (`de`)، الفرنسية (`fr`)، الهندية (`hi`)، الصينية (`zh-rCN`)، الكورية (`ko`)، اليابانية (`ja`)، الأردية (`ur`)، البشتو (`ps`).
- **استرداد الأعطال محليًا:** `CrashLog` و `CrashReportActivity` لعرض ونسخ آخر سجل عطل محلي دون تكرار الانهيار.

---

## التقنيات والإصدارات

- **applicationId:** `com.aistudio.neondialer.kxqzvm` (`namespace`: `com.example`)
- **minSdk:** `24` (Android 7.0+) | **targetSdk / compileSdk:** `37`
- **Java:** `17` مع `coreLibraryDesugaring` (`com.android.tools:desugar_jdk_libs:2.1.5`)
- **التخزين:** Jetpack DataStore Preferences (`1.1.7`)
- **التأثير الزجاجي:** Haze Blur (`2.2.0`)

---

## بنية المشروع (`app/src/main/java/com/neondialer/app/`)

```text
├── NeonApp.kt                  # تهيئة CrashLog و AppSettingsStore
├── CrashLog.kt                 # تسجيل الأعطال محليًا
├── CrashReportActivity.kt      # واجهة عرض ونسخ آخر عطل
├── logic/                      # منطق نقي قابل للاختبار
│   ├── PhoneFormatter.kt       # تنسيق وتوحيد ومطابقة الأرقام
│   ├── T9Search.kt             # بحث T9 لاتيني/عربي/فارسي
│   ├── CallGrouping.kt         # تجميع يومي وفلترة وبحث وإيماءات سحب
│   └── JalaliCalendar.kt       # تحويل ميلادي <-> جلالي
├── data/
│   ├── AppSettings.kt          # إعدادات DataStore
│   ├── Repositories.kt         # Contacts / CallLog / BlockedNumbers
│   ├── WallpaperStore.kt       # حفظ الخلفيات محليًا
│   └── ContactApps.kt          # اكتشاف تطبيقات الفيديو و WhatsApp
├── compat/
│   ├── BlurPolicy.kt           # سياسة تفعيل التمويه الحي حسب الجهاز
│   └── DeviceCompat.kt         # طلب الهاتف الافتراضي واختصارات OEM وتبديل الأيقونات
├── telecom/
│   ├── CallManager.kt          # إدارة حالة المكالمات و Dual-SIM والصوت
│   ├── NeonInCallService.kt    # ربط InCallService بالواجهة والإشعارات
│   ├── CallNotifier.kt         # إشعارات الرنين والمكالمات الجارية الصامتة
│   ├── CallActionReceiver.kt   # استقبال أزرار الإشعارات
│   └── FlashAlert.kt           # وميض فلاش الكاميرا
├── recording/
│   ├── RecorderEngine.kt       # محرك تسجيل AAC .m4a
│   ├── RecordingStorage.kt     # التخزين عبر MediaStore و SAF
│   ├── RecordingLibrary.kt     # فهرس التسجيلات الخاص
│   ├── RecordingMatch.kt       # مطابقة التسجيلات مع المكالمات
│   ├── RecordingService.kt     # خدمة ميكروفون أمامية
│   └── RecordingHelperService.kt
└── ui/
    ├── theme/                  # Theme.kt, Glass.kt, Wallpapers.kt
    ├── main/                   # MainScreen, LiquidDock, LensShaderApi33, RecentsScreen,
    │                           # ContactsScreen, KeypadScreen, KeypadSkins, RecordingPlayer,
    │                           # Sheets, SettingsScreen
    └── incall/                 # InCallActivity, InCallScreen, CallButtonStyles, AnswerStyles
```

---

## الاختبارات والبناء

### تشغيل اختبارات الوحدة
```bash
./gradlew :app:testDebugUnitTest --tests "com.neondialer.app.logic.*"
```

### بناء نسخة Release APK موقّعة
اضبط متغيرات البيئة التالية لمفتاح التوقيع (`alias = upload`):
```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"
./gradlew :app:assembleRelease :app:bundleRelease
```

### إصدار تلقائي عبر GitHub Releases
يتضمن المشروع مسار عمل جاهز في `.github/workflows/release.yml`. لإصدار نسخة جديدة تلقائيًا:
1. أنشئ مفتاح توقيع (`alias = upload`):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   base64 -w 0 my-upload-key.jks
   ```
2. أضف الأسرار التالية في **GitHub → Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64`
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
3. ادفع وسم إصدار (Tag) لإنشاء **GitHub Release** مرفقًا بملفي `.apk` و `.aab`:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```

---

## ملاحظة حول النشر والأذونات

هذه النسخة (الخيار B) موجّهة للاستخدام الشخصي / التثبيت الجانبي (**sideloaded APK**) وتتضمن الأذونات الحساسة التالية المطلوبة لتطبيق هاتف افتراضي ومساعد التسجيل الاختياري:
- `READ_CALL_LOG`
- `WRITE_CALL_LOG`
- `BIND_ACCESSIBILITY_SERVICE` (عبر `RecordingHelperService`)

> **ملاحظة:** هذه الأذونات الثلاثة محظورة على مسار **Google Play Creator Program** وتتطلب موافقة مسبقة على حساب Google Play Console قياسي. للنشر على Creator Program يلزم التحويل إلى نسخه متوافقة تعتمد على نوايا النظام دون أذونات سجل المكالمات أو خدمة إمكانية الوصول (`ACTION_DIAL` / `ACTION_SENDTO`).
