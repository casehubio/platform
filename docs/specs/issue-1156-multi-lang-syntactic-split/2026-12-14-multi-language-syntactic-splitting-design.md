# Multi-Language Syntactic Splitting — Design

Parent: casehubio/platform#1156
Depends on: casehubio/platform#1140 (Compositional Utterance Decomposition)
Epic: casehubio/platform#1122 (Adaptive Intent Pipeline)

## 1. Problem

The `SyntacticClauseSplitter` (introduced in #1140) uses hardcoded English conjunction
patterns ("and", "then", "after that", "and then", ", and"). For a foundation-tier
platform consumed by multiple applications and namespaces that declare their own
language via `TemplateNamespace.language()`, the conjunction vocabulary must be
extensible per language.

The LLM decomposition tier handles multi-language implicitly — the LLM understands
clause boundaries in any language. The syntactic tier is the cheap, mechanical
pre-filter. When no vocabulary exists for a language, the syntactic tier returns
empty and the utterance falls through to the LLM tier. This design adds extensibility
to the syntactic tier without affecting the LLM fallback.

**In scope:** ConjunctionVocabulary SPI, English extraction, Spanish proof-of-concept,
SyntacticClauseSplitter refactoring, tests.

**Out of scope:** DecomposingIntentNormaliser caller wiring (depends on #1140 landing),
additional languages beyond Spanish PoC, runtime vocabulary registration.

## 2. ConjunctionVocabulary SPI (platform-api)

A new interface in `io.casehub.platform.api.nlp`. Pure Java — no Quarkus, no
casehubio imports. Satisfies platform-api's zero-dependency constraint.

```java
public interface ConjunctionVocabulary {
    String language();
    List<ConjunctionEntry> conjunctions();

    record ConjunctionEntry(String pattern, CompositionMode mode) {
        public ConjunctionEntry {
            Objects.requireNonNull(pattern, "pattern");
            Objects.requireNonNull(mode, "mode");
        }
    }
}
```

### 2.1 Contract

- `language()` — a BCP-47 language tag (e.g. `"en"`, `"es"`, `"de"`). Each
  implementation declares exactly one language.
- `conjunctions()` — ordered list of conjunction entries. The splitter compiles
  each `pattern` as a case-insensitive regex. Ordering determines tie-breaking:
  when two patterns match at the same position, the one appearing earlier in the
  list (and therefore longer/more specific) wins. Implementations should list
  longer patterns first (e.g. "and then" before "and").
- `ConjunctionEntry.pattern` — a regex string matching a conjunction and its
  surrounding whitespace. Follows the conventions established in #1140: patterns
  include leading/trailing `\s+` to match at word boundaries.
- `ConjunctionEntry.mode` — `SEQUENTIAL` or `UNORDERED`, indicating the ordering
  constraint the conjunction implies.

### 2.2 Discovery

Implementations are discovered via CDI `Instance<ConjunctionVocabulary>`. The
`SyntacticClauseSplitter` iterates all discovered implementations at `@PostConstruct`
and builds an internal lookup map keyed by language tag.

If two implementations declare the same language, the CDI alternative with higher
priority wins (standard CDI semantics). The `EnglishConjunctionVocabulary` is a
`@DefaultBean`, so any application-provided English vocabulary displaces it.

## 3. EnglishConjunctionVocabulary (intent-normaliser)

Extracts the current hardcoded patterns into a `@DefaultBean` implementation.
Existing English behaviour is unchanged.

```java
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

    @Override public String language() { return "en"; }
    @Override public List<ConjunctionEntry> conjunctions() { return ENTRIES; }
}
```

## 4. SpanishConjunctionVocabulary (intent-normaliser)

Proof-of-concept for a non-English language.

```java
@ApplicationScoped
public class SpanishConjunctionVocabulary implements ConjunctionVocabulary {

    private static final List<ConjunctionEntry> ENTRIES = List.of(
            new ConjunctionEntry("\\s+y\\s+luego\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry("\\s+después\\s+de\\s+eso\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry(",\\s+y\\s+", CompositionMode.UNORDERED),
            new ConjunctionEntry("\\s+entonces\\s+", CompositionMode.SEQUENTIAL),
            new ConjunctionEntry("\\s+y\\s+", CompositionMode.UNORDERED)
    );

    @Override public String language() { return "es"; }
    @Override public List<ConjunctionEntry> conjunctions() { return ENTRIES; }
}
```

Not a `@DefaultBean` — Spanish is an additive vocabulary, not a displaceable default.

## 5. SyntacticClauseSplitter changes

### 5.1 Signature change

```
- public Optional<SplitResult> split(String text)
+ public Optional<SplitResult> split(String text, String language)
```

### 5.2 Pattern lookup

The static `PATTERNS` list is replaced by a `Map<String, List<ConjunctionPattern>>`
built at `@PostConstruct` from discovered `ConjunctionVocabulary` implementations.
Regex strings are compiled into `Pattern` objects once at startup.

```java
@ApplicationScoped
public class SyntacticClauseSplitter {

    private Map<String, List<ConjunctionPattern>> patternsByLanguage;

    @Inject
    Instance<ConjunctionVocabulary> vocabularies;

    @PostConstruct
    void init() {
        var map = new HashMap<String, List<ConjunctionPattern>>();
        for (ConjunctionVocabulary vocab : vocabularies) {
            var patterns = vocab.conjunctions().stream()
                    .map(e -> new ConjunctionPattern(
                            Pattern.compile(e.pattern(), Pattern.CASE_INSENSITIVE),
                            e.mode()))
                    .toList();
            map.put(vocab.language(), patterns);
        }
        patternsByLanguage = Map.copyOf(map);
    }

    public Optional<SplitResult> split(String text, String language) {
        if (text == null || text.isBlank()) return Optional.empty();
        List<ConjunctionPattern> patterns = patternsByLanguage.get(language);
        if (patterns == null || patterns.isEmpty()) return Optional.empty();
        // ... rest of splitting algorithm unchanged, using looked-up patterns
    }
}
```

### 5.3 Algorithm preservation

The splitting algorithm is unchanged:
- `findEarliestConjunction` — scans all patterns, returns earliest match (longest
  at same position wins)
- Mixed-mode rejection — if conjunctions imply both SEQUENTIAL and UNORDERED,
  returns empty
- Minimum clause token validation — clauses shorter than `MIN_CLAUSE_TOKENS` (2)
  cause rejection
- `SplitResult` record unchanged

### 5.4 No-vocabulary fallback

When no `ConjunctionVocabulary` is registered for the given language, `split()`
returns `Optional.empty()`. The `DecomposingIntentNormaliser` cascade (§3.2–3.3
of the #1140 spec) then falls through to the LLM decomposition tier, which
handles multi-language implicitly. This is the correct degradation path — the
syntactic tier is an optimisation, not a gate.

## 6. Caller impact

`DecomposingIntentNormaliser` currently calls `syntacticSplitter.split(text)`.
After this change it calls `syntacticSplitter.split(text, language)`, where
`language` comes from the namespace context. The exact wiring depends on how
#1140 lands — the decorator already receives the `namespace` parameter via
`resolve(text, namespace)` and can resolve the namespace's language from the
template registry.

This change is mechanical and tracked as part of #1140's landing, not this issue.

## 7. Testing

### 7.1 English regression

All existing `SyntacticClauseSplitterTest` cases pass with `"en"` as the language
parameter. No behavioural change for English.

### 7.2 Spanish tests

New tests mirroring the English suite:
- Splits on "y" (UNORDERED)
- Splits on "entonces" (SEQUENTIAL)
- Splits on "y luego" (SEQUENTIAL)
- Splits on "después de eso" (SEQUENTIAL)
- Splits on ", y" (UNORDERED)
- Mixed mode rejection (e.g. "transfiere fondos entonces paga factura y cierra puerta")
- Three-clause split

### 7.3 No-vocabulary language

Test that `split("some text", "zz")` returns `Optional.empty()` when no vocabulary
is registered for language `"zz"`.

### 7.4 Vocabulary discovery

Test that the splitter correctly discovers and indexes multiple `ConjunctionVocabulary`
implementations. Can be a unit test with manually constructed vocabularies (no CDI
needed — pass patterns directly or use a test constructor).

## References

- `platform-api/src/main/java/io/casehub/platform/api/nlp/IntentNormaliser.java` — SPI pattern precedent
- `platform-api/src/main/java/io/casehub/platform/api/nlp/CompositionMode.java` — SEQUENTIAL/UNORDERED enum
- `template-registry-api/src/main/java/io/casehub/template/registry/TemplateNamespace.java:9` — `language` field
- #1140 design spec §4 — SyntacticClauseSplitter original design
- commit `ad0a0fd18` — SyntacticClauseSplitter implementation (on #1140 branch)
- CLAUDE.md — platform-api zero-dependency constraint
