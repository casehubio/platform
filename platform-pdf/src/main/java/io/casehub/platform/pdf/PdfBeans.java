package io.casehub.platform.pdf;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class PdfBeans {

    @Produces
    @ApplicationScoped
    OpenHtmlToPdfGenerator openHtmlToPdfGenerator() {
        return new OpenHtmlToPdfGenerator();
    }
}
