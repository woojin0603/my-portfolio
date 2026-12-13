package io.portfolio;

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
                          String overviewFile) {
        public Project {
            skills = skills == null ? List.of() : List.copyOf(skills);
        }

        public List<SkillLabel> skillLabels() {
            return SkillLabel.fromNames(skills);
        }

        public String githubUrl() {
            return repository != null && repository.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")
                    ? "https://github.com/" + repository : null;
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

