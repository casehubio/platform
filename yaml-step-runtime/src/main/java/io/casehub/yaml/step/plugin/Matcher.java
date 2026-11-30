package io.casehub.yaml.step.plugin;

import io.casehub.platform.api.handler.Handler;

@FunctionalInterface
public interface Matcher extends Handler<MatcherContext, MatchResult> {
    MatchResult apply(Object subject, Object expected);

    @Override
    default MatchResult handle(MatcherContext context) {
        return apply(context.subject(), context.expected());
    }
}
