# Network Inspector

Inspetor de tráfego de rede dentro do app, para **apps Android em Jetpack Compose**. Um plugin Gradle
instrumenta o bytecode (ASM) e captura **OkHttp** e **HttpURLConnection** sem alterar o código de rede do app.

Uma única flag, `networkInspector.enabled`, decide se há captura. Ela vale para **qualquer build type**.
Leia os [pontos de atenção](#pontos-de-atenção) antes de ligá-la em release.

- Lista, busca e detalhe das requisições (headers, bodies, status, duração) em um bottom sheet
- Cópia de URL, headers, body e comando cURL
- Headers e campos sensíveis mascarados antes de serem guardados
- Botão flutuante arrastável, com tamanho e ícone configuráveis
- Tema próprio, substituível pelo app
- Dados somente em memória

## Requisitos

| Item | Versão |
|---|---|
| UI | Jetpack Compose (apps sem Compose não são suportados) |
| `minSdk` | 24 |
| `compileSdk` | 37 |
| Android Gradle Plugin | 9.5.3 (versões anteriores não testadas) |
| OkHttp (opcional) | 5.x; 4.12 é compatível na API, mas não foi testado em execução |

## Instalação

**1. Repositórios** (`settings.gradle.kts`):

```kotlin
pluginManagement {
    repositories {
        maven("https://SEU_NEXUS/repository/maven-public/")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        maven("https://SEU_NEXUS/repository/maven-public/")
        google()
        mavenCentral()
    }
}
```

**2. Plugin** (`app/build.gradle.kts`):

```kotlin
plugins {
    id("com.android.application")
    id("io.github.welton-carvalho.networkinspection") version "0.1.0-SNAPSHOT"
}
```

O plugin adiciona a lib ao app (não declare a dependência manualmente) e ela se inicializa sozinha.

**3. Ligue a flag** quando quiser capturar. Sem ela, tudo fica desligado.

```properties
# gradle.properties
networkInspector.enabled=true
```

```bash
./gradlew assembleDebug -PnetworkInspector.enabled=true     # ou só para um build
```

| | `true` | `false` ou ausente |
|---|---|---|
| Classes do app e dependências | instrumentadas | intocadas |
| Captura, botão flutuante, `launch()`, atalho | ativos | desligados |
| Código da lib no APK | presente | presente, inativo |

O plugin grava o valor no recurso `bool/netinspect_enabled`, que o runtime lê na inicialização.
`configure { enabled = false }` pode desligar um build ligado, mas nada liga um build desligado.

### Opções do plugin

```kotlin
networkInspector {
    enabled.set(false)
    instrumentOkHttp.set(true)
    instrumentUrlConnection.set(true)
    excludePackages.set(emptySet())
    addRuntimeDependency.set(true)
}
```

| Opção | Padrão | Efeito |
|---|---|---|
| `enabled` | `false` | A flag. A propriedade `networkInspector.enabled` tem prioridade |
| `instrumentOkHttp` | `true` | Injeta o inspector em todo `OkHttpClient` |
| `instrumentUrlConnection` | `true` | Redireciona `URL.openConnection()` e `openStream()` |
| `excludePackages` | vazio | Pacotes que não são instrumentados. Excluir `okhttp3` desliga a captura do OkHttp |
| `addRuntimeDependency` | `true` | Com `false`, declare a dependência manualmente |

### Sem o plugin

Declare a dependência, ligue o recurso e adicione o interceptor nos clientes que quiser capturar:

```kotlin
implementation("io.github.welton-carvalho:network-inspector:0.1.0-SNAPSHOT")

val client = OkHttpClient.Builder()
    .addInterceptor(NetworkInspector.interceptor())
    .build()
```

```xml
<!-- res/values/netinspect.xml, apenas nos builds que devem capturar (ex.: src/debug) -->
<bool name="netinspect_enabled">true</bool>
```

## Pontos de atenção

> **A flag ligada vale também para release.** É permitido (por exemplo, para uma build interna de
> homologação), mas o build não avisa nem impede.

- **Nunca publique para usuários finais com a flag ligada.** Qualquer pessoa com o aparelho verá URLs,
  headers e bodies, e poderá copiá-los.
- **Não deixe `networkInspector.enabled=true` fixo** no `gradle.properties` versionado, no
  `~/.gradle/gradle.properties` ou no ambiente do CI que gera o release. Prefira `-P` no build que precisa.
- No CI de produção, passe `-PnetworkInspector.enabled=false` explicitamente.
- **O mascaramento é por nome.** Cobre os headers de `redactHeaders` e, para os nomes de `redactFields`,
  parâmetros de URL e campos JSON, form e multipart. Segredos no caminho da URL, em XML, texto livre, conteúdo
  binário ou sob outros nomes, assim como dados pessoais, **aparecem sem máscara**.
- Atribuir `redactHeaders` ou `redactFields` **substitui** a lista padrão. Use `redactFields + "cpf"`.
- A tela do inspector bloqueia captura e gravação (`secureScreen`). O que é copiado é marcado como sensível,
  o que esconde a prévia no Android 13+, mas o conteúdo continua na área de transferência.
- O inspector copia os bodies enquanto são enviados e lidos, sem ler por conta própria. Em resposta de texto
  sem `Content-Length`, o body só aparece depois que o app o lê.
- Network interceptors do OkHttp recebem o body do request envolvido pelo inspector: testes como
  `body is FormBody` falham neles com a flag ligada.
- A instrumentação alcança também o tráfego de SDKs de terceiros.
- Com a flag desligada nada é capturado, mas o código da lib continua no APK. Quem adicionar
  `NetworkInspector.interceptor()` à mão não captura nada, pois o runtime está desligado.

## Abrindo o inspector

Todas as formas abrem o mesmo bottom sheet:

- botão flutuante `NetworkInspectorOverlay()`
- `NetworkInspector.launch(context)`
- atalho no ícone do app (toque longo)

## Botão flutuante

Coloque o composable acima do conteúdo do app. Com a flag desligada ele não desenha nada.

```kotlin
Box(Modifier.fillMaxSize()) {
    AppContent()
    NetworkInspectorOverlay(
        alignment = Alignment.BottomEnd,           // posição inicial; o usuário pode arrastar
        fabSize = NetworkInspectorFabSize.Small,
        fabIcon = { Icon(painterResource(R.drawable.meu_icone), contentDescription = null) },
    )
}
```

| `fabSize` | Botão | Ícone |
|---|---|---|
| `ExtraSmall` | 32dp | 18dp |
| `Small` (padrão) | 40dp | 24dp |
| `Medium` | 56dp | 24dp |
| `Large` | 80dp | 32dp |

Tamanho livre: `NetworkInspectorFabSize(container = 28.dp, icon = 16.dp)`. A área de toque nunca é menor que 48dp.

### Trocando o ícone

- **Só no botão:** use `fabIcon`. O conteúdo ocupa `fabSize.icon` e herda a cor `onPrimary`.
- **Sem código:** crie `res/drawable/ic_inspect.xml` no app. Ele substitui o da lib.

> `ic_inspect` não tem o prefixo `netinspect_` dos demais recursos. Um drawable do app com esse nome,
> mesmo que criado para outro fim, substitui o ícone do inspector.

## Configuração

Opcional, normalmente no `Application.onCreate`:

```kotlin
NetworkInspector.configure {
    maxEntries = 100
    redactHeaders = redactHeaders + "X-Api-Key"
    redactFields = redactFields + "cpf"
}
```

| Propriedade | Padrão |
|---|---|
| `enabled` | `true` |
| `maxEntries` | 200 |
| `maxBodyBytes` | 512 KB por body |
| `maxTotalBodyBytes` | 16 MB |
| `redactHeaders` | `Authorization`, `Proxy-Authorization`, `Cookie`, `Set-Cookie` |
| `redactFields` | `password`, `passwd`, `pwd`, `senha`, `pin`, `cvv`, `card_number`, `secret`, `client_secret`, `token`, `access_token`, `refresh_token`, `id_token`, `auth`, `api_key`, `signature`, `sig` (ignora maiúsculas, `_` e `-`) |
| `redactionMask` | `██` |
| `captureUrlConnection` | `true` |
| `secureScreen` | `true` (bloqueia captura e gravação de tela do inspector) |
| `theme` | `NetworkInspectorThemeConfig()` |

Também há `NetworkInspector.isEnabled` e `NetworkInspector.clear()`.

## Tema

O inspector não depende de nenhum design system. Há três níveis de customização:

**1. Tokens:** parta de `light()` / `dark()` e sobrescreva com `copy()`.

```kotlin
NetworkInspector.configure {
    theme = NetworkInspectorThemeConfig(
        lightColors = NetworkInspectorColors.light().copy(primary = Color(0xFF00696D)),
        darkColors = NetworkInspectorColors.dark().copy(primary = Color(0xFF4CDADF)),
        typography = NetworkInspectorTypography.default(),
        shapes = NetworkInspectorShapes.default(),
        spacing = NetworkInspectorSpacing.default(),
        darkMode = NetworkInspectorDarkMode.System,   // ou Light / Dark
        useDynamicColor = false,                      // Material You, Android 12+
    )
}
```

**2. Por tela:** `NetworkInspectorOverlay(theme = meuTema)` vale só para o overlay.

**3. Design system do app:** `wrapper` envolve a UI do inspector. Os componentes leem os tokens do
inspector, então chame `NetworkInspectorTheme` dentro dele com tokens derivados do seu tema:

```kotlin
theme = NetworkInspectorThemeConfig(
    wrapper = { content ->
        MeuDesignSystemTheme {
            val colors = NetworkInspectorColors.light().copy(primary = MeuTema.colors.primary)
            NetworkInspectorTheme(NetworkInspectorThemeConfig(lightColors = colors), content)
        }
    },
)
```

## Publicação no Nexus

Configure em `~/.gradle/gradle.properties` (nunca no repositório):

```properties
nexus.releasesUrl=https://SEU_NEXUS/repository/maven-releases/
nexus.snapshotsUrl=https://SEU_NEXUS/repository/maven-snapshots/
nexusUsername=...
nexusPassword=...
```

No CI, as credenciais podem vir de `ORG_GRADLE_PROJECT_nexusUsername` e `ORG_GRADLE_PROJECT_nexusPassword`,
e as URLs de `-Pnexus.releasesUrl=...` / `-Pnexus.snapshotsUrl=...`.

Antes da primeira publicação, revise no `gradle.properties` da raiz:

- `GROUP` e `VERSION_NAME` (versões `-SNAPSHOT` vão para o repositório de snapshots)
- campos `POM_*`, que hoje têm valores de exemplo, incluindo a licença

```bash
./gradlew publishAllToMavenLocal   # teste local em ~/.m2
./gradlew publishAllToNexus        # runtime e plugin
```

A assinatura dos artefatos só é feita se `signingInMemoryKey` estiver definida.

## Publicação no Maven Central

Exige um namespace verificado no [Central Portal](https://central.sonatype.com) e uma chave GPG.
Em `~/.gradle/gradle.properties` (nunca no repositório):

```properties
mavenCentralUsername=USUARIO_DO_TOKEN
mavenCentralPassword=SENHA_DO_TOKEN
signingInMemoryKeyPassword=SENHA_DA_CHAVE
```

```bash
export ORG_GRADLE_PROJECT_signingInMemoryKey="$(gpg --export-secret-keys --armor SEU_KEY_ID)"
./gradlew publishAllToMavenCentral
```

O envio não é liberado sozinho: confira e publique em
[Deployments](https://central.sonatype.com/publishing/deployments).

## Desenvolvimento

| Módulo | Conteúdo |
|---|---|
| `network-inspector` | runtime e UI em Compose |
| `network-inspector-gradle-plugin` | plugin `io.github.welton-carvalho.networkinspection` (build incluído) |
| `build-logic` | convention plugins |
| `r8-smoke` | app sem OkHttp compilado com R8, para validar o build do consumidor |
| `sample` | app de clima com a API gratuita [Open-Meteo](https://open-meteo.com) |

```bash
./gradlew :sample:installDebug
./gradlew testDebugUnitTest :network-inspector-gradle-plugin:test apiCheck
./gradlew :r8-smoke:check      # R8 em um app sem OkHttp
```

Ao mudar a API pública, rode `./gradlew apiDump`. O sample liga a flag no `gradle.properties` da raiz.

## Limitações conhecidas

- `URL.readText()` / `readBytes()` do Kotlin e referências `url::openStream` não são capturadas.
- Cronet, sockets, WebSocket frames e WebView não são capturados.
- Módulos `dynamic-feature` não foram testados.
- R8 só foi testado com o AGP 9.5.3.

## Licença

[Apache License 2.0](LICENSE)
