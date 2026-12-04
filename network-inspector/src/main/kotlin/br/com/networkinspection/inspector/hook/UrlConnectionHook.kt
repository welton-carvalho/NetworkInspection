package br.com.networkinspection.inspector.hook

import br.com.networkinspection.inspector.InternalNetworkInspectorApi
import br.com.networkinspection.inspector.internal.urlconnection.inspect
import java.io.InputStream
import java.net.Proxy
import java.net.URL
import java.net.URLConnection

/** Replaces instrumented `java.net.URL` calls. Part of the bytecode contract with the Gradle plugin. */
@InternalNetworkInspectorApi
public object UrlConnectionHook {

    @JvmStatic
    public fun openConnection(url: URL): URLConnection = inspect(url.openConnection())

    @JvmStatic
    public fun openConnection(url: URL, proxy: Proxy): URLConnection = inspect(url.openConnection(proxy))

    @JvmStatic
    public fun openStream(url: URL): InputStream = openConnection(url).getInputStream()
}
