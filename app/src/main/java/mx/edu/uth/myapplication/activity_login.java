package mx.edu.uth.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class activity_login extends AppCompatActivity {

    private EditText etUsuario, etPassword;
    private Button btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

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
        btnLogin.setEnabled(false);

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String urlString = "https://mark.proyectoequipo04.com/gps/ws/api.php";
                URL url = new URL(urlString);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");

                String postData = "username=" + URLEncoder.encode(user, "UTF-8")
                        + "&password=" + URLEncoder.encode(pass, "UTF-8");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }

                int statusCode = conn.getResponseCode();
                InputStream stream = statusCode >= 400 ? conn.getErrorStream() : conn.getInputStream();

                BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                boolean acceso = jsonResponse.optBoolean("acceso", false);
                String nombreCompleto = (jsonResponse.optString("nombre", "") + " "
                        + jsonResponse.optString("apellidoPaterno", "")).trim();
                String mensaje = jsonResponse.optString("mensaje", "Credenciales incorrectas");

                runOnUiThread(() -> {
                    btnLogin.setEnabled(true);
                    if (acceso) {
                        SharedPreferences prefs = getSharedPreferences("gps360_prefs", MODE_PRIVATE);
                        prefs.edit().putString("USUARIO", user).apply();

                        String saludo = nombreCompleto.isEmpty() ? user : nombreCompleto;
                        Toast.makeText(activity_login.this, "Bienvenido " + saludo, Toast.LENGTH_LONG).show();

                        Intent intent = new Intent(activity_login.this, MainActivity.class);
                        intent.putExtra("USUARIO", user);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(activity_login.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnLogin.setEnabled(true);
                    Toast.makeText(activity_login.this, "Error de conexión con el servidor", Toast.LENGTH_SHORT).show();
                });
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }).start();
    }
}