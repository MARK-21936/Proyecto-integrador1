package mx.edu.uth.myapplication;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GestionTrayectoClient {

    public interface ResultadoCallback {
        void onok(String mensaje);
        void onError(String detalle);
    }

    private static final String BASE_WS = "https://mark.proyectoequipo04.com/gps/ws/";
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
}