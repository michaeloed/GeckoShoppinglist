package de.geckosoft.geckoshoppinglist.data;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import de.geckosoft.geckoshoppinglist.ShoppingListClient;
import de.geckosoft.geckoshoppinglist.dto.ShoppingListResponse;

public class ShoppingListRepository {
    public interface ListSource {
        List<ShoppingListResponse> getLists(String token) throws IOException;
    }

    public static class Result {
        public final List<ShoppingListEntity> lists;
        public final boolean cached;

        Result(List<ShoppingListEntity> lists, boolean cached) {
            this.lists = lists;
            this.cached = cached;
        }
    }

    private final ShoppingListDao dao;
    private final ListSource source;

    public ShoppingListRepository(ShoppingListDao dao, ListSource source) {
        this.dao = dao;
        this.source = source;
    }

    public Result load(String token) throws IOException {
        List<ShoppingListResponse> responses;
        try {
            responses = source.getLists(token);
        } catch (ShoppingListClient.HttpException e) {
            throw e;
        } catch (IOException e) {
            List<ShoppingListEntity> cached = dao.getAll();
            if (cached.isEmpty()) {
                throw e;
            }
            return new Result(cached, true);
        }

        List<ShoppingListEntity> entities = new ArrayList<>();
        for (ShoppingListResponse response : responses) {
            entities.add(ShoppingListMapper.toEntity(response));
        }
        dao.saveAll(entities);
        return new Result(dao.getAll(), false);
    }
}
