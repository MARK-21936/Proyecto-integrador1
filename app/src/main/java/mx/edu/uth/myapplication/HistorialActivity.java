package mx.edu.uth.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistorialActivity extends AppCompatActivity {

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
            return nombre + " · " + getFechaFormateada();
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

        cargarTrayectosEjemplo();

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarYOrdenar(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnOrdenar.setOnClickListener(v -> {
            masRecientesPrimero = !masRecientesPrimero;
            btnOrdenar.setText(masRecientesPrimero ? "Más recientes" : "Más antiguos");
            filtrarYOrdenar(etBuscar.getText().toString());
        });

        // Clic en un trayecto para abrir MainActivity y mostrarlo en el mapa
        lvHistorial.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < listaFiltrada.size()) {
                RegistroTrayecto seleccionado = listaFiltrada.get(position);
                Intent intent = new Intent(HistorialActivity.this, MainActivity.class);
                intent.putExtra("nombre_trayecto", seleccionado.nombre);
                intent.putExtra("fecha_ms", seleccionado.fechaMs);
                startActivity(intent);
            }
        });

        // Pulsación larga para eliminar un trayecto local
        lvHistorial.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < listaFiltrada.size()) {
                RegistroTrayecto seleccionado = listaFiltrada.get(position);
                eliminarTrayectoLocal(seleccionado, etBuscar.getText().toString());
                return true;
            }
            return false;
        });
    }

    private void eliminarTrayectoLocal(RegistroTrayecto item, String textoFiltro) {
        if (listaOriginal.remove(item)) {
            filtrarYOrdenar(textoFiltro);
            Toast.makeText(this, "Eliminado: " + item.nombre, Toast.LENGTH_SHORT).show();
        }
    }

    private void cargarTrayectosEjemplo() {
        listaOriginal.clear();
        listaOriginal.add(new RegistroTrayecto("Trayecto Calpan - UTH", System.currentTimeMillis() - 7200000L));
        listaOriginal.add(new RegistroTrayecto("Ruta Xalmimilulco", System.currentTimeMillis()));
        filtrarYOrdenar("");
    }

    private void filtrarYOrdenar(String texto) {
        String query = texto == null ? "" : texto.trim().toLowerCase(Locale.getDefault());
        listaFiltrada.clear();

        for (RegistroTrayecto item : listaOriginal) {
            boolean coincideNombre = item.nombre.toLowerCase(Locale.getDefault()).contains(query);
            boolean coincideFecha = item.getFechaFormateada().toLowerCase(Locale.getDefault()).contains(query);
            if (query.isEmpty() || coincideNombre || coincideFecha) {
                listaFiltrada.add(item);
            }
        }

        Collections.sort(listaFiltrada, new Comparator<RegistroTrayecto>() {
            @Override
            public int compare(RegistroTrayecto a, RegistroTrayecto b) {
                return masRecientesPrimero
                        ? Long.compare(b.fechaMs, a.fechaMs)
                        : Long.compare(a.fechaMs, b.fechaMs);
            }
        });

        adapter.notifyDataSetChanged();
    }
}