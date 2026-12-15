package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import io.casehub.platform.api.nlp.ConjunctionVocabulary;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class SpanishConjunctionVocabulary implements ConjunctionVocabulary {

    private static final List<ConjunctionEntry> ENTRIES = List.of(
            new ConjunctionEntry("\\s+y\\s+luego\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry("\\s+después\\s+de\\s+eso\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry(",\\s+y\\s+", CompositionMode.UNORDERED),
            new ConjunctionEntry("\\s+entonces\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry("\\s+y\\s+", CompositionMode.UNORDERED)
    );

    @Override
    public String language() { return "es"; }

    @Override
    public List<ConjunctionEntry> conjunctions() { return ENTRIES; }
}
