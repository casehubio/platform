package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.GuardVocabulary;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@DefaultBean
@ApplicationScoped
public class EnglishGuardVocabulary implements GuardVocabulary {

    private static final List<GuardPattern> PATTERNS = List.of(
            new GuardPattern("\\s+provided\\s+that\\s+"),
            new GuardPattern("\\s+only\\s+when\\s+"),
            new GuardPattern("\\s+if\\s+")
    );

    @Override
    public String language() { return "en"; }

    @Override
    public List<GuardPattern> guardPatterns() { return PATTERNS; }
}
