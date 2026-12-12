package io.portfolio;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public record SkillLabel(String name, String iconFile) {
    static List<SkillLabel> parseSummary(String summary) {
        return summary == null ? List.of() : fromNames(Arrays.asList(summary.split("[·,|\\r\\n]+")));
    }

    static List<SkillLabel> fromNames(List<String> names) {
        return names.stream()
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .map(name -> new SkillLabel(name, iconFor(name)))
                .toList();
    }

    private static String iconFor(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "python", "python 3", "파이썬" -> "python.svg";
            case "linux", "리눅스" -> "linux.svg";
            case "java", "자바" -> "java.svg";
            case "spring", "spring boot", "springboot", "spring framework" -> "spring.svg";
            case "postgresql", "postgres" -> "postgresql.svg";
            case "mysql" -> "mysql.svg";
            case "mongodb", "mongo db", "mongo" -> "database.svg";
            case "oracle", "oracle database", "oracle db" -> "database.svg";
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
            default -> "code.svg";
        };
    }
}

