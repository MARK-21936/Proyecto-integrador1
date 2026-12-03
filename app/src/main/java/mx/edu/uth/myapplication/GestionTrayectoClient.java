package mx.edu.uth.myapplication;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GestionTrayectoClient {

    public interface ResultadoCallback {
        void onOk(String mensaje);
        void onError(String detalle);
    }

    private static final String BASE_WS = "https://mark.proyectoequipo04.com/gps/ws/";
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public void renombrarTrayecto(String usuario, String nombreActual, String nuevoNombre,
                                  ResultadoCallback cb) {
        pool.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(BASE_WS + "renombrar_trayecto.php");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);

                JSONObject payload = new JSONObject();
                payload.put("usuario", usuario);
                payload.put("trayecto_actual", nombreActual);
                payload.put("nuevo_nombre", nuevoNombre);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }

                String respuesta = leerRespuesta(conn);
                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    main.post(() -> cb.onOk("Trayecto renombrado: " + respuesta));
                } else {
                    main.post(() -> cb.onError("HTTP " + code + ": " + respuesta));
                }
            } catch (Exception e) {
                main.post(() -> cb.onError("Error: " + e.getMessage()));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public void eliminarTrayecto(String usuario, String nombreTrayecto, ResultadoCallback cb) {
        pool.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String query = "?usuario=" + URLEncoder.encode(usuario, "UTF-8")
                        + "&trayecto=" + URLEncoder.encode(nombreTrayecto, "UTF-8");
                URL url = new URL(BASE_WS + "eliminar_trayecto.php" + query);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                String respuesta = leerRespuesta(conn);
                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    main.post(() -> cb.onOk("Trayecto eliminado: " + respuesta));
                } else {
                    main.post(() -> cb.onError("HTTP " + code + ": " + respuesta));
                }
            } catch (Exception e) {
                main.post(() -> cb.onError("Error: " + e.getMessage()));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private String leerRespuesta(HttpURLConnection conn) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                conn.getResponseCode() >= 400 ? conn.getErrorStream() : conn.getInputStream(),
                StandardCharsets.UTF_8
        ));
        StringBuilder sb = new StringBuilder();
        String linea;
        while ((linea = reader.readLine()) != null) {
            sb.append(linea);
        }
        reader.close();
        return sb.toString();
    }
}