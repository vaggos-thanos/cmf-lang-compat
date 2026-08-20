# CMF LangCompat Design

## Purpose and boundaries

CMF LangCompat is an unofficial, local-only Android compatibility layer that improves unsupported language characters and emoji when using CMF watches with Nothing X. Initial support targets Greek text and CMF Watch 3 Pro.

CMF LangCompat is not affiliated with Nothing or CMF. All processing happens locally, the app has no network access, and Nothing X remains the sole watch-management application. CMF LangCompat does not connect directly to the watch. The initial tested target is CMF Watch 3 Pro, and the initial supported language compatibility feature is Greek; no other device or language support is claimed until tested.

The app does not connect to Bluetooth, modify or automate Nothing X, replace source notifications, alter original contacts, use root, access the network, collect analytics, or persist private notification/contact content. It must not declare `INTERNET`.

The interface is localized in English and Greek and follows the current app/device locale. Light and dark Material 3 themes are supported.

## Delivery sequence

Implementation is intentionally staged without expanding the architecture:

1. **P0:** buildable project, text-processing module, notification listener and parser, filtering, stable clone lifecycle, emoji testing/allowlist, permissions/onboarding, and test notification. P0 is built and tested before P1 starts.
2. **P1:** contact reading and selection, mirror creation/update/deletion, identifier mapping, and aggregation separation. P1 is built and tested before P2 starts.
3. **P2:** safe contact auto-sync, improved notification style preservation, privacy-safe diagnostics, and UI polish. Notification action/reply forwarding is included only if official Android behavior and tests show it is reliable; otherwise the limitation is documented.

## Project structure

The Gradle Kotlin DSL project has two modules:

- `:text-processing`: Kotlin/JVM library containing Greek detection/transliteration, Unicode extended-grapheme segmentation, emoji classification/sanitization, replacement mappings, and whitespace edit handling. It has no Android dependency.
- `:app`: Android application containing Compose UI, services, repositories, Room and DataStore persistence, ContactsContract integration, permissions, diagnostics, and Android-specific tests.

Within `:app`, code is organized by focused features (`notification`, `contacts`, `settings`, `permissions`, `diagnostics`, and `ui`) rather than additional Gradle modules. Domain models and interfaces remain small enough to test independently.

The repository/project name is `cmf-lang-compat`. The application ID is `dev.vaggos.cmflangcompat`, the Android root namespace is `dev.vaggos.cmflangcompat`, the platform-independent module namespace is `dev.vaggos.cmflangcompat.text`, and `minSdk` is 26. Compile/target SDK use the latest stable installed platform that the Android Gradle Plugin supports. The inspected environment contains platforms 34, 35, and 36 and build tools 34.0.0 and 35.0.0; exact selected versions are locked during project setup and documented in the README.

## Text compatibility pipeline

`TextProcessor` is the language-neutral processing-stage interface. `TextCompatibilityPipeline` composes ordered `TextProcessor` stages. Notification and contact compatibility depend only on this generic pipeline contract; neither subsystem depends directly on `GreekTransliterator`. Greek transliteration is the first language-specific stage and `EmojiSanitizer` is language-independent. This boundary permits future tested language processors without restructuring the Android features, but no other language is implemented now.

Every notification field follows one deterministic pipeline:

```text
source text
  -> transliterate Greek spans
  -> segment extended grapheme clusters
  -> sanitize emoji according to policy
  -> apply only whitespace edits caused by emoji removal/replacement
  -> clone-safe text
```

Contact names use Greek transliteration but do not need emoji sanitization unless a name actually contains an emoji sequence; in that case the same configured sanitizer policy applies.

### Greek transliteration

`GreekTransliterator` implements `TextProcessor` and supports `GreekTransliterationMode.READABLE` (default) and `GreekTransliterationMode.LITERAL` modes.

Greek detection recognizes modern characters in Greek and Coptic and Greek Extended blocks, including tonos, dialytika, combined marks, and final sigma. Unicode normalization is applied only to Greek spans being transliterated. Non-Greek spans—including URLs, numbers, Latin text, punctuation, combining sequences, and emoji—remain byte-for-byte equivalent unless a later emoji policy changes an emoji sequence.

Readable mode is deterministic and applies normalized accents, case-aware character mappings, and ordered digraph/context rules for `ου`, `αι`, `ει`, `οι`, `μπ`, `ντ`, `γκ`, `γγ`, `τσ`, and `τζ`. It produces the required examples such as `Γιώργος -> Giorgos`, `Θανάσης -> Thanasis`, and `Ξέχασα -> Ksechasa`. Literal mode uses a documented near-character mapping without phonetic context rules.

### Extended grapheme segmentation

Emoji processing operates on Unicode Extended Grapheme Clusters, never individual UTF-16 code units. The implementation uses ICU4J character-boundary segmentation unless a smaller Unicode implementation demonstrably passes the complete conformance-focused test matrix. Java `BreakIterator` is not accepted merely by assumption. Segmentation alone does not classify emoji: classification uses ICU Unicode properties/sets including `Extended_Pictographic`, `Regional_Indicator`, `Emoji_Modifier`, variation selectors, keycap bases and enclosing keycap marks. Arbitrary non-emoji grapheme clusters are preserved.

Tests must prove atomic handling of:

- ZWJ families and profession sequences;
- paired regional-indicator flags;
- keycaps;
- Fitzpatrick skin-tone modifiers;
- emoji/text variation selectors;
- combining-mark sequences;
- malformed or unpaired UTF-16 input without crashing.

### Emoji sanitizer

`EmojiSanitizer` is independent from Greek transliteration and accepts a mode plus a supported-sequence allowlist:

- `SAFE_REPLACE` (default): preserve an exact grapheme only when it is locally confirmed or present in an explicitly documented built-in watch-tested allowlist. Otherwise replace known sequences with readable ASCII/text and remove unknown emoji cleanly.
- `STRIP_UNSUPPORTED`: preserve confirmed graphemes and remove unsupported emoji as complete clusters.
- `PASS_THROUGH`: preserve all input exactly for physical testing.

The fresh-install built-in tested allowlist is empty. No Android-renderable emoji is assumed to work on the watch. Locally learned decisions are exact Unicode grapheme strings stored in DataStore as supported/unsupported sets.

Initial replacement families include:

| Sequence | Replacement |
|---|---|
| `😂`, `🤣`, `😅` | `:D` |
| `🙂`, `😊` | `:)` |
| `😢`, `😭` | `:(` |
| `😉` | `;)` |
| `❤`, `❤️` | `<3` |
| `👍` plus skin tones | `[OK]` |
| `👎` plus skin tones | `[NO]` |
| `✅` | `[OK]` |
| `❌` | `[X]` |
| `⚠`, `⚠️` | `[!]` |
| `🔥` | `[fire]` |
| `🎉` | `[party]` |

Whitespace cleanup is edit-local: it records the range changed by each removed/replaced emoji and may remove one adjacent redundant horizontal space created by that edit. It never globally trims or collapses input, never changes newlines, and never rewrites URLs, punctuation, indentation, or unrelated repeated spaces. Tests cover emoji between words, beside punctuation, at line boundaries, and inside mixed Greek/Latin formatted messages.

## Notification processing

`LangCompatNotificationListenerService` receives posted and removed notifications but never cancels, modifies, replaces, opens, or otherwise interferes with a source notification. It immediately ignores the app's own package to prevent recursion.

### Parsing and filtering

`NotificationParser` defensively extracts textual values from title, big title, text, big text, subtext, info, summary, conversation title, messaging person, message bundles, sender/person names, and MessagingStyle history. Malformed/vendor extras are treated as absent. Parsed content is represented by a platform-neutral model for unit tests.

`NotificationFilter` requires the master switch and a selected source package. By default it skips own-package, ongoing foreground service, media, navigation, progress, call, and alarm categories. An advanced setting permits otherwise skipped categories. English-only notifications with no sanitizable emoji are skipped; Greek or policy-relevant emoji content is processed.

The app-selection screen enumerates launcher-visible packages plus packages observed by the notification listener, supports search, enable/disable all, and per-app toggles, and permanently excludes CMF LangCompat itself. The manifest uses scoped package-visibility `<queries>` for launcher activities and never requests `QUERY_ALL_PACKAGES`.

### Stable clone identity and lifecycle

Clone identity is collision-safe and stable across process restarts. Room stores a `NotificationCloneMapping` keyed by the complete source notification key plus source package, with the assigned clone notification integer ID and optional clone tag. IDs come from a persisted monotonic allocator with collision checks; they are not naive hash codes. Updates reuse the mapping and update the existing clone. Removal looks up and cancels only the mapped clone and then deletes the mapping. Stale mappings are reconciled when the listener reconnects by comparing current active source notifications where Android exposes them.

The app creates low-importance silent channels with sound, vibration, badges, and intrusive presentation disabled where platform controls allow. A visible compatibility/debug channel can be selected explicitly. Clones use the app icon and clearly include the source app label; they never claim the source package identity. Timestamps, sender/conversation names, title, body, and safe style structure are recreated where available.

Source `PendingIntent`, action, and `RemoteInput` forwarding is omitted initially because it crosses app identity/security and vendor behaviors. It is added only after official API review plus instrumentation proves safe operation; omission cannot block P0/P1.

### Emoji test notification

The Emoji Test section posts numbered batches of common emoji small enough to remain readable and traceable on the physical watch. Each sequence has supported/unsupported controls. Decisions persist locally and update the sanitizer allowlist immediately. The screen warns that the phone preview does not prove CMF Watch glyph support and provides a reset-to-unconfirmed action.

## Contact mirrors

Contacts functionality is disabled until the user explicitly enables it and grants `READ_CONTACTS` and `WRITE_CONTACTS`. The app lists aggregate contacts whose display names contain Greek, with original name, transliterated preview, phone numbers, search, individual/default selection, select all, and deselect all. It performs no writes until the user presses Create/Update Mirrors.

`ContactMirrorManager` creates a separate local raw contact containing only structured/transliterated name data, all relevant phone numbers, and practical phone labels. It never writes to or deletes an original contact and never copies notes, addresses, birthdays, photos, or unrelated metadata.

Room stores identifier-only `ContactMirrorMapping` rows keyed durably by original `Contacts.LOOKUP_KEY`, with last-resolved aggregate contact ID, mirror raw-contact ID/contact ID, and sync metadata but no names or phone numbers. Reconciliation resolves the current aggregate ID from the lookup key because numeric IDs can change after aggregation or synchronization. A visible `CMF LangCompat` contacts group is created only where a writable compatible account/group arrangement supports it cleanly; mapping correctness never depends on the group or a visible name prefix.

Mirror raw-contact creation accommodates API-level local-account differences without an `AccountAuthenticator`. On API 30+ it uses the official `RawContacts.getLocalAccountName(context)` and `getLocalAccountType(context)` values where available. On API 26–29 it inserts a compatible null-account local raw contact and verifies provider acceptance/result identity.

After mirror insertion and on each update, the manager queries every raw-contact ID belonging to the original aggregate and writes `ContactsContract.AggregationExceptions.TYPE_KEEP_SEPARATE` between each original raw contact and the mirror raw contact. Provider operations are batched where atomicity is useful. Provider results are verified by re-querying the mirror and its aggregate identity.

Updates modify the existing mapped mirror rather than creating duplicates. Deleting generated contacts deletes only verified mapped mirror raw contacts. Missing mirrors are recreated only by an explicit sync or by enabled auto-sync. With auto-sync enabled, a debounced `ContentObserver` schedules safe reconciliation: renamed/renumbered originals update mirrors, deleted originals delete their mirrors, and manually deleted mirrors are marked missing until synchronization recreates them. This behavior is explained in the UI.

## Persistence and privacy

DataStore holds feature switches, selected packages, transliteration/emoji modes, advanced filter choices, auto-sync setting, notification visibility mode, and emoji support decisions. Room holds only notification identity mappings, contact identifier mappings, counters, and timestamps required for lifecycle behavior.

Actual notification text, contact names, and phone numbers are never persisted by the app and never logged in release builds. Diagnostics store aggregate counters only: listener state, notifications seen/cloned/skipped, Greek contacts found, mirrors active, and last sync time. Reset App Data clears settings/mappings/counters after safely offering to delete generated mirrors first. Delete All Generated Contacts is independently available.

## UI and onboarding

A single Compose activity uses bottom navigation for Home, Notifications, Contacts, Settings, and About, with Diagnostics and Emoji Test reached from relevant screens.

- **Home:** progressive status cards for notification access, post-notification permission, read/write contacts permission, notification fixer state, active mirror count, privacy statement, and Nothing X setup steps.
- **Notifications:** master switch, searchable package filter, category options, clone visibility, Greek test notification, and Emoji Test entry.
- **Contacts:** permissions rationale, Greek contact selection, mirror preview/sync, auto-sync, and delete controls.
- **Settings:** readable/literal transliteration, live input preview, emoji mode, learned allowlist summary/reset, and advanced settings.
- **About:** local-only architecture, non-affiliation statement, limitations, build version, and explicit statement that Nothing X remains responsible for the watch.

Permission prompts are initiated only from feature-specific user actions. Notification listener access opens the official system listener settings. `POST_NOTIFICATIONS` is requested only when cloning/test notifications are enabled on Android 13+. Contact permissions are requested only when contacts are enabled.

## Error handling and resilience

Provider and notification inputs are treated as untrusted. Null/malformed extras, deleted packages, revoked permissions, provider failures, process death, and partial contact batches produce privacy-safe UI status/errors and do not crash the service. Coroutine work uses structured application/service scopes and dispatchers appropriate to provider/database I/O. Repeated listener callbacks and sync requests are idempotent through persisted identity mappings and transactions.

If notification posting permission is missing, the service records a skipped counter and exposes remediation instead of touching the source. If contacts permission is revoked, observation/sync stops without modifying existing mirrors. Destructive mirror deletion requires confirmation and operates only on mapped IDs revalidated as app-created records.

## Testing and verification

Development follows test-first cycles. `:text-processing` JVM tests cover all required Greek examples, case/accent/final-sigma behavior, mixed content, URLs, emoji, punctuation, empty input, grapheme atomicity, sanitizer modes/mappings/allowlists, malformed Unicode, and conservative whitespace edits.

Android unit/Robolectric tests cover parser fields/styles/malformed extras, filters, own-package recursion prevention, clone mapping allocation/update/removal/restart behavior, settings, and presentation models. Contact repository/manager tests cover multiple numbers/raw contacts, mapping persistence, idempotent create/update/delete, original deletion, missing mirror, and generated aggregation-exception operations. Instrumentation tests validate notification posting/lifecycle and ContactsProvider behavior where supported by the emulator.

Verification gates are run after P0 and again after P1/P2:

```text
gradlew.bat test
gradlew.bat lint
gradlew.bat assembleDebug
gradlew.bat connectedDebugAndroidTest   # when an emulator/device is available
```

The inspected environment includes the `Medium_Phone_API_35` AVD but no currently connected device. The app is launched on that emulator for smoke tests if it can start. The README documents reproducible builds, permissions, privacy, Nothing X notification/contact configuration, APK path, test procedure, and known limitations.

Physical CMF Watch 3 Pro validation remains explicitly separate: confirm Nothing X forwards clones, record supported emoji using numbered tests, select mirror contacts, and verify display/update behavior. No watch or Nothing X result is claimed without a connected physical device.

## Acceptance criteria

- A clean checkout builds and produces a debug APK without `INTERNET` permission.
- The transliterator and sanitizer pass the full JVM suite, including extended grapheme clusters and exact mixed Greek/emoji pipeline output.
- Original notifications and contacts remain untouched; own notifications can never recurse.
- Clone update/removal identity survives process restart without hash-only collisions.
- Fresh-install `SAFE_REPLACE` trusts no emoji and never silently passes an unknown emoji.
- Selected contact mirrors are idempotent, identifier-mapped, and kept separate from every raw contact in the original aggregate.
- English and Greek UI resources cover all user-facing strings.
- Tests, lint, debug assembly, emulator smoke-test results, APK location, and remaining physical-watch checks are reported accurately.
