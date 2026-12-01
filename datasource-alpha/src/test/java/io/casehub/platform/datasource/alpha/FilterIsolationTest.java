package io.casehub.platform.datasource.alpha;

import io.casehub.platform.api.datasource.ClassObjectType;
import io.casehub.platform.api.datasource.FilterExpression;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FilterIsolationTest {

    @Test
    void throwingFilter_doesNotBlockOtherSubscriptions() {
        var ds = new AlphaDataSource<String>();
        var received = Collections.synchronizedList(new ArrayList<String>());

        var throwingFilter = new FilterExpression<String>("test", "throw",
                s -> { throw new RuntimeException("boom"); });
        ds.subscribe(new ClassObjectType<>(String.class), throwingFilter, received::add);

        var passingFilter = new FilterExpression<String>("test", "pass",
                s -> s.startsWith("hello"));
        ds.subscribe(new ClassObjectType<>(String.class), passingFilter, received::add);

        ds.add("hello world");

        assertThat(received).containsExactly("hello world");
    }

    @Test
    void throwingFilter_doesNotBlockNoFilterSubscribers() {
        var ds = new AlphaDataSource<String>();
        var received = Collections.synchronizedList(new ArrayList<String>());

        var throwingFilter = new FilterExpression<String>("test", "throw",
                s -> { throw new RuntimeException("boom"); });
        ds.subscribe(new ClassObjectType<>(String.class), throwingFilter, received::add);

        ds.subscribe(new ClassObjectType<>(String.class), received::add);

        ds.add("hello");

        assertThat(received).containsExactly("hello");
    }

    @Test
    void throwingFilter_doesNotBlockDirectSubscribers() {
        var ds = new AlphaDataSource<String>();
        var received = Collections.synchronizedList(new ArrayList<String>());

        var throwingFilter = new FilterExpression<String>("test", "throw",
                s -> { throw new RuntimeException("boom"); });
        ds.subscribe(new ClassObjectType<>(String.class), throwingFilter, received::add);

        ds.subscribe(received::add);

        ds.add("hello");

        assertThat(received).containsExactly("hello");
    }
}
