package de.geckosoft.geckoshoppinglist;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.geckosoft.geckoshoppinglist.data.AppDatabase;
import de.geckosoft.geckoshoppinglist.data.ArticleEntity;
import de.geckosoft.geckoshoppinglist.data.ShoppingItemDao;

public class ArticleManagementActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<ArticleEntity> articles = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private TextView status;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(R.string.manage_articles);
        setContentView(R.layout.activity_article_management);
        status = findViewById(R.id.articleManagementStatus);
        empty = findViewById(R.id.articlesEmpty);
        ListView list = findViewById(R.id.articlesView);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> showActions(articles.get(position)));
        findViewById(R.id.newArticleButton).setOnClickListener(v -> showEditor(null));
        refresh();
    }

    private ShoppingItemDao dao() {
        return AppDatabase.getInstance(getApplicationContext()).shoppingItemDao();
    }

    private void refresh() {
        executor.execute(() -> {
            try {
                List<ArticleEntity> result = dao().getArticles();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    articles.clear();
                    articles.addAll(result);
                    adapter.clear();
                    for (ArticleEntity article : result) adapter.add(article.name);
                    empty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (SQLiteException e) {
                showStorageError(e);
            }
        });
    }

    private void showActions(ArticleEntity article) {
        String[] actions = {getString(R.string.edit_article), getString(R.string.delete_article)};
        new AlertDialog.Builder(this).setTitle(article.name).setItems(actions, (dialog, which) -> {
            if (which == 0) showEditor(article);
            else confirmDelete(article);
        }).show();
    }

    private void showEditor(ArticleEntity article) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(R.string.article_name);
        if (article != null) {
            input.setText(article.name);
            input.setSelection(input.length());
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(article == null ? R.string.new_article : R.string.edit_article)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty() || name.indexOf((char) 0) >= 0) {
                        input.setError(getString(R.string.empty_name));
                        return;
                    }
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                    executor.execute(() -> {
                        try {
                            ShoppingItemDao.RenameResult result = article == null
                                    ? (dao().createArticle(name) ? ShoppingItemDao.RenameResult.SAVED
                                            : ShoppingItemDao.RenameResult.DUPLICATE)
                                    : dao().renameArticle(article.id, name);
                            runOnUiThread(() -> {
                                if (isFinishing() || isDestroyed()) return;
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                if (result == ShoppingItemDao.RenameResult.SAVED) {
                                    dialog.dismiss();
                                    status.setText(R.string.articles_local_notice);
                                    refresh();
                                } else if (result == ShoppingItemDao.RenameResult.DUPLICATE) {
                                    input.setError(getString(R.string.article_duplicate));
                                } else {
                                    dialog.dismiss();
                                    status.setText(R.string.article_no_longer_exists);
                                    refresh();
                                }
                            });
                        } catch (SQLiteException e) {
                            showStorageError(e);
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) {
                                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                }
                            });
                        }
                    });
                }));
        dialog.show();
    }

    private void confirmDelete(ArticleEntity article) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_article)
                .setMessage(getString(R.string.article_delete_confirmation, article.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> executor.execute(() -> {
                    try {
                        boolean deleted = dao().deleteArticle(article.id);
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            status.setText(deleted ? R.string.articles_local_notice
                                    : R.string.article_no_longer_exists);
                            refresh();
                        });
                    } catch (SQLiteException e) {
                        showStorageError(e);
                    }
                }))
                .show();
    }

    private void showStorageError(SQLiteException error) {
        Log.e("ArticleManagement", "Lokaler Zugriff fehlgeschlagen", error);
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) status.setText(R.string.item_storage_error);
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
