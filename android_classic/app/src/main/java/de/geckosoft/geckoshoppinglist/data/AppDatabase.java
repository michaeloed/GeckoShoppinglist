package de.geckosoft.geckoshoppinglist.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.annotation.NonNull;

@Database(entities = {ShoppingListEntity.class, ArticleEntity.class, ShoppingItemEntity.class},
        version = 3, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase instance;
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN pendingSync INTEGER NOT NULL DEFAULT 0");
            db.execSQL("CREATE TABLE IF NOT EXISTS articles (id TEXT NOT NULL, name TEXT NOT NULL, normalizedName TEXT NOT NULL, pendingSync INTEGER NOT NULL, PRIMARY KEY(id))");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_articles_normalizedName ON articles(normalizedName)");
            db.execSQL("CREATE TABLE IF NOT EXISTS shopping_items (id TEXT NOT NULL, listId TEXT NOT NULL, articleId TEXT NOT NULL, checked INTEGER NOT NULL, pendingSync INTEGER NOT NULL, PRIMARY KEY(id), FOREIGN KEY(listId) REFERENCES shopping_lists(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(articleId) REFERENCES articles(id) ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_shopping_items_listId ON shopping_items(listId)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_shopping_items_articleId ON shopping_items(articleId)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_shopping_items_listId_articleId ON shopping_items(listId, articleId)");
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE articles ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE shopping_items ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0");
        }
    };

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "shopping-lists.db")
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3).build();
                }
            }
        }
        return instance;
    }

    public abstract ShoppingListDao shoppingListDao();
    public abstract ShoppingItemDao shoppingItemDao();
}
