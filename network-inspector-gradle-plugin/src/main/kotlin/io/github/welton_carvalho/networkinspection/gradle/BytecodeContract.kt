package io.github.welton_carvalho.networkinspection.gradle

/** Mirror of the "bytecode contract" shared with the runtime and no-op artifacts (PLAN.md §3). */
internal object BytecodeContract {
    const val OKHTTP_HOOK = "io/github/welton_carvalho/networkinspection/inspector/hook/OkHttpHook"
    const val OKHTTP_HOOK_METHOD = "onClientBuilding"

    /** Descriptor of both `OkHttpClient.<init>` and `OkHttpHook.onClientBuilding`. */
    const val OKHTTP_BUILDER_ARG_DESC = "(Lokhttp3/OkHttpClient\$Builder;)V"

    const val URL_HOOK = "io/github/welton_carvalho/networkinspection/inspector/hook/UrlConnectionHook"
    const val URL = "java/net/URL"
}
