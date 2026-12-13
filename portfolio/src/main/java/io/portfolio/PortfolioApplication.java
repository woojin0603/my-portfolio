package io.portfolio;

import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PortfolioApplication {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(PortfolioApplication.class);
        app.setDefaultProperties(Map.of(
                "spring.servlet.multipart.max-file-size", "10MB",
                "spring.servlet.multipart.max-request-size", "11MB",
                "server.servlet.session.cookie.same-site", "strict"));
        app.run(args);
    }
}

