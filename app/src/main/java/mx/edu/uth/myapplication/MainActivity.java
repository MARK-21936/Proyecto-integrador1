package mx.edu.uth.myapplication;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class MainActivity extends AppCompatActivity implements LocationListener {

    private MapView map;
    private MyLocationNewOverlay mLocationOverlay;
    private LocationManager locationManager;

    private EditText etTrayecto;
    private TextView tvEstado, tvUltimaCoordenada;
    private Button btnCaptura, btnIrHistorial;

    private boolean isCapturing = false;
    private String usuarioLogueado = "invitado";
    private boolean mapaCentradoPorPrimeraVez = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(getApplicationContext(), getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_main);

        if (getIntent().hasExtra("USUARIO")) {
            usuarioLogueado = getIntent().getStringExtra("USUARIO");
        }

        etTrayecto = findViewById(R.id.etTrayecto);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);
        btnCaptura = findViewById(R.id.btnCaptura);
        btnIrHistorial = findViewById(R.id.btnIrHistorial);

        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(17.0);

        mLocationOverlay = new MyLocationNewOverlay(map);
        mLocationOverlay.enableMyLocation();
        mLocationOverlay.enableFollowLocation();
        map.getOverlays().add(mLocationOverlay);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        btnCaptura.setOnClickListener(v -> {
            String nombreTrayecto = etTrayecto.getText().toString().trim();

            if (!isCapturing) {
                if (nombreTrayecto.isEmpty()) {
                    Toast.makeText(this, "Escribe el nombre del trayecto", Toast.LENGTH_SHORT).show();
                    return;
                }
                isCapturing = true;
                btnCaptura.setText("Detener captura");
                btnCaptura.setBackgroundColor(getResources().getColor(android.R.color.holo_red_dark));
                tvEstado.setText("Estado: Capturando trayecto...");
                tvEstado.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                etTrayecto.setEnabled(false);

                // Se eliminó la lectura vieja para que empiece a registrar limpiamente desde cero
                Toast.makeText(this, "Captura iniciada", Toast.LENGTH_SHORT).show();
            } else {
                isCapturing = false;
                btnCaptura.setText("Iniciar captura");
                btnCaptura.setBackgroundColor(getResources().getColor(android.R.color.holo_blue_dark));
                tvEstado.setText("Estado: Captura detenida");
                tvEstado.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                etTrayecto.setEnabled(true);
                Toast.makeText(this, "Captura detenida", Toast.LENGTH_SHORT).show();
            }
        });

        btnIrHistorial.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistorialActivity.class);
            intent.putExtra("USUARIO", usuarioLogueado);
            startActivity(intent);
        });

        verificarPermisosGPS();
    }

    private void verificarPermisosGPS() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
        } else {
            empezarAListenerUbicacion();
        }
    }

    private void empezarAListenerUbicacion() {
        try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 1, this);
                }
                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000, 1, this);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        double lat = location.getLatitude();
        double lon = location.getLongitude();

        tvUltimaCoordenada.setText("Lat: " + lat + ", Lon: " + lon);

        if (!mapaCentradoPorPrimeraVez) {
            map.getController().setCenter(new GeoPoint(lat, lon));
            mapaCentradoPorPrimeraVez = true;
        }

        if (isCapturing) {
            String trayecto = etTrayecto.getText().toString().trim();
            enviarCoordenadaAlServidor(usuarioLogueado, trayecto, lat, lon);
        }
    }

    private void enviarCoordenadaAlServidor(String usuario, String trayecto, double lat, double lon) {
        new Thread(() -> {
            try {
                String urlString = "https://mark.proyectoequipo04.com/gps/ws/guardar_coordenada.php";
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

                String postData = "usuario=" + URLEncoder.encode(usuario, "UTF-8") +
                        "&trayecto=" + URLEncoder.encode(trayecto, "UTF-8") +
                        "&latitud=" + lat +
                        "&longitud=" + lon;

                OutputStream os = conn.getOutputStream();
                os.write(postData.getBytes());
                os.flush();
                os.close();
                conn.getResponseCode();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            empezarAListenerUbicacion();
        }
    }

    @Override
    protected void onResume() { super.onResume(); map.onResume(); }
    @Override
    protected void onPause() { super.onPause(); map.onPause(); }
    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override
    public void onProviderEnabled(@NonNull String provider) {}
    @Override
    public void onProviderDisabled(@NonNull String provider) {}
}