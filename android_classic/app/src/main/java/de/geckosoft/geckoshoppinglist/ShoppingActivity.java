package de.geckosoft.geckoshoppinglist;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.geckosoft.geckoshoppinglist.data.AppDatabase;
import de.geckosoft.geckoshoppinglist.data.ArticleEntity;
import de.geckosoft.geckoshoppinglist.data.ShoppingItemDao;
import de.geckosoft.geckoshoppinglist.data.ShoppingItemRow;

public class ShoppingActivity extends AppCompatActivity {
    public static final String EXTRA_LIST_ID = "list_id";
    public static final String EXTRA_LIST_NAME = "list_name";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String listId;
    private AutoCompleteTextView articleInput;
    private LinearLayout itemContainer;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        listId = getIntent().getStringExtra(EXTRA_LIST_ID);
        String listName = getIntent().getStringExtra(EXTRA_LIST_NAME);
        if (listId == null || listId.isEmpty() || listName == null) {
            finish();
            return;
        }
        setTitle(listName);
        setContentView(R.layout.activity_shopping);
        articleInput = findViewById(R.id.articleInput);
        itemContainer = findViewById(R.id.itemContainer);
        status = findViewById(R.id.shoppingStatus);
        Button add = findViewById(R.id.addArticleButton);
        add.setOnClickListener(v -> addArticle());
        findViewById(R.id.resetCheckedButton).setOnClickListener(v ->
                executeChange(() -> dao().resetChecked(listId), null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (itemContainer != null) {
            refresh();
        }
    }

    private ShoppingItemDao dao() {
        return AppDatabase.getInstance(getApplicationContext()).shoppingItemDao();
    }

    private void addArticle() {
        String name = articleInput.getText().toString().trim();
        if (name.isEmpty() || name.indexOf((char) 0) >= 0) {
            articleInput.setError(getString(R.string.empty_name));
            return;
        }
        executor.execute(() -> {
            try {
                boolean inserted = dao().addItem(listId, name);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        if (inserted) {
                            articleInput.setText("");
                        } else {
                            articleInput.setError(getString(R.string.article_exists));
                        }
                    }
                });
                refreshOnWorker();
            } catch (SQLiteException e) {
                showStorageError(e);
            }
        });
    }

    private void executeChange(Runnable change, View source) {
        if (source != null) {
            source.setEnabled(false);
        }
        executor.execute(() -> {
            try {
                change.run();
                refreshOnWorker();
            } catch (SQLiteException e) {
                showStorageError(e);
                if (source != null) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            if (source instanceof CheckBox) {
                                CheckBox checkBox = (CheckBox) source;
                                checkBox.setChecked(!checkBox.isChecked());
                            }
                            source.setEnabled(true);
                        }
                    });
                }
            }
        });
    }

    private void refresh() {
        executor.execute(() -> {
            try {
                refreshOnWorker();
            } catch (SQLiteException e) {
                showStorageError(e);
            }
        });
    }

    private void refreshOnWorker() {
        List<ShoppingItemRow> items = dao().getItems(listId);
        List<ArticleEntity> articles = dao().getArticles();
        List<String> names = new ArrayList<>();
        for (ArticleEntity article : articles) {
            names.add(article.name);
        }
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            articleInput.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_dropdown_item_1line, names));
            itemContainer.removeAllViews();
            for (ShoppingItemRow item : items) {
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(item.name);
                checkBox.setChecked(item.checked);
                checkBox.setOnClickListener(v ->
                        executeChange(() -> dao().setChecked(item.id, checkBox.isChecked()), checkBox));
                itemContainer.addView(checkBox);
            }
            status.setText(R.string.items_pending);
        });
    }

    private void showStorageError(SQLiteException error) {
        Log.e("ShoppingActivity", "Lokaler Zugriff fehlgeschlagen", error);
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                status.setText(R.string.item_storage_error);
            }
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
