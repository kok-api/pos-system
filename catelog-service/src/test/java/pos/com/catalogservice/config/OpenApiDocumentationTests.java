package pos.com.catalogservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pos.com.catalogservice.controller.CategoryController;
import pos.com.catalogservice.controller.FileMediaController;
import pos.com.catalogservice.controller.ProductController;
import pos.com.catalogservice.controller.PromotionController;
import pos.com.catalogservice.controller.SupplierController;
import pos.com.catalogservice.service.CategoryService;
import pos.com.catalogservice.service.FileMediaService;
import pos.com.catalogservice.service.ProductOptionsService;
import pos.com.catalogservice.service.ProductService;
import pos.com.catalogservice.service.PromotionService;
import pos.com.catalogservice.service.SupplierService;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = OpenApiDocumentationTests.WebApplication.class,
        properties = "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
class OpenApiDocumentationTests {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private CategoryService categoryService;
    @MockitoBean
    private FileMediaService fileMediaService;
    @MockitoBean
    private ProductOptionsService productOptionsService;
    @MockitoBean
    private ProductService productService;
    @MockitoBean
    private PromotionService promotionService;
    @MockitoBean
    private SupplierService supplierService;

    @Test
    void returnsClientErrorsForMissingFilesAndUnknownRoutes() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();

        mvc.perform(multipart("/api/v1/files"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mvc.perform(get("/api/v1/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void publishesCatalogOperationsAndBothProductCreateRequestFormats() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("POS Catalog API"))
                .andExpect(jsonPath("$.paths['/api/v1/categories'].post.requestBody.content['multipart/form-data']"
                        + ".schema.properties.name.type").value("string"))
                .andExpect(jsonPath("$.paths['/api/v1/suppliers']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/promotions']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/files']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.requestBody.content['application/json']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.requestBody.content['multipart/form-data']"
                        + ".schema.properties.options.type").value("string"))
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.requestBody.content['multipart/form-data']"
                        + ".schema.required").isArray());

        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
    }

    @Test
    void documentsKhmerNamesInJsonAndMultipartWrites() throws Exception {
        var docs = MockMvcBuilders.webAppContextSetup(context).build()
                .perform(get("/v3/api-docs")).andExpect(status().isOk());

        for (String schema : new String[]{"CategoryRequest", "SupplierRequest", "ProductCreateRequest", "ProductRequest"}) {
            docs.andExpect(jsonPath("$.components.schemas." + schema + ".required").value(hasItem("nameKh")));
        }

        for (String resource : new String[]{"categories", "suppliers", "products"}) {
            String multipartSchema = ".requestBody.content['multipart/form-data'].schema";
            String collection = "$.paths['/api/v1/" + resource + "']";
            String item = "$.paths['/api/v1/" + resource + "/{id}']";
            docs.andExpect(jsonPath(collection + ".post" + multipartSchema + ".required").value(hasItem("nameKh")))
                    .andExpect(jsonPath(item + ".put" + multipartSchema + ".required").value(hasItem("nameKh")));
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import({OpenApiConfig.class, CategoryController.class, FileMediaController.class, ProductController.class,
            PromotionController.class, SupplierController.class})
    static class WebApplication {
    }
}
