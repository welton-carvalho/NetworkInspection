package io.github.welton_carvalho.networkinspection.r8smoke;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

/** Uses HttpURLConnection and the inspector UI, so both stay reachable for R8. */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        new Thread(() -> {
            try {
                URL url = new URL("https://geocoding-api.open-meteo.com/v1/search?name=Recife&count=1");
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                Log.i("R8Smoke", "status " + connection.getResponseCode());
                connection.getInputStream().close();
                runOnUiThread(() -> NetworkInspector.INSTANCE.launch(this));
            } catch (IOException error) {
                Log.e("R8Smoke", "request failed", error);
            }
        }).start();
    }
}
