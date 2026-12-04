package fixture;

import java.io.IOException;
import java.io.InputStream;
import java.net.Proxy;
import java.net.URL;
import java.util.concurrent.Callable;

/** Compiled by javac, then transformed and executed by the tests. */
public class UrlCaller implements Callable<Integer> {
    @Override
    public Integer call() throws IOException {
        URL url = new URL("http://example.invalid/path");
        url.openConnection();
        url.openConnection(Proxy.NO_PROXY);
        int result = 0;
        // Branches, a loop and try/finally: stack map frames must survive the rewrite.
        for (int i = 0; i < 2; i++) {
            try (InputStream stream = url.openStream()) {
                result += stream.read();
            }
        }
        return result;
    }
}
