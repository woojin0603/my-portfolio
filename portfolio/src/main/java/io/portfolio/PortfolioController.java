package io.portfolio;

import java.io.IOException;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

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
        model.addAttribute("portfolio", store.read());
        return "portfolio";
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

