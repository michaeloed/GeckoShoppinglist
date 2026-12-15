package de.geckosoft.geckoshoppinglistserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "GECKO_SHOPPING_LIST_JWT_SECRET=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
class GeckoShoppingListServerApplicationTests {

    @Test
    void contextLoads() {
    }

}
