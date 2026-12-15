package io.portfolio;

import java.io.IOException;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
class PortfolioController {
    private final PortfolioStore store;
    private final PortfolioPdf pdf;

    PortfolioController(PortfolioStore store, PortfolioPdf pdf) {
        this.store = store;
        this.pdf = pdf;
    }

    @GetMapping("/")
    String home(Model model) throws IOException {
        model.addAttribute("section", "");
        model.addAttribute("showProjects", true);
        model.addAttribute("portfolio", store.read());
        return "portfolio";
    }

    @GetMapping("/{section:projects|certificates|experience|education|activities}")
    String details(@PathVariable("section") String section, Model model) throws IOException {
        model.addAttribute("section", section);
        model.addAttribute("showProjects", "projects".equals(section));
        model.addAttribute("portfolio", store.read());
        return "portfolio";
    }

    @GetMapping("/projects/{number}")
    String project(@PathVariable("number") int number, Model model) throws IOException {
        Portfolio portfolio = store.read();
        if (number < 1 || number > portfolio.projects().size()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
        model.addAttribute("portfolio", portfolio);
        var project = portfolio.projects().get(number - 1);
        model.addAttribute("project", project);
        model.addAttribute("overview", PortfolioUploads.overview(project.overviewFile()));
        return "project-detail";
    }

    @GetMapping(path = "/portfolio.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    ResponseEntity<byte[]> downloadPdf() throws IOException {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("portfolio.pdf").build().toString())
                .body(pdf.create(store.read()));
    }
}

