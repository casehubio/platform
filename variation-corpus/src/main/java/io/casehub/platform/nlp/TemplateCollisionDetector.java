package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.rule.language.api.variation.PatternElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TemplateCollisionDetector {

    private TemplateCollisionDetector() {}

    public record TemplateCollision(String collidingIntent, String collidingPattern) {}

    public static List<TemplateCollision> detect(String namespace,
                                                  String intentName,
                                                  List<PatternElement> candidate,
                                                  VariationCorpusRegistry registry) {
        List<String> candidateSkeleton = extractSkeleton(candidate);
        List<TemplateCollision> collisions = new ArrayList<>();

        registry.resolve(namespace).ifPresent(corpus ->
                scanCorpus(corpus, intentName, candidateSkeleton, collisions));

        return List.copyOf(collisions);
    }

    private static void scanCorpus(ManagedVariationCorpus corpus,
                                    String intentName,
                                    List<String> candidateSkeleton,
                                    List<TemplateCollision> collisions) {
        for (String canonical : corpus.allCanonicals()) {
            if (canonical.equals(intentName)) continue;
            for (String pattern : corpus.allTemplates(canonical)) {
                ParsedTemplate existing = TemplatePatternParser.parse(
                        canonical, pattern, Map.of());
                List<String> existingSkeleton = extractSkeleton(existing.elements());
                if (candidateSkeleton.equals(existingSkeleton)) {
                    collisions.add(new TemplateCollision(canonical, pattern));
                }
            }
        }
    }

    private static List<String> extractSkeleton(List<PatternElement> elements) {
        List<String> skeleton = new ArrayList<>();
        for (PatternElement e : elements) {
            if (e instanceof PatternElement.Literal lit) {
                skeleton.add("L:" + lit.word().toLowerCase());
            } else if (e instanceof PatternElement.Slot) {
                skeleton.add("S");
            }
        }
        return skeleton;
    }
}
