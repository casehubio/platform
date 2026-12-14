package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import io.casehub.platform.api.nlp.ConjunctionVocabulary;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@DefaultBean
@ApplicationScoped
public class EnglishConjunctionVocabulary implements ConjunctionVocabulary {

    private static final List<ConjunctionEntry> ENTRIES = List.of(
            new ConjunctionEntry("\\s+and\\s+then\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry("\\s+after\\s+that\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry(",\\s+and\\s+", CompositionMode.UNORDERED),
            new ConjunctionEntry("\\s+then\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry("\\s+and\\s+", CompositionMode.UNORDERED)
    );

    @Override
    public String language() { return "en"; }

    @Override
    public List<ConjunctionEntry> conjunctions() { return ENTRIES; }
}
