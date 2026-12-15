package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;

/** CDI event fired when a new atomic intent is registered. */
public record IntentRegisteredEvent(AtomicIntent intent) {}
