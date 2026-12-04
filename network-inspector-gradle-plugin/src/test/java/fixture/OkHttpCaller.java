package fixture;

import java.util.concurrent.Callable;
import okhttp3.OkHttpClient;

/** Builds clients through the three public paths and returns the interceptor count of each one. */
public class OkHttpCaller implements Callable<int[]> {
    @Override
    public int[] call() {
        OkHttpClient direct = new OkHttpClient();
        OkHttpClient built = new OkHttpClient.Builder().build();
        OkHttpClient derived = built.newBuilder().build();
        return new int[] {direct.interceptors().size(), built.interceptors().size(), derived.interceptors().size()};
    }
}
