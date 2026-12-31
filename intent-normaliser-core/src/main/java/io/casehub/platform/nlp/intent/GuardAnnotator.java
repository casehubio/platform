package io.casehub.platform.nlp.intent;

@FunctionalInterface
public interface GuardAnnotator {

    Guard annotate(String clauseText, int clauseIndex);

    static GuardAnnotator none() {
        return (text, index) -> null;
    }
}
