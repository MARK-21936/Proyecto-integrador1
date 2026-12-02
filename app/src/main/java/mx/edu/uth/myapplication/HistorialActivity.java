package mx.edu.uth.myapplication;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Polyline;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;

public class HistorialActivity extends AppCompatActivity {

    private ListView lvTrayectos;
    private MapView mapHistorial;
    private TextView tvDetallesTrayecto;
    private String usuarioLogueado = "invitado";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(getApplicationContext(), getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_historial);

        if (getIntent().hasExtra("USUARIO")) {
            usuarioLogueado = getIntent().getStringExtra("USUARIO");
        }

        lvTrayectos = findViewById(R.id.lvTrayectos);
        mapHistorial = findViewById(R.id.mapHistorial);
        tvDetallesTrayecto = findViewById(R.id.tvDetallesTrayecto);

        mapHistorial.setTileSource(TileSourceFactory.MAPNIK);
        mapHistorial.setMultiTouchControls(true);
        mapHistorial.getController().setZoom(17.0);

        cargarListaTrayectos();

        lvTrayectos.setOnItemClickListener((parent, view, position, id) -> {
            String trayectoSeleccionado = (String) parent.getItemAtPosition(position);
            consultarYMostrarTrayecto(trayectoSeleccionado);
        });
    }

    private void cargarListaTrayectos() {
        new Thread(() -> {
            try {
                String urlString = "https://mark.proyectoequipo04.com/gps/ws/obtener_lista_trayectos.php?usuario=" + URLEncoder.encode(usuarioLogueado, "UTF-8");
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                if (jsonResponse.getBoolean("exito")) {
                    JSONArray jsonArray = jsonResponse.getJSONArray("trayectos");
                    String[] nombresTrayectos = new String[jsonArray.length()];
                    for (int i = 0; i < jsonArray.length(); i++) {
                        nombresTrayectos[i] = jsonArray.getString(i);
                    }

                    runOnUiThread(() -> {
                        if (nombresTrayectos.length == 0) {
                            Toast.makeText(this, "No hay trayectos registrados", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.activity_item_trayecto, nombresTrayectos);
                        lvTrayectos.setAdapter(adapter);
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void consultarYMostrarTrayecto(String nombreTrayecto) {
        new Thread(() -> {
            try {
                String urlString = "https://mark.proyectoequipo04.com/gps/ws/obtener_coordenadas.php?usuario=" +
                        URLEncoder.encode(usuarioLogueado, "UTF-8") + "&trayecto=" + URLEncoder.encode(nombreTrayecto, "UTF-8");
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                // Leer de manera segura incluso si hay códigos de error
                InputStream inputStream = (conn.getResponseCode() >= 400) ? conn.getErrorStream() : conn.getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject jsonResponse = new JSONObject(response.toString());

                if (jsonResponse.optBoolean("encontrado", false)) {
                    JSONArray coords = jsonResponse.getJSONArray("coordenadas");
                    ArrayList<GeoPoint> geoPoints = new ArrayList<>();

                    StringBuilder infoDetalle = new StringBuilder("📌 Trayecto: " + nombreTrayecto + "\n");

                    for (int i = 0; i < coords.length(); i++) {
                        JSONObject c = coords.getJSONObject(i);
                        double lat = c.getDouble("latitud");
                        double lon = c.getDouble("longitud");
                        String fechaHora = c.optString("registrado_en", "Sin fecha");

                        geoPoints.add(new GeoPoint(lat, lon));

                        if (i == 0) {
                            infoDetalle.append("🕒 Fecha: ").append(fechaHora).append("\n");
                            infoDetalle.append("📍 Lat/Lon: ").append(lat).append(", ").append(lon);
                        }
                    }

                    runOnUiThread(() -> {
                        mapHistorial.getOverlays().removeIf(overlay -> overlay instanceof Polyline);

                        Polyline lineOverlay = new Polyline();
                        lineOverlay.setPoints(geoPoints);
                        lineOverlay.setColor(Color.parseColor("#2979FF"));
                        lineOverlay.setWidth(12f);

                        mapHistorial.getOverlays().add(lineOverlay);
                        mapHistorial.invalidate();

                        if (!geoPoints.isEmpty()) {
                            mapHistorial.getController().setCenter(geoPoints.get(0));
                            mapHistorial.getController().setZoom(17.0);
                        }

                        tvDetallesTrayecto.setText(infoDetalle.toString());
                        Toast.makeText(this, "¡Trayecto cargado con éxito!", Toast.LENGTH_SHORT).show();
                    });
                } else {
                    String mensajeServidor = jsonResponse.optString("mensaje", "Sin coordenadas");
                    runOnUiThread(() -> Toast.makeText(this, mensajeServidor, Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                e.printStackTrace();
                String errorMsg = e.getMessage();
                runOnUiThread(() -> Toast.makeText(this, "Error: " + errorMsg, Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapHistorial.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapHistorial.onPause();
    }
}