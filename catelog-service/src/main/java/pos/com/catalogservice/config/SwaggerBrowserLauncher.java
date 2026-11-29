package pos.com.catalogservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@ConditionalOnProperty("catalog.swagger.chrome.path")
class SwaggerBrowserLauncher {

    private static final Logger log = LoggerFactory.getLogger(SwaggerBrowserLauncher.class);

    private final String chromePath;

    SwaggerBrowserLauncher(@Value("${catalog.swagger.chrome.path}") String chromePath) {
        this.chromePath = chromePath;
    }

    @EventListener
    void openSwagger(ApplicationReadyEvent event) {
        if (!(event.getApplicationContext() instanceof ServletWebServerApplicationContext context)
                || !context.getEnvironment().getProperty("springdoc.swagger-ui.enabled", Boolean.class, true)) {
            return;
        }

        String swaggerPath = context.getEnvironment().getProperty("springdoc.swagger-ui.path", "/swagger-ui.html");
        String swaggerUrl = "http://localhost:" + context.getWebServer().getPort()
                + context.getServletContext().getContextPath() + swaggerPath;

        try {
            new ProcessBuilder(chromePath, swaggerUrl).start();
            log.info("Opened Swagger UI in Chrome at {}", swaggerUrl);
        } catch (IOException ex) {
            log.warn("Could not launch Chrome: {}. Open Swagger UI at {}", ex.getMessage(), swaggerUrl);
        }
    }
}
