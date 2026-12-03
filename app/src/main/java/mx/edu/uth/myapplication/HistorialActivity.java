package mx.edu.uth.myapplication;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistorialActivity extends AppCompatActivity {
    // Commit 2: ajuste de historial

    // Commit 3: revision final de historial

    public static class RegistroTrayecto {
        public final String nombre;
        public final long fechaMs;

        public RegistroTrayecto(String nombre, long fechaMs) {
            this.nombre = nombre;
            this.fechaMs = fechaMs;
        }

        public String getFechaFormateada() {
            return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(new Date(fechaMs));
        }

        @Override
        public String toString() {
            return nombre + " " + getFechaFormateada();
        }
    }

    private final List<RegistroTrayecto> listaOriginal = new ArrayList<>();
    private final List<RegistroTrayecto> listaFiltrada = new ArrayList<>();
    private ArrayAdapter<RegistroTrayecto> adapter;
    private boolean masRecientesPrimero = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historial);

        EditText etBuscar = findViewById(R.id.etBuscar);
        Button btnOrdenar = findViewById(R.id.btnOrdenar);
        ListView lvHistorial = findViewById(R.id.lvHistorial);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaFiltrada);
        lvHistorial.setAdapter(adapter);

        // Ejemplo inicial (puedes llenar listaOriginal desde tu respuesta JSON del web service)
        cargarTrayectosEjemplo();

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarYOrdenar(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnOrdenar.setOnClickListener(v -> {
            masRecientesPrimero = !masRecientesPrimero;
            btnOrdenar.setText(masRecientesPrimero ? "Más recientes" : "Más antiguos");
            filtrarYOrdenar(etBuscar.getText().toString());
        });
    }

    private void cargarTrayectosEjemplo() {
        listaOriginal.clear();
        listaOriginal.add(new RegistroTrayecto("Trayecto Calpan UTH", System.currentTimeMillis() - 7200000L));
        listaOriginal.add(new RegistroTrayecto("Ruta Xalmimilulco", System.currentTimeMillis()));
        filtrarYOrdenar("");
    }

    private void filtrarYOrdenar(String texto) {
        String query = texto.trim().toLowerCase(Locale.getDefault());
        listaFiltrada.clear();

        for (RegistroTrayecto item : listaOriginal) {
            if (query.isEmpty() || item.nombre.toLowerCase(Locale.getDefault()).contains(query)) {
                listaFiltrada.add(item);
            }
        }

        Collections.sort(listaFiltrada, (a, b) -> masRecientesPrimero
                ? Long.compare(b.fechaMs, a.fechaMs)
                : Long.compare(a.fechaMs, b.fechaMs));

        adapter.notifyDataSetChanged();
    }
}