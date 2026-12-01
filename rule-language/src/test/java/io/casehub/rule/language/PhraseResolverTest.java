package io.casehub.rule.language;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PhraseResolverTest {

    static ModelDescriptor billing;
    static Lexicon lexicon;
    static TypeDescriptor customer;

    @BeforeAll
    static void buildModel() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(billing);
        customer = billing.type("Customer");
    }

    @Nested
    class CountThingsWithoutNumber {

        @Test
        void resolvesPlainPluralAsThingIntro() {
            var results = PhraseResolver.resolve(
                    List.of("invoices"), "count-things", customer, billing, lexicon);
            assertFalse(results.isEmpty(), "Should resolve 'invoices' without a leading number");
            assertInstanceOf(ResolvedPhrase.ThingIntro.class, results.get(0));
            var ti = (ResolvedPhrase.ThingIntro) results.get(0);
            assertEquals("Invoice", ti.type().name());
            assertNull(ti.stateWord());
        }

        @Test
        void resolvesStateWordPluralAsThingIntro() {
            var results = PhraseResolver.resolve(
                    List.of("overdue", "invoices"), "count-things", customer, billing, lexicon);
            assertFalse(results.isEmpty(), "Should resolve 'overdue invoices' without a leading number");
            assertInstanceOf(ResolvedPhrase.ThingIntro.class, results.get(0));
            var ti = (ResolvedPhrase.ThingIntro) results.get(0);
            assertEquals("Invoice", ti.type().name());
            assertEquals("overdue", ti.stateWord());
        }

        @Test
        void countThingsWithNumberStillProducesCountThings() {
            var results = PhraseResolver.resolve(
                    List.of("3", "overdue", "invoices"), "count-things", customer, billing, lexicon);
            assertFalse(results.isEmpty());
            assertInstanceOf(ResolvedPhrase.CountThings.class, results.get(0));
            var ct = (ResolvedPhrase.CountThings) results.get(0);
            assertEquals(3, ct.count());
            assertEquals("Invoice", ct.type().name());
        }
    }
}
