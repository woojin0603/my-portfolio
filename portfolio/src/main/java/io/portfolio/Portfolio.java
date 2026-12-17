package io.portfolio;

import java.net.URI;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("portfolio")
public record Portfolio(
        String name,
        String introduction,
        String photo,
        String email,
        String githubUsername,
        String careerSummary,
        String skillsSummary,
        String certificateSummary,
        @DefaultValue List<Career> careers,
        @DefaultValue List<Project> projects,
        @DefaultValue List<Certificate> certificates,
        @DefaultValue List<Education> education,
        @DefaultValue List<Activity> activities) {

    public Portfolio {
        careers = careers == null ? List.of() : List.copyOf(careers);
        projects = projects == null ? List.of() : List.copyOf(projects);
        certificates = certificates == null ? List.of() : List.copyOf(certificates);
        education = education == null ? List.of() : List.copyOf(education);
        activities = activities == null ? List.of() : List.copyOf(activities);
    }

    public List<SkillLabel> skillLabels() {
        return SkillLabel.parseSummary(skillsSummary);
    }

    public SkillLabel.Category[] skillCategories() {
        return SkillLabel.Category.values();
    }

    public String githubUrl() {
        if (githubUsername == null) return null;
        String username = githubUsername.strip()
                .replaceFirst("(?i)^https?://(?:www[.])?github[.]com/", "")
                .replaceFirst("/$", "");
        return username.matches("[A-Za-z0-9][A-Za-z0-9-]{0,38}")
                ? "https://github.com/" + username : null;
    }

    public record Career(String title, String organization, String period, String description) {}

    public record Project(String title, String description, String repository, @DefaultValue List<String> skills,
                          String overviewFile, @DefaultValue("false") Boolean teamProject, String deploymentUrl,
                          String troubleshootingProblem, String troubleshootingSolution,
                          List<TroubleshootingCase> troubleshootingCases) {
        public Project {
            skills = skills == null ? List.of() : List.copyOf(skills);
            teamProject = Boolean.TRUE.equals(teamProject);
            if (troubleshootingCases == null) {
                troubleshootingCases = hasText(troubleshootingProblem) || hasText(troubleshootingSolution)
                        ? List.of(new TroubleshootingCase("기존 사례", troubleshootingProblem, troubleshootingSolution))
                        : List.of();
            } else {
                troubleshootingCases = troubleshootingCases.stream().filter(java.util.Objects::nonNull).toList();
            }
            troubleshootingProblem = null;
            troubleshootingSolution = null;
        }

        public List<TroubleshootingCase> publishedTroubleshootingCases() {
            return troubleshootingCases.stream().filter(TroubleshootingCase::complete).toList();
        }

        private static boolean hasText(String value) {
            return value != null && !value.isBlank();
        }

        public record TroubleshootingCase(String title, String problem, String solution) {
            public boolean complete() {
                return hasText(title) && hasText(problem) && hasText(solution);
            }
        }

        public List<SkillLabel> skillLabels() {
            return SkillLabel.fromNames(skills);
        }

        public String githubUrl() {
            if (repository == null) return null;
            String path = repository.strip()
                    .replaceFirst("(?i)^https://github[.]com/", "")
                    .replaceFirst("/$", "");
            return path.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")
                    && !path.endsWith("/.") && !path.endsWith("/..")
                    ? "https://github.com/" + path : null;
        }

        public String liveUrl() {
            if (deploymentUrl == null || deploymentUrl.isBlank()) return null;
            try {
                URI uri = URI.create(deploymentUrl.strip());
                String scheme = uri.getScheme();
                if (("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                        && uri.getHost() != null && uri.getUserInfo() == null) {
                    return uri.toASCIIString();
                }
            } catch (IllegalArgumentException invalidUrl) {
                return null;
            }
            return null;
        }
    }

    public record Certificate(String name, String issuer, String acquired) {}

    public record Education(String program, String school, String period, String degree, String major) {
        public String displayProgram() {
            String field = major == null ? "" : major.strip();
            String qualification = degree == null ? "" : degree.strip();
            if (field.isEmpty() && qualification.isEmpty()) return program;
            if (field.isEmpty()) return qualification;
            return qualification.isEmpty() ? field : field + " · " + qualification;
        }
    }

    public record Activity(String title, String organization, String period, String description) {}
}

