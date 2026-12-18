package de.geckosoft.geckoshoppinglist.data;

import java.io.IOException;

import de.geckosoft.geckoshoppinglist.ShoppingListClient;

public class ShoppingListSync {
    private final ShoppingListClient client;
    private final ShoppingListRepository repository;

    public ShoppingListSync(ShoppingListDao dao, String baseUrl) {
        client = new ShoppingListClient(baseUrl);
        repository = new ShoppingListRepository(dao, client::getListNames);
    }

    public ShoppingListRepository.Result run(String token) throws IOException {
        return repository.syncNewLists(token, client::createList);
    }
}
