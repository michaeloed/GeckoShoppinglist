package de.geckosoft.geckoshoppinglist.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity(tableName = "articles", indices = @Index(value = "normalizedName", unique = true))
public class ArticleEntity {
    @PrimaryKey
    @NonNull
    public String id;
    @NonNull
    public String name;
    @NonNull
    public String normalizedName;
    public boolean pendingSync;
    @ColumnInfo(defaultValue = "0")
    public boolean deleted;

    public ArticleEntity(@NonNull String id, @NonNull String name,
                         @NonNull String normalizedName, boolean pendingSync) {
        this.id = id;
        this.name = name;
        this.normalizedName = normalizedName;
        this.pendingSync = pendingSync;
    }
}
