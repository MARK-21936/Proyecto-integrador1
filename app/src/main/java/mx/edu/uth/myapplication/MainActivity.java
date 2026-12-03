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

    private TextView tvCronometro, tvDistancia, tvPuntos;
    private Button btnPausa;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long segundos = 0;
    private boolean pausado = false;
    private double distanciaMetros = 0.0;
    private final List<Location> puntos = new ArrayList<>();

    private final Runnable runnableCronometro = new Runnable() {
        @Override
        public void run() {
            if (!pausado) {
                segundos++;
                actualizarCronometro();
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCronometro = findViewById(R.id.tvCronometro);
        tvDistancia = findViewById(R.id.tvDistancia);
        tvPuntos = findViewById(R.id.tvPuntos);
        btnPausa = findViewById(R.id.btnPausa);

        actualizarTextoBotonPausa();
        btnPausa.setOnClickListener(v -> {
            pausado = !pausado;
            actualizarTextoBotonPausa();
        });

        actualizarCronometro();
        actualizarMetricas();
        handler.removeCallbacks(runnableCronometro);
        handler.postDelayed(runnableCronometro, 1000);
    }

    private void actualizarTextoBotonPausa() {
        btnPausa.setText(pausado ? "Reanudar" : "Pausar");
    }

    // Llama este método cada vez que llegue una nueva coordenada Location
    public void agregarPunto(Location nuevaUbicacion) {
        if (pausado || nuevaUbicacion == null) return;
        if (nuevaUbicacion.hasAccuracy() && nuevaUbicacion.getAccuracy() > 50f) return;

        if (!puntos.isEmpty()) {
            Location anterior = puntos.get(puntos.size() - 1);
            distanciaMetros += anterior.distanceTo(nuevaUbicacion);
        }
        puntos.add(nuevaUbicacion);
        actualizarMetricas();
    }

    public void reiniciarTrayecto() {
        segundos = 0;
        distanciaMetros = 0.0;
        pausado = false;
        puntos.clear();
        actualizarTextoBotonPausa();
        actualizarCronometro();
        actualizarMetricas();
    }

    private void actualizarCronometro() {
        long h = segundos / 3600;
        long m = (segundos % 3600) / 60;
        long s = segundos % 60;
        tvCronometro.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s));
    }

    private void actualizarMetricas() {
        tvPuntos.setText("Puntos: " + puntos.size());
        if (distanciaMetros >= 1000) {
            tvDistancia.setText(String.format(Locale.getDefault(), "Distancia: %.2f km", distanciaMetros / 1000.0));
        } else {
            tvDistancia.setText(String.format(Locale.getDefault(), "Distancia: %.0f m", distanciaMetros));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(runnableCronometro);
    }
}