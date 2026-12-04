# Contributing

## Project layout

| Module | Content |
|---|---|
| `network-inspector` | runtime and Compose UI |
| `network-inspector-gradle-plugin` | plugin `io.github.welton-carvalho.networkinspection` (included build) |
| `build-logic` | convention plugins |
| `r8-smoke` | app without OkHttp built with R8, to validate the consumer build |
| `sample` | weather app using the free [Open-Meteo](https://open-meteo.com) API |

## Commit e-mail

Commits are public. To keep your address private, use your GitHub `noreply` address (GitHub > Settings > Emails):

```bash
git config user.email "ID+username@users.noreply.github.com"
```

## Development

```bash
./gradlew :sample:installDebug
./gradlew testDebugUnitTest :network-inspector-gradle-plugin:test apiCheck
./gradlew :r8-smoke:check      # R8 on an app without OkHttp
```

- After changing the public API, run `./gradlew apiDump`.
- The sample turns the flag on in the root `gradle.properties`. Do not copy that into a real app.
- Keep `README.md` and `README.pt-BR.md` in sync.

## Publishing

`GROUP`, `VERSION_NAME` and the `POM_*` fields are in the root `gradle.properties`.
Credentials and keys go in `~/.gradle/gradle.properties` or in environment variables, **never in the repository**.

```bash
./gradlew publishAllToMavenLocal   # local test in ~/.m2
```

### Maven Central

Requires the `io.github.welton-carvalho` namespace verified on the
[Central Portal](https://central.sonatype.com), a user token and a GPG key published to a keyserver.

```properties
mavenCentralUsername=TOKEN_USERNAME
mavenCentralPassword=TOKEN_PASSWORD
signingInMemoryKeyPassword=KEY_PASSPHRASE
```

```bash
export ORG_GRADLE_PROJECT_signingInMemoryKey="$(gpg --export-secret-keys --armor KEY_ID)"
./gradlew publishAllToMavenCentral
```

The upload is not released automatically: check it and publish it in
[Deployments](https://central.sonatype.com/publishing/deployments). Make sure both the library and the plugin are
there. **A released version cannot be changed or removed.**

After the release, remove the "not on Maven Central yet" notice from both READMEs.
