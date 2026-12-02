package mx.edu.uth.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class activity_login extends AppCompatActivity {

    private EditText etUsuario, etPassword;
    private Button btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Vincular los componentes con el XML
        etUsuario = findViewById(R.id.etUsuario);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> {
            String usuario = etUsuario.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (usuario.isEmpty() || password.isEmpty()) {
                Toast.makeText(activity_login.this, "Llena todos los campos", Toast.LENGTH_SHORT).show();
            } else {
                validarLoginEnServidor(usuario, password);
            }
        });
    }

    private void validarLoginEnServidor(String user, String pass) {
        new Thread(() -> {
            try {
                String urlString = "https://mark.proyectoequipo04.com/gps/ws/api.php";
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

                String postData = "username=" + URLEncoder.encode(user, "UTF-8") +
                        "&password=" + URLEncoder.encode(pass, "UTF-8");

                OutputStream os = conn.getOutputStream();
                os.write(postData.getBytes());
                os.flush();
                os.close();

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                boolean acceso = jsonResponse.getBoolean("acceso");

                runOnUiThread(() -> {
                    if (acceso) {
                        String nombreCompleto = jsonResponse.optString("nombre", "") + " " + jsonResponse.optString("apellidoPaterno", "");
                        Toast.makeText(activity_login.this, "Bienvenido " + nombreCompleto, Toast.LENGTH_LONG).show();

                        // Abrir el mapa (MainActivity) al iniciar sesión correctamente
                        Intent intent = new Intent(activity_login.this, MainActivity.class);
                        intent.putExtra("USUARIO", user);
                        startActivity(intent);
                        finish();
                    } else {
                        String mensaje = jsonResponse.optString("mensaje", "Credenciales incorrectas");
                        Toast.makeText(activity_login.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(activity_login.this, "Error de conexión con el servidor", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}