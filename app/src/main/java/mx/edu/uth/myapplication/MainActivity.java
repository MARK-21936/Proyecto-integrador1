package mx.edu.uth.myapplication;

import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvEstado, tvUltimaCoordenada;
    private Button btnCaptura;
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
        setContentView(R.layout.activity_main);

        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);
        btnCaptura = findViewById(R.id.btnCaptura);

        btnCaptura.setOnClickListener(v -> {
            pausado = !pausado;
            btnCaptura.setText(pausado ? "Iniciar captura" : "Pausar captura");
            actualizarEstado();
        });

        actualizarEstado();
        actualizarCoordenada(null);
        handler.postDelayed(runnableCronometro, 1000);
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(runnableCronometro);
    }
}