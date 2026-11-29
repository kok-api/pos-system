package pos.com.catalogservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    OpenAPI catalogOpenApi() {
        return new OpenAPI().info(new Info()
                .title("POS Catalog API")
                .version("v1")
                .description("Manage categories, suppliers, products, product options, promotions, and images."));
    }

    @Bean
    OpenApiCustomizer catalogMultipartFields() {
        return api -> api.getPaths().values().forEach(path ->
                path.readOperations().forEach(this::documentMultipartFields));
    }

    private void documentMultipartFields(Operation operation) {
        var body = operation.getRequestBody();
        if (body == null || body.getContent() == null || operation.getParameters() == null) {
            return;
        }
        var multipart = body.getContent().get(MediaType.MULTIPART_FORM_DATA_VALUE);
        if (multipart == null) {
            return;
        }

        // The catalog uses @RequestParam for multipart text fields.
        Schema<?> fields = multipart.getSchema() == null ? new ObjectSchema() : multipart.getSchema();
        multipart.setSchema(fields);
        var formFields = operation.getParameters().stream()
                .filter(parameter -> "query".equals(parameter.getIn()) && parameter.getSchema() != null)
                .toList();
        for (var field : formFields) {
            var schema = field.getSchema();
            if (field.getDescription() != null) {
                schema.setDescription(field.getDescription());
            }
            fields.addProperty(field.getName(), schema);
            if (Boolean.TRUE.equals(field.getRequired())) {
                fields.addRequiredItem(field.getName());
                body.setRequired(true);
            }
        }
        operation.getParameters().removeAll(formFields);
    }
}
