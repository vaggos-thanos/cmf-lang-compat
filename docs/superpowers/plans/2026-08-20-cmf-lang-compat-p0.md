# CMF LangCompat P0 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Produce and verify a bilingual Android debug application that transliterates Greek, sanitizes complete emoji graphemes, clones selected notifications without recursion or source interference, and supports physical-watch emoji testing.

**Architecture:** A pure Kotlin/JVM `:text-processing` module owns Greek and emoji transformation. The Android `:app` module owns DataStore settings, Room clone identities, notification parsing/filtering/posting, Compose UI, and platform permissions. P0 ends at a tested APK; contacts are implemented only in the separate P1 plan after this gate passes.

**Tech Stack:** Kotlin 2.x, Android Gradle Plugin 8.9.1+, compile/target SDK 36, minSdk 26, Gradle Kotlin DSL, Jetpack Compose Material 3, Coroutines/Flow, DataStore Preferences, Room, ICU4J, JUnit, Robolectric, AndroidX Test.

**Spec:** `docs/superpowers/specs/2026-08-20-cmf-lang-compat-design.md`

## Global Constraints

- Public name is `CMF LangCompat`, repository/project name is `cmf-lang-compat`, application ID/root namespace is `dev.vaggos.cmflangcompat`, and the platform-independent module namespace is `dev.vaggos.cmflangcompat.text`; no `INTERNET`, `QUERY_ALL_PACKAGES`, Bluetooth, accessibility, root, analytics, ads, account, or network capability.
- Build with installed Android SDK 36 and Build Tools 35.0.0; use Android Studio's bundled JDK 17-compatible runtime for Gradle.
- UI strings exist in English and Greek; app/device locale selects them; Material 3 supports light and dark themes.
- Source notifications are never canceled, dismissed, opened, altered, or replaced. CMF LangCompat notifications are always ignored by the listener.
- Notification and contact features depend on `TextCompatibilityPipeline`, never directly on `GreekTransliterator`; Greek-specific types remain explicitly named and no other language is implemented.
- Notification clone identity is a persisted mapping keyed by complete source package plus notification key and allocated from a collision-checked monotonic integer sequence.
- Greek normalization is scoped to Greek spans only; unrelated text, combining sequences, URLs, punctuation, and emoji are not globally normalized.
- ICU4J Extended Grapheme Cluster boundaries are paired with Unicode-property classification (`Extended_Pictographic`, `Regional_Indicator`, `Emoji_Modifier`, variation selectors, keycap bases/marks); boundaries alone never imply emoji.
- Fresh-install `SAFE_REPLACE` has an empty confirmed-safe allowlist. Unknown emoji are removed; known risky sequences use documented text replacements.
- Whitespace repair changes only horizontal-space artifacts adjacent to removed/replaced emoji and never changes intentional line breaks or unrelated formatting.
- Work test-first: each behavior test must fail for the expected missing behavior before production code is added.
- P0 must pass `test`, `lint`, and `assembleDebug` before any P1 contact code is written.

---

### Task 1: Reproducible two-module Android project

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `gradle/libs.versions.toml`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `gradlew`, `gradlew.bat`
- Create: `text-processing/build.gradle.kts`
- Create: `app/build.gradle.kts`
- Create: `app/proguard-rules.pro`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/res/xml/notification_listener_config.xml`
- Create: `app/src/main/res/drawable/ic_notification.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Create: `app/src/main/res/values/colors.xml`
- Create: `app/src/main/res/values/themes.xml`
- Create: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/values-el/strings.xml`
- Create: `.gitignore`

**Interfaces:**
- Consumes: installed SDK platforms 34–36, Build Tools 35.0.0, Android Studio JBR.
- Produces: Gradle projects `:app` and `:text-processing`; Android namespace/application ID `dev.vaggos.cmflangcompat`; Kotlin/JVM namespace `dev.vaggos.cmflangcompat.text`.

- [ ] **Step 1: Write the structural verification test**

Create a PowerShell-verifiable manifest contract: the manifest declares `POST_NOTIFICATIONS`, `READ_CONTACTS`, `WRITE_CONTACTS`, and a listener service protected by `BIND_NOTIFICATION_LISTENER_SERVICE`; it contains launcher `<queries>` and contains neither `INTERNET` nor `QUERY_ALL_PACKAGES`.

```powershell
$manifest = Get-Content -Raw app/src/main/AndroidManifest.xml
if ($manifest -match 'android.permission.INTERNET|android.permission.QUERY_ALL_PACKAGES') { exit 1 }
if ($manifest -notmatch 'android.permission.BIND_NOTIFICATION_LISTENER_SERVICE') { exit 1 }
```

- [ ] **Step 2: Run the structural check and verify it fails**

Run the script before files exist. Expected: failure because `AndroidManifest.xml` is missing.

- [ ] **Step 3: Create the Gradle scaffold and manifest**

Use a version catalog with AGP compatible with API 36, the matching Gradle wrapper, Kotlin/Compose plugin, Compose BOM, AndroidX Activity/Lifecycle/Navigation, Coroutines, DataStore, Room/KSP, ICU4J, JUnit, Robolectric, and AndroidX test artifacts. Configure Java/Kotlin toolchains to 17. The manifest service is:

```xml
<service
    android:name=".notification.LangCompatNotificationListenerService"
    android:exported="true"
    android:label="@string/notification_listener_label"
    android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE">
    <intent-filter>
        <action android:name="android.service.notification.NotificationListenerService" />
    </intent-filter>
    <meta-data
        android:name="android.service.notification.default_filter_types"
        android:value="alerting|conversations" />
</service>
```

Declare only a launcher-activity query:

```xml
<queries>
    <intent>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent>
</queries>
```

- [ ] **Step 4: Generate/use the wrapper and verify project configuration**

Run: `gradlew.bat projects`

Expected: success listing `:app` and `:text-processing`, with no preview-SDK warning.

- [ ] **Step 5: Re-run the manifest contract**

Expected: success and no prohibited permission match.

- [ ] **Step 6: Commit**

```powershell
git add .gitignore settings.gradle.kts build.gradle.kts gradle.properties gradle app text-processing
git commit -m "build: scaffold CMF LangCompat Android project"
```

### Task 2: Greek transliteration engine

**Files:**
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/GreekTransliterationMode.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/TextProcessor.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/GreekDetector.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/GreekTransliterator.kt`
- Create: `text-processing/src/test/kotlin/dev/vaggos/cmflangcompat/text/GreekTransliteratorTest.kt`

**Interfaces:**
- Consumes: Kotlin/JVM and `java.text.Normalizer` applied only to detected Greek spans.
- Produces: `enum class GreekTransliterationMode { READABLE, LITERAL }`; `fun interface TextProcessor { fun process(input: String): String }`; `class GreekTransliterator(mode: GreekTransliterationMode) : TextProcessor`; `object GreekDetector { fun containsGreek(input: CharSequence): Boolean }`.

- [ ] **Step 1: Write failing detection and required-example tests**

```kotlin
@ParameterizedTest
@CsvSource(
    "Γιώργος,Giorgos", "Καλημέρα,Kalimera", "Θανάσης,Thanasis",
    "Χρήστος,Xristos", "Πού είσαι;,Pou eisai?", "Θα έρθω σε λίγο,Tha ertho se ligo",
    "Αύριο,Avrio", "Ευχαριστώ,Efcharisto", "Μπάμπης,Babis",
    "Ντίνος,Dinos", "Αγγελική,Angeliki", "Ψάχνω,Psachno", "Ξέχασα,Ksechasa"
)
fun readableExamples(input: String, expected: String) {
    assertEquals(expected, GreekTransliterator(READABLE).process(input))
}
```

Add focused tests for uppercase/lowercase, accented uppercase, final sigma, decomposed Greek marks, empty string, mixed Greek/English, URLs, numbers, punctuation, emoji, and a non-Greek combining sequence whose exact UTF-16 content must remain unchanged.

- [ ] **Step 2: Run tests and verify RED**

Run: `gradlew.bat :text-processing:test --tests "*GreekTransliteratorTest"`

Expected: compilation failure because the public interfaces do not exist.

- [ ] **Step 3: Implement detector and transliterator**

Scan code points to find Greek base characters and attach only their immediately following combining marks to a Greek span. Normalize that span to NFD for accent removal, apply longest-match readable digraph rules before single-letter mappings, preserve word/case context, then append untouched non-Greek substrings directly from the source.

```kotlin
fun interface TextProcessor { fun process(input: String): String }

class GreekTransliterator(
    private val mode: GreekTransliterationMode = GreekTransliterationMode.READABLE,
) : TextProcessor {
    override fun process(input: String): String = transformGreekSpans(input)
}
```

- [ ] **Step 4: Run focused and module tests**

Run: `gradlew.bat :text-processing:test`

Expected: all transliteration tests pass with no warnings or accidental modifications to non-Greek substrings.

- [ ] **Step 5: Commit**

```powershell
git add text-processing/src
git commit -m "feat: add deterministic Greek transliteration"
```

### Task 3: Grapheme-aware emoji classification and sanitization

**Files:**
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/GraphemeSegmenter.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/IcuGraphemeSegmenter.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/EmojiClassifier.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/EmojiMode.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/EmojiSupport.kt`
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/EmojiSanitizer.kt`
- Create: `text-processing/src/test/kotlin/dev/vaggos/cmflangcompat/text/GraphemeSegmenterTest.kt`
- Create: `text-processing/src/test/kotlin/dev/vaggos/cmflangcompat/text/EmojiClassifierTest.kt`
- Create: `text-processing/src/test/kotlin/dev/vaggos/cmflangcompat/text/EmojiSanitizerTest.kt`

**Interfaces:**
- Consumes: ICU4J `BreakIterator`, `UnicodeSet`, and binary Unicode properties.
- Produces: `fun interface GraphemeSegmenter { fun segments(input: String): List<String> }`; `class EmojiClassifier { fun isEmojiSequence(grapheme: String): Boolean }`; `enum class EmojiMode { SAFE_REPLACE, STRIP_UNSUPPORTED, PASS_THROUGH }`; `data class EmojiSupport(val supported: Set<String> = emptySet(), val unsupported: Set<String> = emptySet())`; `class EmojiSanitizer(private val mode: EmojiMode, private val support: EmojiSupport, private val segmenter: GraphemeSegmenter = IcuGraphemeSegmenter(), private val classifier: EmojiClassifier = EmojiClassifier()) { fun sanitize(input: String): String }`.

- [ ] **Step 1: Write failing Extended Grapheme Cluster tests**

```kotlin
@ParameterizedTest
@ValueSource(strings = ["👨‍👩‍👧‍👦", "🇬🇷", "1️⃣", "👍🏽", "❤️", "e\u0301"])
fun returnsOneExtendedGrapheme(input: String) {
    assertEquals(listOf(input), IcuGraphemeSegmenter().segments(input))
}
```

Add sequences adjacent to ASCII, multiple regional indicators, ZWJ professions, text-style heart, malformed high/low surrogates, and combining Greek/Latin sequences.

- [ ] **Step 2: Verify segmentation tests fail**

Run: `gradlew.bat :text-processing:test --tests "*GraphemeSegmenterTest"`

Expected: compilation failure because `IcuGraphemeSegmenter` is absent.

- [ ] **Step 3: Implement ICU segmentation and verify GREEN**

Clone a root-locale ICU character iterator per call, iterate boundaries, and return exact source substrings. Never repair or normalize source code units.

- [ ] **Step 4: Write failing Unicode-property classification tests**

```kotlin
assertTrue(classifier.isEmojiSequence("👨‍👩‍👧‍👦"))
assertTrue(classifier.isEmojiSequence("🇬🇷"))
assertTrue(classifier.isEmojiSequence("1️⃣"))
assertFalse(classifier.isEmojiSequence("e\u0301"))
assertFalse(classifier.isEmojiSequence("#"))
```

Tests require valid flag pairs, keycap base + optional VS16 + U+20E3, Extended Pictographic bases with optional selectors/modifiers/ZWJ continuations, and reject arbitrary combining clusters.

- [ ] **Step 5: Implement property-based classifier and verify GREEN**

Build frozen ICU sets for `[:Extended_Pictographic:]`, `[:Regional_Indicator:]`, `[:Emoji_Modifier:]`, `[:Variation_Selector:]`, and explicit keycap bases/mark. Classification must validate sequence shape; the presence of a variation selector or combining mark alone is insufficient.

- [ ] **Step 6: Write failing sanitizer-policy and whitespace tests**

```kotlin
assertEquals("Giorgos :D", sanitizer(SAFE_REPLACE).sanitize("Giorgos 😂"))
assertEquals("A B", sanitizer(STRIP_UNSUPPORTED).sanitize("A 👨‍👩‍👧‍👦 B"))
assertEquals("A\n  B", sanitizer(STRIP_UNSUPPORTED).sanitize("A\n🔥  B"))
assertEquals("https://x.test/a  b", sanitizer(STRIP_UNSUPPORTED).sanitize("https://x.test/a  b"))
assertEquals("👍🏽", sanitizer(SAFE_REPLACE, supported = setOf("👍🏽")).sanitize("👍🏽"))
```

Cover all required replacements, skin-tone families, flags, families, hearts with/without VS16, keycaps, supported/unsupported precedence, pass-through exactness, emoji beside punctuation, empty input, and malformed Unicode.

- [ ] **Step 7: Implement sanitizer with edit-local whitespace repair**

Process segmented graphemes in order. For confirmed supported sequences append unchanged; for known mappings append replacement; for unknown emoji append nothing; for non-emoji append exact input. When removal makes two horizontal whitespace runs meet on the same line, remove only the single run contributed adjacent to that deletion and retain the other run unchanged. Never trim lines or run a global whitespace regex.

- [ ] **Step 8: Run the module suite and commit**

Run: `gradlew.bat :text-processing:test`

Expected: all grapheme, classification, sanitization, and transliteration tests pass.

```powershell
git add text-processing
git commit -m "feat: add grapheme-aware emoji sanitization"
```

### Task 4: Text pipeline and persisted settings

**Files:**
- Create: `text-processing/src/main/kotlin/dev/vaggos/cmflangcompat/text/TextCompatibilityPipeline.kt`
- Create: `text-processing/src/test/kotlin/dev/vaggos/cmflangcompat/text/TextCompatibilityPipelineTest.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/settings/CompatibilitySettings.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/settings/SettingsRepository.kt`
- Create: `app/src/test/java/dev/vaggos/cmflangcompat/settings/SettingsRepositoryTest.kt`

**Interfaces:**
- Consumes: ordered `TextProcessor` stages (`GreekTransliterator`, then `EmojiSanitizer`) and DataStore Preferences.
- Produces: `class TextCompatibilityPipeline(private val processors: List<TextProcessor>) : TextProcessor { override fun process(input: String): String }`; immutable `CompatibilitySettings`; `SettingsRepository.settings: Flow<CompatibilitySettings>`; `suspend fun setFixerEnabled(Boolean)`, `setGreekTransliterationMode(GreekTransliterationMode)`, `setEmojiMode(EmojiMode)`, `setSelectedPackages(Set<String>)`, `setAdvancedCategories(Boolean)`, `setCloneVisibility(CloneVisibility)`, `markEmojiSupported(String)`, `markEmojiUnsupported(String)`, and `clearEmojiSupport()`.

- [ ] **Step 1: Write failing pipeline-order tests**

```kotlin
assertEquals(
    "Giorgos: Tha ertho se ligo :D",
    processor.process("Γιώργος: Θα έρθω σε λίγο 😅"),
)
```

Also prove English-only text remains exact, Greek-scoped normalization does not change adjacent Latin combining text, and learned-supported emoji pass through only after transliteration.

- [ ] **Step 2: Verify RED, implement `TextCompatibilityPipeline`, verify GREEN**

Run: `gradlew.bat :text-processing:test --tests "*TextCompatibilityPipelineTest"`

Expected before/after: missing-class failure, then pass.

- [ ] **Step 3: Write failing DataStore repository tests**

Use a temporary Preferences DataStore and assert defaults: fixer disabled, `READABLE`, `SAFE_REPLACE`, empty selected packages, empty supported/unsupported emoji, advanced categories disabled, silent clones.

- [ ] **Step 4: Implement settings and verify persistence**

Encode emoji graphemes and package names as string sets without normalization. Mutual-exclusion updates remove a marked sequence from the opposite emoji set in one `edit` transaction.

Run: `gradlew.bat :app:testDebugUnitTest --tests "*SettingsRepositoryTest"`

- [ ] **Step 5: Commit**

```powershell
git add text-processing app/src/main/java/dev/vaggos/cmflangcompat/settings app/src/test/java/dev/vaggos/cmflangcompat/settings
git commit -m "feat: persist text processing preferences"
```

### Task 5: Defensive notification parser and filter

**Files:**
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/NotificationModels.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/NotificationParser.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/NotificationFilter.kt`
- Create: `app/src/test/java/dev/vaggos/cmflangcompat/notification/NotificationParserTest.kt`
- Create: `app/src/test/java/dev/vaggos/cmflangcompat/notification/NotificationFilterTest.kt`

**Interfaces:**
- Consumes: Android `StatusBarNotification`, `Notification`, `Bundle`, current `CompatibilitySettings`, Greek detector and emoji classifier.
- Produces: `ParsedNotification(sourcePackage: String, sourceKey: String, sourceId: Int, sourceTag: String?, postedAt: Long, category: String?, flags: Int, appLabel: String, title: String?, body: String?, subText: String?, summary: String?, conversationTitle: String?, messages: List<ParsedMessage>)`; `ParsedMessage(text: String, sender: String?, timestamp: Long)`; `sealed interface NotificationDecision { data object Process; data class Skip(val reason: SkipReason) }`; `NotificationParser.parse(sbn: StatusBarNotification): ParsedNotification`; `NotificationFilter.evaluate(parsed: ParsedNotification, settings: CompatibilitySettings, ownPackage: String): NotificationDecision`.

- [ ] **Step 1: Write failing parser tests**

Construct Robolectric notifications for plain, BigTextStyle, MessagingStyle, group conversation, absent extras, malformed message arrays, sender/person names, summary/subtext/info, and timestamp/source identifiers.

```kotlin
val parsed = parser.parse(statusBarNotification(bigText = "Μεγάλο μήνυμα"))
assertEquals("Μεγάλο μήνυμα", parsed.body)
```

- [ ] **Step 2: Verify parser RED, implement defensively, verify GREEN**

Run: `gradlew.bat :app:testDebugUnitTest --tests "*NotificationParserTest"`

Use typed accessors by API level where required, catch only provider/parcel parsing failures at individual-field boundaries, and never log extracted content.

- [ ] **Step 3: Write failing filter tests**

Cover own package, disabled package, master disabled, ongoing/media/navigation/progress/call/alarm defaults, advanced override, English-only/no-emoji skip, Greek process, and unsupported emoji process.

- [ ] **Step 4: Implement filter and verify GREEN**

Run: `gradlew.bat :app:testDebugUnitTest --tests "*NotificationFilterTest"`

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/dev/vaggos/cmflangcompat/notification app/src/test/java/dev/vaggos/cmflangcompat/notification
git commit -m "feat: parse and filter source notifications"
```

### Task 6: Collision-safe persistent clone mapping

**Files:**
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/data/AppDatabase.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/data/NotificationCloneMapping.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/data/NotificationCloneDao.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/CloneIdentityRepository.kt`
- Create: `app/src/test/java/dev/vaggos/cmflangcompat/notification/CloneIdentityRepositoryTest.kt`

**Interfaces:**
- Consumes: Room database transaction support and full `sourcePackage` + `sourceKey`.
- Produces: `NotificationCloneMapping(sourcePackage: String, sourceKey: String, cloneId: Int, cloneTag: String, updatedAt: Long)`; `CloneIdentity(id: Int, tag: String)`; `suspend fun getOrAllocate(sourcePackage: String, sourceKey: String): CloneIdentity`; `suspend fun find(sourcePackage: String, sourceKey: String): CloneIdentity?`; `suspend fun remove(sourcePackage: String, sourceKey: String): CloneIdentity?`.

- [ ] **Step 1: Write failing allocator tests**

Tests prove repeated lookup returns the same ID, different keys that share a Java hash receive different IDs, repository recreation preserves IDs, concurrent allocation produces one mapping, integer rollover skips reserved/used IDs, and removal deletes only the requested source mapping.

```kotlin
assertNotEquals(
    repository.getOrAllocate("pkg", "Aa").id,
    repository.getOrAllocate("pkg", "BB").id,
)
```

- [ ] **Step 2: Verify RED, implement Room transaction, verify GREEN**

Allocate positive IDs from a single-row persisted sequence inside the same Room transaction as mapping insertion. Check the unique clone ID index before insert and retry on conflict. Use a stable app-owned tag such as `cmf-clone` plus the database ID; do not derive identity solely from a hash.

Run: `gradlew.bat :app:testDebugUnitTest --tests "*CloneIdentityRepositoryTest"`

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/dev/vaggos/cmflangcompat/data app/src/main/java/dev/vaggos/cmflangcompat/notification/CloneIdentityRepository.kt app/src/test/java/dev/vaggos/cmflangcompat/notification/CloneIdentityRepositoryTest.kt
git commit -m "feat: persist collision-safe clone identities"
```

### Task 7: Notification clone manager and listener lifecycle

**Files:**
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/NotificationCloneManager.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/LangCompatNotificationListenerService.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/NotificationChannels.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/diagnostics/DiagnosticsRepository.kt`
- Create: `app/src/test/java/dev/vaggos/cmflangcompat/notification/NotificationCloneManagerTest.kt`
- Create: `app/src/test/java/dev/vaggos/cmflangcompat/notification/LangCompatNotificationListenerServiceTest.kt`

**Interfaces:**
- Consumes: parser, filter, text processor factory from current settings, clone identities, `NotificationManagerCompat`/platform manager.
- Produces: `suspend fun clone(parsed: ParsedNotification): CloneIdentity`; `suspend fun remove(sourcePackage, sourceKey)`; listener callbacks that delegate without altering source notifications; aggregate-only diagnostic counters.

- [ ] **Step 1: Write failing clone presentation tests**

Assert low-importance silent channel behavior, fixed icon, source-app label compensation, translated title/body/messages, timestamp preservation, visible debug channel selection, and no copied content/action/reply `PendingIntent` in P0.

- [ ] **Step 2: Verify RED, implement channels/manager, verify GREEN**

Run: `gradlew.bat :app:testDebugUnitTest --tests "*NotificationCloneManagerTest"`

- [ ] **Step 3: Write failing listener lifecycle tests**

Cover source post creates clone, source update reuses clone ID, source removal cancels mapped clone, own-package is ignored before parsing, disabled source is ignored, missing posting permission increments skip count, and callbacks never call `cancelNotification` on the listener/source.

- [ ] **Step 4: Implement service with structured background work**

Use a `SupervisorJob` service scope, snapshot settings for each callback, and cancel only app-owned clones through `NotificationManager.cancel(tag, id)`. On listener connection, reconcile mappings against active source keys without persisting message contents.

- [ ] **Step 5: Run notification tests and commit**

Run: `gradlew.bat :app:testDebugUnitTest --tests "*Notification*" --tests "*LangCompatNotificationListenerServiceTest"`

```powershell
git add app/src/main/java/dev/vaggos/cmflangcompat/notification app/src/main/java/dev/vaggos/cmflangcompat/diagnostics app/src/test/java/dev/vaggos/cmflangcompat/notification
git commit -m "feat: clone notification text without source interference"
```

### Task 8: Bilingual P0 Compose UI and scoped package picker

**Files:**
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/CmfLangCompatApplication.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/MainActivity.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/CmfLangCompatApp.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/AppViewModel.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/HomeScreen.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/NotificationsScreen.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/SettingsScreen.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/EmojiTestScreen.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/AboutScreen.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/ui/theme/Theme.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/packages/AppPickerRepository.kt`
- Create: `app/src/main/java/dev/vaggos/cmflangcompat/notification/TestNotificationSender.kt`
- Create: `app/src/test/java/dev/vaggos/cmflangcompat/packages/AppPickerRepositoryTest.kt`
- Create: `app/src/androidTest/java/dev/vaggos/cmflangcompat/ui/P0NavigationTest.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values-el/strings.xml`

**Interfaces:**
- Consumes: settings flows, listener status, launcher queries, packages observed by the listener, test notification sender.
- Produces: Home/Notifications/Settings/About navigation; permission actions; searchable package toggles; Greek preview; three emoji modes; numbered emoji test batches and persisted exact support decisions.

- [ ] **Step 1: Write failing package visibility tests**

Use a fake package source to prove the picker merges launcher-visible and observed packages, de-duplicates by package name, excludes own package, sorts by label, filters search, and toggles all only over eligible results.

- [ ] **Step 2: Implement package repository and verify tests**

Query `ACTION_MAIN` + `CATEGORY_LAUNCHER`; merge package names recorded without content by listener callbacks. Do not call APIs requiring `QUERY_ALL_PACKAGES`.

- [ ] **Step 3: Write failing UI navigation/status tests**

```kotlin
composeRule.onNodeWithText("Notification Access").assertExists()
composeRule.onNodeWithText("Notifications").performClick()
composeRule.onNodeWithText("Send Greek Test Notification").assertExists()
```

Add semantics-tag assertions for status/missing buttons, fixer toggle, package search, transliteration preview, emoji mode, numbered emoji list, supported/unsupported toggles, privacy copy, and About non-affiliation copy.

- [ ] **Step 4: Implement the Compose UI and permission intents**

Open `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`; request `POST_NOTIFICATIONS` only from notification enable/test actions on API 33+; leave contacts permission actions visible but inactive until P1. Create channels before posting the Greek and emoji test notifications.

- [ ] **Step 5: Verify English/Greek resource parity**

Extract all `<string name>` keys from both files, sort, and assert the sets are identical. Keep emoji samples in data, not translatable resources.

- [ ] **Step 6: Run UI/unit tests and commit**

Run: `gradlew.bat :app:testDebugUnitTest`

```powershell
git add app/src
git commit -m "feat: add bilingual P0 user experience"
```

### Task 9: P0 documentation, build gate, and emulator smoke test

**Files:**
- Create: `README.md`
- Create: `docs/testing/physical-watch-checklist.md`
- Modify: any P0 file implicated by verification failure, with a reproducing test first.

**Interfaces:**
- Consumes: completed P0 application and `Medium_Phone_API_35` AVD.
- Produces: passing tests/lint/build, installed launchable debug app when emulator access is available, documented APK and physical-watch limitations.

- [ ] **Step 1: Write README and physical-test procedure**

Document purpose, architecture, permissions, local-only privacy model, build commands, APK path, Nothing X setup, notification test, numbered emoji calibration, known action/reply limitation, unofficial/non-affiliation status, and explicit unverified physical-watch items.

- [ ] **Step 2: Run the P0 JVM/unit test gate**

Run: `gradlew.bat test`

Expected: all `:text-processing` and `:app` unit tests pass.

- [ ] **Step 3: Run lint and fix each project-caused issue test-first where behavioral**

Run: `gradlew.bat lint`

Expected: success with no fatal errors; inspect `app/build/reports/lint-results-debug.html`.

- [ ] **Step 4: Assemble and inspect the manifest/APK**

Run: `gradlew.bat assembleDebug`

Expected APK: `app/build/outputs/apk/debug/app-debug.apk`.

Use `apkanalyzer manifest permissions app/build/outputs/apk/debug/app-debug.apk` and assert `INTERNET`, `QUERY_ALL_PACKAGES`, Bluetooth, and accessibility permissions are absent.

- [ ] **Step 5: Run connected tests and smoke the emulator when available**

Start `Medium_Phone_API_35`, wait for boot, run `gradlew.bat connectedDebugAndroidTest`, install the APK, launch `dev.vaggos.cmflangcompat/.MainActivity`, and capture evidence that Home, Notifications, Settings, Emoji Test, and About open without crashes. Notification-listener grant and watch forwarding still require user/physical-device interaction and must be reported as such.

- [ ] **Step 6: Commit the verified P0 milestone**

```powershell
git add README.md docs app text-processing
git commit -m "docs: verify CMF LangCompat P0"
```

- [ ] **Step 7: Stop at the P0 gate and create the P1 plan**

Record exact `test`, `lint`, `assembleDebug`, connected-test, emulator, and APK results. Only after the first three commands pass, write `docs/superpowers/plans/2026-08-20-cmf-lang-compat-p1.md` covering contacts lookup-key reconciliation through `TextCompatibilityPipeline`, API 30+ official local-account values, API 26–29 null-account fallback, mirror CRUD, `KEEP_SEPARATE`, selection UI, and provider/instrumentation verification.
