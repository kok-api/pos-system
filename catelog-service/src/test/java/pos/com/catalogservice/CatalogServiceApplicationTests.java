package pos.com.catalogservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pos.com.catalogservice.entity.CategoryEntity;
import pos.com.catalogservice.repository.CategoryRepository;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class CatalogServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CategoryRepository categories;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void createsProductsWithoutOptionsAndAddsAnOptionLater() throws Exception {
        var category = new CategoryEntity();
        category.setName("Tea");
        category.setNameKh("តែ");
        Long categoryId = categories.save(category).getId();
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();

        var created = mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId": %d, "name": "Green Tea", "nameKh": "តែបៃតង", "options": null}
                                """.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.options").value(hasSize(0)))
                .andReturn();
        Number productId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");

        mvc.perform(multipart("/api/v1/products")
                        .param("categoryId", categoryId.toString())
                        .param("name", "Black Tea")
                        .param("nameKh", "តែខ្មៅ"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.options").value(hasSize(0)));

        mvc.perform(post("/api/v1/products/{productId}/options", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productCode": "TEA-GREEN-500", "unitPrice": 1.25}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/products/{productId}/options", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].productCode").value("TEA-GREEN-500"));
    }

}
