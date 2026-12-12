package io.portfolio;

import java.io.IOException;
import java.nio.file.Path;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PortfolioApplication {
    public static void main(String[] args) throws IOException {
        if (args.length == 2 && "--init-admin".equals(args[0])) {
            new AdminAccountFile(Path.of(args[1])).initialize(
                    System.getenv("PORTFOLIO_ADMIN_USERNAME"), System.getenv("PORTFOLIO_ADMIN_PASSWORD"));
            return;
        }
        SpringApplication.run(PortfolioApplication.class, args);
    }
}

