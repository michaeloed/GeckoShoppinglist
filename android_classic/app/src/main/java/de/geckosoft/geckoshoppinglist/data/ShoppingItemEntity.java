package de.geckosoft.geckoshoppinglist.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity(tableName = "shopping_items",
        foreignKeys = {
                @ForeignKey(entity = ShoppingListEntity.class, parentColumns = "id",
                        childColumns = "listId", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = ArticleEntity.class, parentColumns = "id",
                        childColumns = "articleId", onDelete = ForeignKey.RESTRICT)
        },
        indices = {@Index("listId"), @Index("articleId"),
                @Index(value = {"listId", "articleId"}, unique = true)})
public class ShoppingItemEntity {
    @PrimaryKey
    @NonNull
    public String id;
    @NonNull
    public String listId;
    @NonNull
    public String articleId;
    public boolean checked;
    public boolean pendingSync;
    @ColumnInfo(defaultValue = "0")
    public boolean deleted;

    public ShoppingItemEntity(@NonNull String id, @NonNull String listId,
                              @NonNull String articleId, boolean checked, boolean pendingSync) {
        this.id = id;
        this.listId = listId;
        this.articleId = articleId;
        this.checked = checked;
        this.pendingSync = pendingSync;
    }
}
