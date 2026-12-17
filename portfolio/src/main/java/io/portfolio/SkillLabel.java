package io.portfolio;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public record SkillLabel(String name, String iconFile) {
    static List<SkillLabel> parseSummary(String summary) {
        if (summary == null) return List.of();
        return fromNames(Arrays.asList(summary.split("[·,|\\r\\n]+")));
    }

    public Category category() {
        String key = normalizedName(name);
        return switch (key) {
            case "java", "자바", "kotlin", "python", "파이썬", "javascript", "js", "typescript", "ts",
                    "go", "golang", "rust", "c", "c++", "c#", "swift", "php", "ruby", "dart",
                    "scala", "r", "lua", "groovy", "elixir" -> Category.LANGUAGE;
            case "spring", "spring boot", "springboot", "spring framework", "spring mvc", "spring security",
                    "spring data jpa", "jpa", "hibernate", "querydsl", "jdbc", "spring mail", "django",
                    "fastapi", "node", "node.js", "nodejs", "express", "express.js", "jsoup", "pdfbox",
                    "spring webflux", "spring batch", "spring cloud", "spring actuator", "spring boot actuator", "flask", "nestjs",
                    "laravel", "rails", ".net", ".net core", "asp.net core", "graphql", "grpc", "rest api",
                    "kafka", "apache kafka", "rabbitmq", "tomcat", "apache tomcat" -> Category.BACKEND;
            case "react", "react.js", "next.js", "vue", "vue.js", "angular", "svelte", "html",
                    "html5", "css", "css3", "tailwind css", "tailwind", "pwa", "thymeleaf", "leaflet", "leaflet.js", "progressive web app",
                    "nextjs", "flutter", "android", "android webview", "react native", "redux", "bootstrap", "sass", "webpack",
                    "storybook", "nuxt", "angularjs", "webview" -> Category.FRONTEND;
            case "vite", "vite.js" -> Category.TOOLING;
            case "mysql", "tidb", "tidb cloud", "h2", "mongodb", "mongo db", "mongo", "oracle",
                    "oracle database", "oracle db", "postgresql", "postgres", "sqlite", "redis",
                    "elasticsearch", "sql", "database", "데이터베이스", "h2 database", "sql server",
                    "microsoft sql server", "mssql", "mariadb", "dynamodb", "neo4j", "cassandra",
                    "supabase", "firestore", "cloud firestore" -> Category.DATABASE;
            default -> Category.TOOLING;
        };
    }

    public enum Category {
        LANGUAGE("language", "Languages"),
        BACKEND("backend", "Backend"),
        FRONTEND("frontend", "Frontend"),
        DATABASE("database", "Databases"),
        TOOLING("tooling", "Dev & Deployment");

        private final String key;
        private final String label;

        Category(String key, String label) {
            this.key = key;
            this.label = label;
        }

        public String key() { return key; }
        public String label() { return label; }
    }

    static List<SkillLabel> fromNames(List<String> names) {
        return names.stream()
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .map(name -> new SkillLabel(name, iconFor(name)))
                .sorted(Comparator.comparing(SkillLabel::category)
                        .thenComparing(SkillLabel::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(SkillLabel::name))
                .toList();
    }

    private static String normalizedName(String name) {
        return name.strip().toLowerCase(Locale.ROOT).replaceFirst("\\s+v?\\d+(?:[.]\\d+)*$", "");
    }

    private static String iconFor(String name) {
        return switch (normalizedName(name)) {
            case "python", "python 3", "파이썬" -> "python.svg";
            case "linux", "리눅스" -> "linux.svg";
            case "java", "자바" -> "java.svg";
            case "spring" -> "spring.svg";
            case "spring boot", "springboot", "spring actuator", "spring boot actuator" -> "spring-boot.svg";
            case "spring framework", "spring mvc", "spring mail", "spring webflux" -> "spring-framework.svg";
            case "postgresql", "postgres" -> "postgresql.svg";
            case "mysql" -> "mysql.svg";
            case "mongodb", "mongo db", "mongo" -> "mongodb.svg";
            case "oracle", "oracle database", "oracle db" -> "oracle.svg";
            case "sql", "database", "데이터베이스" -> "database.svg";
            case "git" -> "git.svg";
            case "github" -> "github.svg";
            case "docker" -> "docker.svg";
            case "javascript", "js" -> "javascript.svg";
            case "typescript", "ts" -> "typescript.svg";
            case "html", "html5" -> "html5.svg";
            case "css", "css3" -> "css3.svg";
            case "react", "react.js" -> "react.svg";
            case "node", "node.js", "nodejs" -> "nodejs.svg";
            case "maven", "apache maven" -> "maven.svg";
            case "gradle" -> "gradle.svg";
            case "bash" -> "bash.svg";
            case "kotlin" -> "kotlin.svg";
            case "spring security" -> "spring-security.svg";
            case "spring data", "spring data jpa" -> "spring-data.svg";
            case "spring batch" -> "spring-batch.svg";
            case "spring cloud" -> "spring-cloud.svg";
            case "hibernate" -> "hibernate.svg";
            case "vite", "vite.js" -> "vitejs.svg";
            case "firebase", "firebase cloud messaging", "fcm" -> "firebase.svg";
            case "django" -> "django.svg";
            case "fastapi" -> "fastapi.svg";
            case "angular" -> "angular.svg";
            case "vue", "vue.js" -> "vuejs.svg";
            case "svelte" -> "svelte.svg";
            case "next.js", "nextjs" -> "nextjs.svg";
            case "tailwind css", "tailwind" -> "tailwindcss.svg";
            case "go", "golang" -> "go.svg";
            case "rust" -> "rust.svg";
            case "c" -> "c.svg";
            case "c++" -> "cplusplus.svg";
            case "c#" -> "csharp.svg";
            case "swift" -> "swift.svg";
            case "php" -> "php.svg";
            case "ruby" -> "ruby.svg";
            case "sqlite" -> "sqlite.svg";
            case "redis" -> "redis.svg";
            case "elasticsearch" -> "elasticsearch.svg";
            case "kubernetes", "k8s" -> "kubernetes.svg";
            case "azure" -> "azure.svg";
            case "google cloud", "gcp" -> "googlecloud.svg";
            case "aws", "amazon web services" -> "amazonwebservices.svg";
            case "jenkins" -> "jenkins.svg";
            case "github actions" -> "githubactions.svg";
            case "junit", "junit4", "junit5", "junit6", "junit jupiter" -> "junit.svg";
            case "playwright" -> "playwright.svg";
            case "tomcat", "apache tomcat" -> "tomcat.svg";
            case "nginx" -> "nginx.svg";
            case "gitlab" -> "gitlab.svg";
            case "terraform" -> "terraform.svg";
            case "flutter" -> "flutter.svg";
            case "android", "android webview" -> "android.svg";
            case "dart" -> "dart.svg";
            case ".net", ".net core", "asp.net core" -> "dotnetcore.svg";
            case "express", "express.js" -> "express.svg";
            case "postman" -> "postman.svg";
            case "kafka", "apache kafka" -> "apachekafka.svg";
            case "rabbitmq" -> "rabbitmq.svg";
            case "jest" -> "jest.svg";
            case "selenium" -> "selenium.svg";
            case "grafana" -> "grafana.svg";
            case "prometheus" -> "prometheus.svg";
            case "sql server", "microsoft sql server", "mssql" -> "microsoftsqlserver.svg";
            case "docker compose" -> "docker.svg";
            case "h2", "h2 database" -> "database.svg";
            case "tidb", "tidb cloud" -> "tidb.svg";
            case "leaflet", "leaflet.js" -> "leaflet.svg";
            case "pwa", "progressive web app" -> "pwa.svg";
            case "caddy", "caddy server" -> "caddy.svg";
            case "render", "render.com" -> "render.svg";
            case "thymeleaf" -> "thymeleaf.svg";
            case "firestore", "cloud firestore" -> "firebase.svg";
            case "bootstrap" -> "bootstrap.svg";
            case "cassandra" -> "cassandra.svg";
            case "dynamodb" -> "dynamodb.svg";
            case "elixir" -> "elixir.svg";
            case "flask" -> "flask.svg";
            case "graphql" -> "graphql.svg";
            case "groovy" -> "groovy.svg";
            case "grpc" -> "grpc.svg";
            case "laravel" -> "laravel.svg";
            case "lua" -> "lua.svg";
            case "mariadb" -> "mariadb.svg";
            case "neo4j" -> "neo4j.svg";
            case "nestjs" -> "nestjs.svg";
            case "nuxt", "nuxt.js" -> "nuxtjs.svg";
            case "r" -> "r.svg";
            case "rails" -> "rails.svg";
            case "react native" -> "reactnative.svg";
            case "redux" -> "redux.svg";
            case "sass" -> "sass.svg";
            case "scala" -> "scala.svg";
            case "storybook" -> "storybook.svg";
            case "supabase" -> "supabase.svg";
            case "webpack" -> "webpack.svg";
            default -> "code.svg";
        };
    }
}

