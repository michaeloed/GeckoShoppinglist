package de.geckosoft.geckoshoppinglist;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String BASE_URL = "http://10.0.2.2:8080/";
    // private  static final String BASE_URL = "http://127.0.0.1:8080/";
    // private static final String BASE_URL = "http://REMOVED_IP:8080/";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private TextView loginStatus;

    private String accessToken;

    private final ActivityResultLauncher<String> localNetworkPermission =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            loginStatus.setText(R.string.local_network_granted);
                        } else {
                            loginStatus.setText(R.string.local_network_denied);
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        loginStatus = findViewById(R.id.loginStatus);

        loginButton.setOnClickListener(v -> startLogin());
    }

    private void startLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            loginStatus.setText(R.string.login_missing_fields);
            return;
        }

        if (Build.VERSION.SDK_INT >= 37 && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK);
            return;
        }

        accessToken = null;
        loginButton.setEnabled(false);
        loginStatus.setText(R.string.login_loading);

        executor.execute(() -> {
                    try {
                        LoginClient client = new LoginClient(BASE_URL);
                        String token = client.login(email, password);
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            accessToken = token;
                            passwordInput.setText("");
                            loginStatus.setText(R.string.login_success);
                            loginButton.setEnabled(true);
                        });
                    } catch (IOException ex) {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            loginStatus.setText(R.string.login_error);
                            loginButton.setEnabled(true);
                        });
                    }
                });
    }
}
