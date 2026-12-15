package de.geckosoft.geckoshoppinglist.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import lombok.AllArgsConstructor;
import androidx.room.ColumnInfo;
import androidx.room.Ignore;

@Entity(tableName = "shopping_lists")
@AllArgsConstructor
public class ShoppingListEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String name;

    @NonNull
    public String createdAt;

    @ColumnInfo(defaultValue = "0")
    public boolean pendingSync;

    @Ignore
    public ShoppingListEntity(@NonNull String id, @NonNull String name, @NonNull String createdAt) {
        this(id, name, createdAt, false);
    }
}
