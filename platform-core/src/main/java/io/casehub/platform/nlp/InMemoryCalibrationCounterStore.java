package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.CalibrationCounterStore;
import io.casehub.platform.api.nlp.CalibrationCounters;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

public class InMemoryCalibrationCounterStore implements CalibrationCounterStore {

    private final ConcurrentHashMap<String, CalibrationCounters> store = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CalibrationCounters> principalStore = new ConcurrentHashMap<>();


    @Override
    public void save(String namespace, CalibrationCounters counters) {
        store.put(namespace, counters);
    }

    @Override
    public Optional<CalibrationCounters> load(String namespace) {
        return Optional.ofNullable(store.get(namespace));
    }

    @Override
    public Map<String, CalibrationCounters> loadAll() {
        return Map.copyOf(store);
    }

    @Override
    public void compute(String namespace, UnaryOperator<CalibrationCounters> updater) {
        store.compute(namespace, (k, v) -> updater.apply(v != null ? v : CalibrationCounters.empty()));
    }

    @Override
    public void save(String namespace, String principalId, CalibrationCounters counters) {
        principalStore.put(namespace + "/" + principalId, counters);
    }

    @Override
    public Optional<CalibrationCounters> load(String namespace, String principalId) {
        return Optional.ofNullable(principalStore.get(namespace + "/" + principalId));
    }

    @Override
    public void compute(String namespace, String principalId, UnaryOperator<CalibrationCounters> updater) {
        String key = namespace + "/" + principalId;
        principalStore.compute(key, (k, v) -> updater.apply(v != null ? v : CalibrationCounters.empty()));
    }


}
