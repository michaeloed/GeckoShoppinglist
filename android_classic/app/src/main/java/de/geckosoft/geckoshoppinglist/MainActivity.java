package de.geckosoft.geckoshoppinglist;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.time.Instant;
import java.util.UUID;

import de.geckosoft.geckoshoppinglist.data.AppDatabase;
import de.geckosoft.geckoshoppinglist.data.ShoppingListEntity;
import de.geckosoft.geckoshoppinglist.data.ShoppingListRepository;
import de.geckosoft.geckoshoppinglist.data.ShoppingListSync;

public class MainActivity extends AppCompatActivity {

    private static final String BASE_URL = "http://10.0.2.2:8080/";
    // private  static final String BASE_URL = "http://127.0.0.1:8080/";
    // private static final String BASE_URL = "http://REMOVED_IP:8080/";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();
    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private TextView loginStatus;
    private TextView shoppingListsStatus;
    private ArrayAdapter<String> shoppingListAdapter;
    private final List<ShoppingListEntity> visibleLists = new ArrayList<>();
    private Button createListButton;
    private Button manageArticlesButton;
    private Button syncListsButton;
    private boolean sessionActive;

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
        shoppingListsStatus = findViewById(R.id.shoppingListsStatus);
        ListView shoppingListView = findViewById(R.id.shoppingListsView);
        shoppingListAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        shoppingListView.setAdapter(shoppingListAdapter);
        loginButton.setOnClickListener(v -> startLogin());
        createListButton = findViewById(R.id.createListButton);
        createListButton.setOnClickListener(v -> showCreateListDialog());
        manageArticlesButton = findViewById(R.id.manageArticlesButton);
        manageArticlesButton.setOnClickListener(v ->
                startActivity(new Intent(this, ArticleManagementActivity.class)));
        syncListsButton = findViewById(R.id.syncListsButton);
        syncListsButton.setOnClickListener(v -> syncLists());
        shoppingListView.setOnItemClickListener((parent, view, position, id) -> {
            if (sessionActive && position < visibleLists.size()) {
                Intent intent = new Intent(this, ShoppingActivity.class);
                intent.putExtra(ShoppingActivity.EXTRA_LIST_ID, visibleLists.get(position).id);
                intent.putExtra(ShoppingActivity.EXTRA_LIST_NAME, visibleLists.get(position).name);
                startActivity(intent);
            }
        });
        Button offlineButton = findViewById(R.id.offlineButton);
        String lastEmail = getPreferences(MODE_PRIVATE).getString("last_email", null);
        if (lastEmail != null) {
            offlineButton.setVisibility(android.view.View.VISIBLE);
        }
        offlineButton.setOnClickListener(v -> {
            accessToken = null;
            syncListsButton.setVisibility(android.view.View.GONE);
            syncListsButton.setEnabled(false);
            sessionActive = true;
            createListButton.setVisibility(android.view.View.VISIBLE);
            manageArticlesButton.setVisibility(android.view.View.VISIBLE);
            loginStatus.setText(getString(R.string.offline_session,
                    getPreferences(MODE_PRIVATE).getString("last_email", "")));
            refreshLocalLists();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionActive) {
            refreshLocalLists();
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        networkExecutor.shutdown();
        super.onDestroy();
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
        sessionActive = false;
        createListButton.setVisibility(android.view.View.GONE);
        manageArticlesButton.setVisibility(android.view.View.GONE);
        syncListsButton.setVisibility(android.view.View.GONE);
        visibleLists.clear();
        shoppingListAdapter.clear();
        shoppingListsStatus.setText("");
        loginButton.setEnabled(false);
        findViewById(R.id.offlineButton).setEnabled(false);
        loginStatus.setText(R.string.login_loading);

        networkExecutor.execute(() -> {
                    try {
                        LoginClient client = new LoginClient(BASE_URL);
                        String token = client.login(email, password);
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            accessToken = token;
                            sessionActive = true;
                            getPreferences(MODE_PRIVATE).edit().putString("last_email", email).apply();
                            findViewById(R.id.offlineButton).setVisibility(android.view.View.VISIBLE);
                            createListButton.setVisibility(android.view.View.VISIBLE);
                            manageArticlesButton.setVisibility(android.view.View.VISIBLE);
                            syncListsButton.setVisibility(android.view.View.VISIBLE);
                            passwordInput.setText("");
                            loginStatus.setText(R.string.login_success);
                            refreshLocalLists();
                            syncLists();
                        });
                    } catch (IOException ex) {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            loginStatus.setText(R.string.login_error);
                            loginButton.setEnabled(true);
                            findViewById(R.id.offlineButton).setEnabled(true);
                        });
                    }
                });
    }

    private void syncLists() {
        String token = accessToken;
        if (token == null) return;
        syncListsButton.setEnabled(false);
        loginButton.setEnabled(false);
        findViewById(R.id.offlineButton).setEnabled(false);
        shoppingListsStatus.setText(R.string.sync_lists_loading);
        networkExecutor.execute(() -> {
            try {
                ShoppingListSync sync = new ShoppingListSync(
                        AppDatabase.getInstance(getApplicationContext()).shoppingListDao(), BASE_URL);
                ShoppingListRepository.Result result = sync.run(token);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || !token.equals(accessToken)) return;
                    refreshLocalLists(result.cached, result.cached
                            ? R.string.shopping_lists_cached : R.string.sync_lists_done);
                    syncListsButton.setEnabled(true);
                    loginButton.setEnabled(true);
                    findViewById(R.id.offlineButton).setEnabled(true);
                });
            } catch (IOException e) {
                showSyncError(token, e);
            } catch (SQLiteException e) {
                Log.e("MainActivity", "Lokaler Speicher ist nicht verfügbar", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || !token.equals(accessToken)) return;
                    shoppingListsStatus.setText(R.string.shopping_lists_storage_error);
                    syncListsButton.setEnabled(true);
                    loginButton.setEnabled(true);
                    findViewById(R.id.offlineButton).setEnabled(true);
                });
            }
        });
    }

    private void showSyncError(String token, IOException error) {
        Log.w("MainActivity", "Listenabgleich fehlgeschlagen", error);
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed() || !token.equals(accessToken)) return;
            int message = R.string.sync_lists_failed;
            if (error instanceof ShoppingListClient.HttpException) {
                int code = ((ShoppingListClient.HttpException) error).statusCode;
                if (code == 401 || code == 403) message = R.string.sync_lists_auth_failed;
                else if (code == 409) message = R.string.sync_lists_conflict;
            }
            refreshLocalLists(true, message);
            syncListsButton.setEnabled(true);
            loginButton.setEnabled(true);
            findViewById(R.id.offlineButton).setEnabled(true);
        });
    }

    void showLocalShoppingLists(List<ShoppingListEntity> lists, boolean cached) {
        visibleLists.clear();
        visibleLists.addAll(lists);
        shoppingListAdapter.clear();
        for (ShoppingListEntity list : lists) {
            shoppingListAdapter.add(list.pendingSync
                    ? getString(R.string.pending_list_name, list.name) : list.name);
        }
        if (cached) {
            shoppingListsStatus.setText(R.string.shopping_lists_cached);
        } else if (lists.isEmpty()) {
            shoppingListsStatus.setText(R.string.shopping_lists_empty);
        } else {
            shoppingListsStatus.setText(R.string.shopping_lists_loaded);
        }
    }

    private void refreshLocalLists() {
        refreshLocalLists(true, 0);
    }

    private void refreshLocalLists(boolean cached, int statusMessage) {
        executor.execute(() -> {
            try {
                List<ShoppingListEntity> lists =
                        AppDatabase.getInstance(getApplicationContext()).shoppingListDao().getAll();
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && sessionActive) {
                        showLocalShoppingLists(lists, cached);
                        if (statusMessage != 0) shoppingListsStatus.setText(statusMessage);
                    }
                });
            } catch (SQLiteException e) {
                Log.e("MainActivity", "Lokaler Speicher ist nicht verfügbar", e);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        shoppingListsStatus.setText(R.string.shopping_lists_storage_error);
                    }
                });
            }
        });
    }

    private void showCreateListDialog() {
        EditText nameInput = new EditText(this);
        nameInput.setHint(R.string.list_name);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.create_list)
                .setView(nameInput)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.create, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = nameInput.getText().toString().trim();
                    if (name.isEmpty() || name.length() > 100) {
                        nameInput.setError(getString(R.string.list_name_invalid));
                        return;
                    }
                    dialog.dismiss();
                    executor.execute(() -> {
                        try {
                            AppDatabase database = AppDatabase.getInstance(getApplicationContext());
                            database.shoppingListDao().save(new ShoppingListEntity(
                                    UUID.randomUUID().toString(), name, Instant.now().toString(), true));
                            List<ShoppingListEntity> lists = database.shoppingListDao().getAll();
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed() && sessionActive) {
                                    showLocalShoppingLists(lists, true);
                                }
                            });
                        } catch (SQLiteException e) {
                            Log.e("MainActivity", "Liste konnte nicht gespeichert werden", e);
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) {
                                    shoppingListsStatus.setText(R.string.shopping_lists_storage_error);
                                }
                            });
                        }
                    });
                }));
        dialog.show();
    }
}
