package mx.edu.uth.myapplication;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvEstado, tvUltimaCoordenada;
    private Button btnCaptura, btnIrHistorial;
    private MapView map;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long segundos = 0;
    private boolean pausado = true;
    private double distanciaMetros = 0.0;
    private final List<Location> puntos = new ArrayList<>();

    private final Runnable runnableCronometro = new Runnable() {
        @Override
        public void run() {
            if (!pausado) {
                segundos++;
                actualizarEstado();
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(
                getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext())
        );
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_main);

        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);
        btnCaptura = findViewById(R.id.btnCaptura);
        btnIrHistorial = findViewById(R.id.btnIrHistorial);
        map = findViewById(R.id.map);

        configurarMapa();

        btnCaptura.setOnClickListener(v -> {
            pausado = !pausado;
            btnCaptura.setText(pausado ? "Iniciar captura" : "Pausar captura");
            actualizarEstado();
        });

        btnIrHistorial.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistorialActivity.class);
            startActivity(intent);
        });

        actualizarEstado();
        actualizarCoordenada(null);
        mostrarTrayectoDesdeHistorial();
        handler.postDelayed(runnableCronometro, 1000);
    }

    private void configurarMapa() {
        if (map == null) return;
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);

        IMapController mapController = map.getController();
        mapController.setZoom(15.0);
        mapController.setCenter(new GeoPoint(19.0950, -98.4600));
    }

    private void mostrarTrayectoDesdeHistorial() {
        Intent intent = getIntent();
        if (intent == null || !intent.hasExtra("nombre_trayecto") || map == null) {
            return;
        }

        String nombreTrayecto = intent.getStringExtra("nombre_trayecto");
        if (nombreTrayecto != null && !nombreTrayecto.isEmpty()) {
            tvEstado.setText("Trayecto: " + nombreTrayecto);
        }

        List<GeoPoint> ruta = new ArrayList<>();
        ruta.add(new GeoPoint(19.0950, -98.4600));
        ruta.add(new GeoPoint(19.0985, -98.4520));
        ruta.add(new GeoPoint(19.1030, -98.4425));

        map.getOverlays().clear();

        Polyline linea = new Polyline();
        linea.setPoints(ruta);
        map.getOverlays().add(linea);

        Marker inicio = new Marker(map);
        inicio.setPosition(ruta.get(0));
        inicio.setTitle(nombreTrayecto != null ? nombreTrayecto : "Inicio");
        map.getOverlays().add(inicio);

        actualizarCoordenadaDeGeoPoint(ruta.get(ruta.size() - 1));
        map.getController().setZoom(15.0);
        map.getController().setCenter(ruta.get(0));
        map.invalidate();
    }

    // Llama este método cada vez que llegue una nueva coordenada Location
    public void agregarPunto(Location nuevaUbicacion) {
        if (pausado || nuevaUbicacion == null) return;
        if (!puntos.isEmpty()) {
            Location anterior = puntos.get(puntos.size() - 1);
            distanciaMetros += anterior.distanceTo(nuevaUbicacion);
        }
        puntos.add(nuevaUbicacion);
        actualizarCoordenada(nuevaUbicacion);
        actualizarEstado();

        if (map != null) {
            GeoPoint gp = new GeoPoint(nuevaUbicacion.getLatitude(), nuevaUbicacion.getLongitude());
            map.getController().animateTo(gp);
            map.invalidate();
        }
    }

    private void actualizarEstado() {
        long h = segundos / 3600;
        long m = (segundos % 3600) / 60;
        long s = segundos % 60;
        String tiempo = String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s);

        String distanciaTexto = distanciaMetros >= 1000
                ? String.format(Locale.getDefault(), "%.2f km", distanciaMetros / 1000.0)
                : String.format(Locale.getDefault(), "%.0f m", distanciaMetros);

        String estado = pausado ? "Captura pausada" : "Capturando";
        tvEstado.setText(String.format(Locale.getDefault(),
                "Estado: %s | %s | %s | Puntos: %d",
                estado, tiempo, distanciaTexto, puntos.size()));
    }

    private void actualizarCoordenada(Location ubicacion) {
        if (ubicacion == null) {
            tvUltimaCoordenada.setText("Lat: 0.0, Lon: 0.0");
            return;
        }
        tvUltimaCoordenada.setText(String.format(Locale.getDefault(),
                "Lat: %.6f, Lon: %.6f",
                ubicacion.getLatitude(), ubicacion.getLongitude()));
    }

    private void actualizarCoordenadaDeGeoPoint(GeoPoint punto) {
        if (punto == null) return;
        tvUltimaCoordenada.setText(String.format(Locale.getDefault(),
                "Lat: %.6f, Lon: %.6f",
                punto.getLatitude(), punto.getLongitude()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (map != null) {
            map.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (map != null) {
            map.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(runnableCronometro);
    }
}