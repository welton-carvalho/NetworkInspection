# Network Inspector

**English** | [Português](README.pt-BR.md)

In-app network traffic inspector for **Android apps built with Jetpack Compose**. A Gradle plugin instruments
the bytecode (ASM) and captures **OkHttp** and **HttpURLConnection** traffic without changes to your network code.

A single flag, `networkInspector.enabled`, decides whether anything is captured. It applies to **every build
type**. Read [Things to watch out for](#things-to-watch-out-for) before turning it on in a release build.

- Request list and details (headers, bodies, status, duration) in a bottom sheet, with search by URL, method and status
- Copy URL, headers, body and cURL command
- Sensitive headers and fields are masked before being stored
- Draggable floating button with configurable size and icon
- Its own theme, replaceable by the app
- Data is kept in memory only

> **Version 0.1.0 is not on Maven Central yet.** Until it is released, use it from your local Maven
> repository: see [Trying it before the release](#trying-it-before-the-release).

## Requirements

| Item | Version |
|---|---|
| UI | Jetpack Compose (apps without Compose are not supported) |
| `minSdk` | 24 |
| `compileSdk` | 37.1 or newer |
| Android Gradle Plugin | 9.5.3 (older versions are untested) |
| OkHttp (optional) | 5.x; 4.12 is API compatible but has not been tested at runtime |

## Installation

**1. Repositories**

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

**2. Plugin**

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("io.github.welton-carvalho.networkinspection") version "0.1.0"
}
```

The plugin adds the library to the app (do not declare the dependency yourself), and the library initializes itself.

**3. Turn the flag on** when you want to capture. Without it, everything is off.

```properties
# gradle.properties
networkInspector.enabled=true
```

```bash
./gradlew assembleDebug -PnetworkInspector.enabled=true     # or for a single build
```

| | `true` | `false` or absent |
|---|---|---|
| App and dependency classes | instrumented | untouched |
| Capture, floating button, `launch()`, shortcut | active | off |
| Library code in the APK | present | present, inactive |

The plugin writes the value to the `bool/netinspect_enabled` resource, which the library reads at startup.
`configure { enabled = false }` can turn an enabled build off, but nothing turns a disabled build on.

### Trying it before the release

Publish to your local Maven repository:

```bash
git clone https://github.com/welton-carvalho/NetworkInspection.git
cd NetworkInspection
./gradlew publishAllToMavenLocal
```

Then add `mavenLocal()` as the first repository of both blocks in your app:

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        mavenLocal()
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        google()
        mavenCentral()
    }
}
```

Remove `mavenLocal()` once you move to the released version.

### Plugin options

```kotlin
networkInspector {
    enabled.set(false)
    instrumentOkHttp.set(true)
    instrumentUrlConnection.set(true)
    excludePackages.set(emptySet())
    addRuntimeDependency.set(true)
}
```

| Option | Default | Effect |
|---|---|---|
| `enabled` | `false` | The flag. The `networkInspector.enabled` property takes precedence |
| `instrumentOkHttp` | `true` | Adds the inspector to every `OkHttpClient` |
| `instrumentUrlConnection` | `true` | Redirects `URL.openConnection()` and `openStream()` |
| `excludePackages` | empty | Packages that are not instrumented. Excluding `okhttp3` turns OkHttp capture off |
| `addRuntimeDependency` | `true` | With `false`, declare the dependency yourself |

These packages are never instrumented for `HttpURLConnection`: `kotlin`, `kotlinx`, `androidx`, `android`,
`okio`, `com.google.android.gms` and `com.google.firebase`.

### Without the plugin

Only the OkHttp clients you change are captured; `HttpURLConnection` is not.

```kotlin
// app/build.gradle.kts
dependencies {
    implementation("io.github.welton-carvalho:network-inspector:0.1.0")
}
```

```kotlin
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector

val client = OkHttpClient.Builder()
    .addInterceptor(NetworkInspector.interceptor())
    .build()
```

```xml
<!-- app/src/debug/res/values/netinspect.xml: only in the builds that should capture -->
<resources>
    <bool name="netinspect_enabled">true</bool>
</resources>
```

## Opening the inspector

All of these open the same bottom sheet:

- the `NetworkInspectorOverlay()` floating button
- `NetworkInspector.launch(context)`
- the app icon shortcut (long press)

## Floating button

Place the composable above your app content. With the flag off it draws nothing. The default initial position is
`Alignment.CenterStart`.

```kotlin
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorFabSize
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorOverlay

Box(Modifier.fillMaxSize()) {
    AppContent()
    NetworkInspectorOverlay(
        alignment = Alignment.BottomEnd,           // initial position; the user can drag it
        fabSize = NetworkInspectorFabSize.Small,
        fabIcon = { Icon(painterResource(R.drawable.my_icon), contentDescription = null) },
    )
}
```

| `fabSize` | Button | Icon |
|---|---|---|
| `ExtraSmall` | 32dp | 18dp |
| `Small` (default) | 40dp | 24dp |
| `Medium` | 56dp | 24dp |
| `Large` | 80dp | 32dp |

Any size works: `NetworkInspectorFabSize(container = 28.dp, icon = 16.dp)`. The touch target is never smaller than 48dp.

### Changing the icon

- **Button only:** use `fabIcon`. The content takes `fabSize.icon` and inherits the `onPrimary` color.
- **Without code:** create `res/drawable/ic_inspect.xml` in your app. It replaces the library one.

> `ic_inspect` lacks the `netinspect_` prefix of the other resources. An app drawable with that name, even if
> meant for something else, replaces the inspector icon.

## Configuration

Optional, usually in `Application.onCreate`:

```kotlin
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector

NetworkInspector.configure {
    maxEntries = 100
    redactHeaders = redactHeaders + "X-Api-Key"
    redactFields = redactFields + "cpf"
}
```

| Property | Default |
|---|---|
| `enabled` | `true` |
| `maxEntries` | 200 |
| `maxBodyBytes` | 512 KB per body |
| `maxTotalBodyBytes` | 16 MB |
| `redactHeaders` | `Authorization`, `Proxy-Authorization`, `Cookie`, `Set-Cookie` |
| `redactFields` | `password`, `passwd`, `pwd`, `senha`, `pin`, `cvv`, `card_number`, `secret`, `client_secret`, `token`, `access_token`, `refresh_token`, `id_token`, `auth`, `api_key`, `signature`, `sig` (case, `_` and `-` are ignored) |
| `redactionMask` | `██` |
| `captureUrlConnection` | `true` |
| `secureScreen` | `true` (blocks screenshots and screen recording of the inspector) |
| `theme` | `NetworkInspectorThemeConfig()` |

There are also `NetworkInspector.isEnabled` and `NetworkInspector.clear()`.

## Theme

The inspector does not depend on any design system. There are three levels of customization.

**1. Tokens:** start from `light()` / `dark()` and override with `copy()`.

```kotlin
import io.github.welton_carvalho.networkinspection.inspector.*

NetworkInspector.configure {
    theme = NetworkInspectorThemeConfig(
        lightColors = NetworkInspectorColors.light().copy(primary = Color(0xFF00696D)),
        darkColors = NetworkInspectorColors.dark().copy(primary = Color(0xFF4CDADF)),
        typography = NetworkInspectorTypography.default(),
        shapes = NetworkInspectorShapes.default(),
        spacing = NetworkInspectorSpacing.default(),
        darkMode = NetworkInspectorDarkMode.System,   // or Light / Dark
        useDynamicColor = false,                      // Material You, Android 12+
    )
}
```

**2. Per screen:** `NetworkInspectorOverlay(theme = myTheme)` applies to that overlay only.

**3. Your design system:** `wrapper` wraps the inspector UI. Its components read the inspector tokens, so call
`NetworkInspectorTheme` inside it with tokens derived from your theme:

```kotlin
theme = NetworkInspectorThemeConfig(
    wrapper = { content ->
        MyDesignSystemTheme {
            val colors = NetworkInspectorColors.light().copy(primary = MyTheme.colors.primary)
            NetworkInspectorTheme(NetworkInspectorThemeConfig(lightColors = colors), content)
        }
    },
)
```

## Things to watch out for

> **The flag also applies to release builds.** This is allowed (for an internal QA build, for example), but the
> build neither warns nor stops you.

- **Never ship to end users with the flag on.** Anyone holding the device can see and copy URLs, headers and bodies.
- **Do not leave `networkInspector.enabled=true`** in a committed `gradle.properties`, in
  `~/.gradle/gradle.properties` or in the CI environment that builds releases. Prefer `-P` on the build that needs it.
- In production CI, pass `-PnetworkInspector.enabled=false` explicitly.
- **Masking is by name.** It covers the `redactHeaders` headers and, for the `redactFields` names, URL parameters
  and JSON, form and multipart fields. Secrets in the URL path, in XML, free text, binary content or under other
  names, as well as personal data, **show up unmasked**.
- Assigning `redactHeaders` or `redactFields` **replaces** the default list. Use `redactFields + "cpf"`.
- Copied content is flagged as sensitive, which hides the preview on Android 13+, but it stays in the clipboard.
- Bodies are copied as they are sent and read; the inspector never reads them on its own. A request body shows up
  when the response arrives or the call fails. A text response without `Content-Length` shows up only after the
  app reads it.
- OkHttp network interceptors receive the request body wrapped by the inspector: checks such as
  `body is FormBody` fail there while the flag is on.
- Instrumentation also reaches the traffic of third party SDKs.
- Traffic sent before `androidx.startup` runs is not captured. If your app removes that initializer, the
  inspector stays off.
- With the flag off nothing is captured, but the library code stays in the APK.

## Known limitations

- Kotlin's `URL.readText()` / `readBytes()` and `url::openStream` references are not captured.
- Cronet, raw sockets, WebSocket frames and WebView are not captured.
- `dynamic-feature` modules are untested.
- R8 has only been tested with AGP 9.5.3.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[Apache License 2.0](LICENSE)
