package io.casehub.rule.language;

import io.casehub.rule.language.api.*;

import java.util.*;

/**
 * Builds a {@link Lexicon} from a {@link ModelDescriptor}.
 * <p>
 * Derives type words, property phrases and enum values mechanically
 * from the descriptor. No hand-maintained vocabulary.
 */
public final class LexiconBuilder {

    private LexiconBuilder() {}

    /**
     * Build a lexicon from the given model descriptor.
     */
    public static Lexicon build(ModelDescriptor descriptor) {
        var typeWords = new LinkedHashSet<String>();
        var propertyPhrases = new LinkedHashSet<String>();
        var enumValues = new LinkedHashSet<String>();
        var enumsByPropAndType = new LinkedHashMap<String, Set<String>>();

        for (var td : descriptor.allTypes()) {
            typeWords.add(td.word());
            typeWords.add(td.pluralWord());

            for (var pd : descriptor.propertiesOf(td.name())) {
                // Property phrase: join the split words with spaces
                String phrase = String.join(" ", pd.words());
                propertyPhrases.add(phrase);

                // Enum values
                if (pd.valueKind() == ValueKind.ENUM) {
                    var vals = new LinkedHashSet<String>();
                    for (var ev : pd.enumValues()) {
                        enumValues.add(ev.word());
                        vals.add(ev.word());
                        for (var alias : ev.aliases()) {
                            enumValues.add(alias);
                            vals.add(alias);
                        }
                    }
                    enumsByPropAndType.put(pd.javaName() + ":" + td.name(), vals);
                }
            }
        }

        return new Lexicon(typeWords, propertyPhrases, enumValues, enumsByPropAndType);
    }
}
