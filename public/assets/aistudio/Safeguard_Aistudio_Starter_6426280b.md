# SafeGuard — الأساس البرمجي المقوّى لتطبيق حجب الكلمات (Android / Kotlin)

> **تعليمات لـ Google AI Studio (انسخ هذا الملف كاملاً وألصقه في بداية المحادثة):**
> أنا أبني تطبيق أندرويد أصلي بلغة **Kotlin** يعمل **أوفلاين بالكامل (Offline-First)** لحجب الكلمات المحظورة عبر `AccessibilityService` مع **منع التجاوز** (Device Admin + قفل زمني صارم Strict Lock + حماية شاملة لإعدادات النظام + طرد فوري متكرر بلا توقف).
> في الأسفل يوجد **المحرك الأساسي الكامل والجاهز للبناء** (Gradle + Manifest + AccessibilityService + DeviceAdminReceiver + StrictLock/PIN + التطبيع العربي/الإنجليزي + GitHub Actions).
> **المطلوب منك عند الإكمال:**
> 1. **حافظ على المحرك الأساسي** (`core/` و `service/` و `admin/` و `AndroidManifest.xml` و `res/xml/`) كما هو بدون كسر الصلاحيات أو تغيير الحزمة `com.safeguard.blocker`.
> 2. أكمل واجهات المستخدم (UI) باللغة **العربية (RTL)** بأسلوب Material 3 هادئ ونظيف (استخدم Views / XML بدون Jetpack Compose حتى يظل البناء سريعاً ومضموناً على GitHub Actions).
> 3. أضف الشاشات التالية فوق هذا الأساس:
>    - شاشة إدارة الكلمات المحظورة (إضافة كلمات مسموحة دائماً، أما **حذف كلمة** فمقفل أثناء وضع القفل الصارم أو يتطلب PIN).
>    - شاشة **القفل الصارم (Strict Lock)**: اختيار مدة القفل (مثلاً 24 ساعة / 3 أيام / 7 أيام) بدون إمكانية الإلغاء قبل انتهاء الوقت، مع خيار رمز PIN اختياري لشخص موثوق.
>    - شاشة استثناء التطبيقات الآمنة (لاختيار تطبيقات الدراسة أو المصحف فقط).
>    - بطاقة إرشادية لتفعيل: (1) إمكانية الوصول، (2) مسؤول الجهاز Device Admin، (3) التشغيل التلقائي وإلغاء قيود البطارية لأجهزة شاومي/ريدمي.

---

## 1. هيكل المشروع (Folder Structure)

```text
SafeGuard/
├── .github/
│   └── workflows/
│       └── build-apk.yml
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/
        │   ├── values/
        │   │   ├── strings.xml
        │   │   └── themes.xml
        │   └── xml/
        │       ├── accessibility_service_config.xml
        │       └── device_admin.xml
        └── java/com/safeguard/blocker/
            ├── admin/
            │   └── SafeGuardDeviceAdmin.kt
            ├── core/
            │   ├── TextNormalizer.kt
            │   ├── KeywordRepository.kt
            │   └── LockManager.kt
            ├── service/
            │   └── SafeGuardAccessibilityService.kt
            └── ui/
                ├── MainActivity.kt
                └── BlockedActivity.kt
```

---

## 2. ملفات البناء (Gradle)

### `settings.gradle.kts`
```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "SafeGuard"
include(":app")
```

### `build.gradle.kts` (المجلد الرئيسي)
```kotlin
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}
```

### `gradle.properties`
```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

### `app/build.gradle.kts`
```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.safeguard.blocker"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.safeguard.blocker"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
}
```

---

## 3. ملفات النظام والموارد (Manifest & XML)

### `app/src/main/AndroidManifest.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <application
        android:allowBackup="false"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.SafeGuard">

        <activity
            android:name=".ui.MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".ui.BlockedActivity"
            android:exported="false"
            android:excludeFromRecents="true"
            android:launchMode="singleTop"
            android:taskAffinity="" />

        <service
            android:name=".service.SafeGuardAccessibilityService"
            android:exported="false"
            android:label="@string/app_name"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service_config" />
        </service>

        <receiver
            android:name=".admin.SafeGuardDeviceAdmin"
            android:description="@string/device_admin_description"
            android:exported="true"
            android:label="@string/app_name"
            android:permission="android.permission.BIND_DEVICE_ADMIN">
            <meta-data
                android:name="android.app.device_admin"
                android:resource="@xml/device_admin" />
            <intent-filter>
                <action android:name="android.app.action.DEVICE_ADMIN_ENABLED" />
            </intent-filter>
        </receiver>

    </application>
</manifest>
```

### `app/src/main/res/xml/accessibility_service_config.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowContentChanged|typeViewTextChanged|typeWindowStateChanged|typeViewFocused"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagDefault|flagReportViewIds|flagRetrieveInteractiveWindows"
    android:canRetrieveWindowContent="true"
    android:description="@string/accessibility_service_description"
    android:notificationTimeout="100" />
```

### `app/src/main/res/xml/device_admin.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<device-admin xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-policies>
        <!-- مطلوب فقط لمنع إلغاء تثبيت التطبيق بسهولة من النظام -->
    </uses-policies>
</device-admin>
```

### `app/src/main/res/values/strings.xml`
```xml
<resources>
    <string name="app_name">حارس الشاشة</string>
    <string name="accessibility_service_description">يراقب الكلمات المحظورة على الشاشة ويحمي الإعدادات من التعطيل أوفلاين بالكامل.</string>
    <string name="device_admin_description">يمنع إلغاء تثبيت التطبيق أثناء تفعيل وضع الحماية.</string>
</resources>
```

### `app/src/main/res/values/themes.xml`
```xml
<resources>
    <style name="Theme.SafeGuard" parent="Theme.Material3.DayNight.NoActionBar">
        <item name="colorPrimary">#1B5E20</item>
        <item name="colorOnPrimary">#FFFFFF</item>
    </style>
</resources>
```

---

## 4. منع إلغاء التثبيت (Device Admin)

### `app/src/main/java/com/safeguard/blocker/admin/SafeGuardDeviceAdmin.kt`
```kotlin
package com.safeguard.blocker.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class SafeGuardDeviceAdmin : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "إلغاء صلاحية المسؤول سيؤدي لتعطيل الحماية. يرجى الالتزام بوضع القفل."
    }
}
```

---

## 5. المحرك الأساسي (Core Engine — Kotlin)

### `app/src/main/java/com/safeguard/blocker/core/TextNormalizer.kt`
```kotlin
package com.safeguard.blocker.core

import java.util.Locale

object TextNormalizer {

    private val ARABIC_DIACRITICS = Regex("[\\u064B-\\u065F\\u0670\\u0640]")
    private val NON_WORD_CHARS = Regex("[^\\p{L}\\p{N}\\s]+")
    private val MULTI_SPACE = Regex("\\s+")

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        var text = input.lowercase(Locale.ROOT)
        text = ARABIC_DIACRITICS.replace(text, "")
        text = text
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
        text = NON_WORD_CHARS.replace(text, " ")
        return MULTI_SPACE.replace(text, " ").trim()
    }

    /**
     * مطابقة حدود الكلمة لتجنب الحجب الخاطئ داخل كلمات طبيعية.
     */
    fun containsBlockedKeyword(rawText: String, normalizedKeywords: Set<String>): String? {
        if (rawText.isBlank() || normalizedKeywords.isEmpty()) return null
        val normalizedText = " ${normalize(rawText)} "
        if (normalizedText.length <= 2) return null

        for (keyword in normalizedKeywords) {
            if (keyword.isBlank()) continue
            if (normalizedText.contains(" $keyword ")) {
                return keyword
            }
        }
        return null
    }
}
```

### `app/src/main/java/com/safeguard/blocker/core/KeywordRepository.kt`
```kotlin
package com.safeguard.blocker.core

import android.content.Context

class KeywordRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "safeguard_prefs"
        private const val KEY_KEYWORDS = "blocked_keywords"
        private const val KEY_EXCLUDED_APPS = "excluded_apps"
        private const val KEY_ENABLED = "protection_enabled"
        private const val KEY_SETTINGS_GUARD = "settings_guard_enabled"

        // أضف كلماتك المحظورة من داخل التطبيق أو استبدل هذه الأمثلة المبدئية
        private val DEFAULT_KEYWORDS = setOf(
            "blockedword1",
            "blockedword2"
        )

        // تطبيقات مستثناة افتراضياً (واجهة النظام واللانشر ولوحات المفاتيح)
        private val DEFAULT_EXCLUDED_APPS = setOf(
            "com.android.systemui",
            "com.miui.home",
            "com.google.android.inputmethod.latin",
            "com.android.inputmethod.latin"
        )
    }

    fun isProtectionEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, true)

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isSettingsGuardEnabled(): Boolean = prefs.getBoolean(KEY_SETTINGS_GUARD, true)

    fun setSettingsGuardEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SETTINGS_GUARD, enabled).apply()
    }

    fun getKeywords(): Set<String> {
        val stored = prefs.getStringSet(KEY_KEYWORDS, null)
        val rawSet = stored ?: DEFAULT_KEYWORDS
        return rawSet.map { TextNormalizer.normalize(it) }.filter { it.isNotBlank() }.toSet()
    }

    fun addKeyword(word: String) {
        val normalized = TextNormalizer.normalize(word)
        if (normalized.isBlank()) return
        val updated = getKeywords().toMutableSet()
        updated.add(normalized)
        prefs.edit().putStringSet(KEY_KEYWORDS, updated).apply()
    }

    fun removeKeyword(word: String) {
        val normalized = TextNormalizer.normalize(word)
        val updated = getKeywords().toMutableSet()
        updated.remove(normalized)
        prefs.edit().putStringSet(KEY_KEYWORDS, updated).apply()
    }

    fun getExcludedApps(): Set<String> {
        val stored = prefs.getStringSet(KEY_EXCLUDED_APPS, null)
        return (stored ?: DEFAULT_EXCLUDED_APPS)
    }

    fun setExcludedApps(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_EXCLUDED_APPS, packages).apply()
    }
}
```

### `app/src/main/java/com/safeguard/blocker/core/LockManager.kt`
```kotlin
package com.safeguard.blocker.core

import android.content.Context
import java.security.MessageDigest

/**
 * يدير طبقتين لمنع التجاوز:
 * 1) القفل الصارم (Strict Lock): يمنع تعديل الإعدادات أو حذف الكلمات حتى ينتهي المؤقت (لا يمكن فتحه حتى بالـ PIN).
 * 2) رمز PIN (اختياري): يمنح فتحاً مؤقتاً لمدة 3 دقائق فقط عندما لا يكون القفل الصارم مفعلاً.
 */
class LockManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "safeguard_lock_prefs"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_UNLOCK_UNTIL = "unlock_until_ms"
        private const val KEY_STRICT_LOCK_UNTIL = "strict_lock_until_ms"
        private const val KEY_LAST_KNOWN_TIME = "last_known_time_ms"
        private const val DEFAULT_UNLOCK_DURATION_MS = 3 * 60 * 1000L
    }

    fun hasPin(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN_HASH, sha256(pin)).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return saved == sha256(pin)
    }

    /**
     * تفعيل القفل الصارم لعدد محدد من الساعات. لا يمكن تقليص المدة بعد تفعيلها.
     */
    fun startStrictLock(hours: Long) {
        val now = safeCurrentTimeMillis()
        val newUntil = now + (hours * 60L * 60L * 1000L)
        val currentUntil = prefs.getLong(KEY_STRICT_LOCK_UNTIL, 0L)
        if (newUntil > currentUntil) {
            prefs.edit()
                .putLong(KEY_STRICT_LOCK_UNTIL, newUntil)
                .putLong(KEY_UNLOCK_UNTIL, 0L)
                .apply()
        }
    }

    fun isStrictLockActive(): Boolean {
        val until = prefs.getLong(KEY_STRICT_LOCK_UNTIL, 0L)
        return safeCurrentTimeMillis() < until
    }

    fun getStrictLockRemainingMs(): Long {
        val until = prefs.getLong(KEY_STRICT_LOCK_UNTIL, 0L)
        return (until - safeCurrentTimeMillis()).coerceAtLeast(0L)
    }

    fun unlockTemporarily(durationMs: Long = DEFAULT_UNLOCK_DURATION_MS): Boolean {
        if (isStrictLockActive()) return false // القفل الصارم لا يُفتح مؤقتاً
        val until = safeCurrentTimeMillis() + durationMs
        prefs.edit().putLong(KEY_UNLOCK_UNTIL, until).apply()
        return true
    }

    fun isSettingsLocked(): Boolean {
        if (isStrictLockActive()) return true
        if (!hasPin()) return false
        val unlockUntil = prefs.getLong(KEY_UNLOCK_UNTIL, 0L)
        return safeCurrentTimeMillis() >= unlockUntil
    }

    fun lockNow() {
        prefs.edit().putLong(KEY_UNLOCK_UNTIL, 0L).apply()
    }

    /**
     * يمنع التحايل عبر ترجيع ساعة الجوال للخلف.
     */
    private fun safeCurrentTimeMillis(): Long {
        val sysNow = System.currentTimeMillis()
        val lastKnown = prefs.getLong(KEY_LAST_KNOWN_TIME, 0L)
        val effectiveNow = maxOf(sysNow, lastKnown)
        if (effectiveNow > lastKnown) {
            prefs.edit().putLong(KEY_LAST_KNOWN_TIME, effectiveNow).apply()
        }
        return effectiveNow
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("sg_salt_$input".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
```

---

## 6. خدمة إمكانية الوصول المقوّاة (Instant Repeat Blocking + Anti-Tamper)

### `app/src/main/java/com/safeguard/blocker/service/SafeGuardAccessibilityService.kt`
```kotlin
package com.safeguard.blocker.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.safeguard.blocker.core.KeywordRepository
import com.safeguard.blocker.core.LockManager
import com.safeguard.blocker.core.TextNormalizer
import com.safeguard.blocker.ui.BlockedActivity

class SafeGuardAccessibilityService : AccessibilityService() {

    private lateinit var repository: KeywordRepository
    private lateinit var lockManager: LockManager

    private var lastScanTimeMs = 0L
    private var lastBlockTimeMs = 0L
    private val recentBlockTimestamps = ArrayDeque<Long>()

    companion object {
        // استجابة سريعة جداً للطرد المتكرر وراء بعض
        private const val SCAN_THROTTLE_MS = 220L
        private const val BLOCK_COOLDOWN_MS = 400L
        private const val STRIKE_WINDOW_MS = 2 * 60 * 1000L // دقيقتان
        private const val MAX_TREE_DEPTH = 12
        private const val MAX_NODES_VISITED = 130

        private val SETTINGS_PACKAGES = setOf(
            "com.android.settings",
            "com.miui.securitycenter",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller"
        )

        // مؤشرات محاولة التعطيل أو التلاعب بالساعة أو الحذف
        private val TAMPER_INDICATORS = setOf(
            "حارس الشاشه",
            "safeguard",
            "امكانيه الوصول",
            "accessibility",
            "الغاء التثبيت",
            "uninstall",
            "فرض الايقاف",
            "force stop",
            "مسح البيانات",
            "clear data",
            "مسؤولو الجهاز",
            "device admin",
            "التاريخ والوقت",
            "date and time"
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        repository = KeywordRepository(applicationContext)
        lockManager = LockManager(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!repository.isProtectionEnabled()) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg in repository.getExcludedApps()) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastBlockTimeMs < BLOCK_COOLDOWN_MS) return

        // 1) فحص فوري للنص المكتوب في الحدث نفسه بدون أي انتظار
        val eventText = event.text?.joinToString(" ") ?: ""
        if (eventText.isNotBlank()) {
            val keywords = repository.getKeywords()
            if (TextNormalizer.containsBlockedKeyword(eventText, keywords) != null) {
                triggerBlock(reason = "keyword")
                return
            }
        }

        // 2) عند فتح نافذة جديدة أو الرجوع للتطبيق (WINDOW_STATE_CHANGED) افحص فوراً بدون throttle
        val isWindowSwitch = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (!isWindowSwitch && (now - lastScanTimeMs < SCAN_THROTTLE_MS)) return
        lastScanTimeMs = now

        val root = rootInActiveWindow ?: return

        // 3) حماية شاملة ضد التلاعب بالإعدادات والحذف والساعة
        if (pkg in SETTINGS_PACKAGES &&
            repository.isSettingsGuardEnabled() &&
            lockManager.isSettingsLocked()
        ) {
            if (containsAnyIndicator(root, TAMPER_INDICATORS)) {
                triggerBlock(reason = "settings_guard")
                return
            }
            return
        }

        // 4) فحص النصوص الظاهرة على الشاشة
        val keywords = repository.getKeywords()
        if (scanNodeTreeForKeywords(root, keywords)) {
            triggerBlock(reason = "keyword")
        }
    }

    private fun scanNodeTreeForKeywords(
        root: AccessibilityNodeInfo,
        keywords: Set<String>
    ): Boolean {
        var visited = 0
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)

        while (stack.isNotEmpty() && visited < MAX_NODES_VISITED) {
            val (node, depth) = stack.removeLast()
            visited++

            val nodeText = node.text?.toString()
            if (!nodeText.isNullOrBlank() &&
                TextNormalizer.containsBlockedKeyword(nodeText, keywords) != null
            ) {
                return true
            }

            val contentDesc = node.contentDescription?.toString()
            if (!contentDesc.isNullOrBlank() &&
                TextNormalizer.containsBlockedKeyword(contentDesc, keywords) != null
            ) {
                return true
            }

            if (depth < MAX_TREE_DEPTH) {
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    stack.addLast(child to (depth + 1))
                }
            }
        }
        return false
    }

    private fun containsAnyIndicator(
        root: AccessibilityNodeInfo,
        indicators: Set<String>
    ): Boolean {
        var visited = 0
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)

        while (stack.isNotEmpty() && visited < MAX_NODES_VISITED) {
            val (node, depth) = stack.removeLast()
            visited++

            val normalized = TextNormalizer.normalize(
                "${node.text ?: ""} ${node.contentDescription ?: ""}"
            )
            if (normalized.isNotBlank()) {
                for (indicator in indicators) {
                    if (normalized.contains(indicator)) return true
                }
            }

            if (depth < MAX_TREE_DEPTH) {
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    stack.addLast(child to (depth + 1))
                }
            }
        }
        return false
    }

    private fun triggerBlock(reason: String) {
        val now = SystemClock.elapsedRealtime()
        lastBlockTimeMs = now

        // حساب عدد المحاولات المتكررة خلال آخر دقيقتين لفرض فترة تهدئة عند التكرار
        while (recentBlockTimestamps.isNotEmpty() &&
            now - recentBlockTimestamps.first() > STRIKE_WINDOW_MS
        ) {
            recentBlockTimestamps.removeFirst()
        }
        recentBlockTimestamps.addLast(now)
        val cooldownSeconds = if (recentBlockTimestamps.size >= 3) 30 else 0

        // رجوع ثم خروج للشاشة الرئيسية لقطع الجلسة الحالية فوراً
        performGlobalAction(GLOBAL_ACTION_BACK)
        performGlobalAction(GLOBAL_ACTION_HOME)

        val intent = Intent(this, BlockedActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockedActivity.EXTRA_REASON, reason)
            putExtra(BlockedActivity.EXTRA_COOLDOWN_SEC, cooldownSeconds)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        // لا حاجة لإجراء إضافي
    }
}
```

---

## 7. الواجهات المبدئية (Starter Activities)

### `app/src/main/java/com/safeguard/blocker/ui/BlockedActivity.kt`
```kotlin
package com.safeguard.blocker.ui

import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class BlockedActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_REASON = "block_reason"
        const val EXTRA_COOLDOWN_SEC = "cooldown_seconds"
    }

    private var timer: CountDownTimer? = null
    private var canDismiss = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val reason = intent.getStringExtra(EXTRA_REASON)
        val cooldownSec = intent.getIntExtra(EXTRA_COOLDOWN_SEC, 0)

        val message = if (reason == "settings_guard") {
            "إعدادات الحماية مقفلة حالياً لمنع التجاوز."
        } else {
            "تم إغلاق الصفحة تلقائياً لحمايتك.\nخذ نفساً عميقاً وتابع يومك."
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
        }

        val titleView = TextView(this).apply {
            text = "تم تفعيل الحماية"
            textSize = 24f
            gravity = Gravity.CENTER
        }

        val bodyView = TextView(this).apply {
            text = message
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 48)
        }

        val closeBtn = Button(this).apply {
            text = "العودة"
            setOnClickListener {
                if (canDismiss) finish()
            }
        }

        layout.addView(titleView)
        layout.addView(bodyView)
        layout.addView(closeBtn)
        setContentView(layout)

        // منع زر الرجوع أثناء فترة التهدئة الإجبارية عند تكرار المحاولات
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (canDismiss) finish()
            }
        })

        if (cooldownSec > 0) {
            canDismiss = false
            closeBtn.isEnabled = false
            timer = object : CountDownTimer(cooldownSec * 1000L, 1000L) {
                override fun onTick(millisUntilFinished: Long) {
                    val sec = (millisUntilFinished / 1000L) + 1
                    closeBtn.text = "انتظر $sec ثانية..."
                }

                override fun onFinish() {
                    canDismiss = true
                    closeBtn.isEnabled = true
                    closeBtn.text = "العودة"
                }
            }.start()
        }
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}
```

### `app/src/main/java/com/safeguard/blocker/ui/MainActivity.kt`
```kotlin
package com.safeguard.blocker.ui

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.safeguard.blocker.admin.SafeGuardDeviceAdmin
import com.safeguard.blocker.service.SafeGuardAccessibilityService

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }

        statusText = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        val accessibilityBtn = Button(this).apply {
            text = "1. تفعيل خدمة إمكانية الوصول"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val adminBtn = Button(this).apply {
            text = "2. تفعيل منع إلغاء التثبيت (Device Admin)"
            setOnClickListener {
                val component = ComponentName(this@MainActivity, SafeGuardDeviceAdmin::class.java)
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "تفعيل هذه الصلاحية يمنع حذف التطبيق بسهولة أثناء وضع القفل."
                    )
                }
                startActivity(intent)
            }
        }

        layout.addView(statusText)
        layout.addView(accessibilityBtn)
        layout.addView(adminBtn)
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val active = isAccessibilityServiceEnabled()
        statusText.text = if (active) {
            "الحماية فعّالة الآن"
        } else {
            "الحماية متوقفة — فعّل خدمة (حارس الشاشة) من الإعدادات"
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = "$packageName/${SafeGuardAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
```

---

## 8. ملف البناء التلقائي على GitHub Actions

### `.github/workflows/build-apk.yml`
```yaml
name: Build SafeGuard APK

on:
  push:
    branches: [ "main" ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.7'

      - name: Build Debug APK
        run: gradle assembleDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: SafeGuard-Debug-APK
          path: app/build/outputs/apk/debug/app-debug.apk
```
