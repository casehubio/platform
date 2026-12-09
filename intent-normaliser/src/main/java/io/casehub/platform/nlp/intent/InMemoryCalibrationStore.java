package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CalibrationState;
import io.casehub.platform.api.nlp.CalibrationStore;
import io.casehub.platform.api.nlp.ConfidenceScore.ConfidenceBand;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@ApplicationScoped
public class InMemoryCalibrationStore implements CalibrationStore {

    private static final double DEFAULT_AUTO = 0.95;
    private static final double DEFAULT_CONFIRM = 0.80;
    private static final double IMPLIED_AUTO_PRECISION = 0.95;
    private static final double IMPLIED_CONFIRM_PRECISION = 0.80;
    private static final int MIN_SAMPLES = 10;
    private static final double ADJUSTMENT_STEP = 0.02;
    private static final double MAX_THRESHOLD = 0.99;

    private final ConcurrentHashMap<String, BandCounters> counters = new ConcurrentHashMap<>();

    @Override
    public void recordOutcome(String namespace, ConfidenceBand band, boolean correct) {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(band, "band");

        if (band == ConfidenceBand.ESCALATE) {
            return;
        }

        BandCounters bc = counters.computeIfAbsent(namespace, k -> new BandCounters());
        if (correct) {
            bc.correct(band).incrementAndGet();
        } else {
            bc.incorrect(band).incrementAndGet();
        }
    }

    @Override
    public CalibrationState current(String namespace) {
        Objects.requireNonNull(namespace, "namespace");

        BandCounters bc = counters.get(namespace);
        if (bc == null) {
            return CalibrationState.defaults();
        }

        double autoThreshold = adjustThreshold(
                DEFAULT_AUTO, IMPLIED_AUTO_PRECISION,
                bc.correct(ConfidenceBand.AUTO_EXECUTE).get(),
                bc.incorrect(ConfidenceBand.AUTO_EXECUTE).get());

        double confirmThreshold = adjustThreshold(
                DEFAULT_CONFIRM, IMPLIED_CONFIRM_PRECISION,
                bc.correct(ConfidenceBand.CONFIRM).get(),
                bc.incorrect(ConfidenceBand.CONFIRM).get());

        if (autoThreshold < confirmThreshold) {
            autoThreshold = confirmThreshold;
        }

        return new CalibrationState(autoThreshold, confirmThreshold);
    }

    private static double adjustThreshold(double defaultThreshold, double impliedPrecision,
                                          long correct, long incorrect) {
        long total = correct + incorrect;
        if (total < MIN_SAMPLES) {
            return defaultThreshold;
        }

        double observedPrecision = (double) correct / total;
        if (observedPrecision >= impliedPrecision) {
            return defaultThreshold;
        }

        double gap = impliedPrecision - observedPrecision;
        double steps = Math.ceil(gap / ADJUSTMENT_STEP);
        double adjusted = defaultThreshold + steps * ADJUSTMENT_STEP;
        return Math.min(adjusted, MAX_THRESHOLD);
    }

    private static class BandCounters {
        private final AtomicLong autoCorrect = new AtomicLong();
        private final AtomicLong autoIncorrect = new AtomicLong();
        private final AtomicLong confirmCorrect = new AtomicLong();
        private final AtomicLong confirmIncorrect = new AtomicLong();

        AtomicLong correct(ConfidenceBand band) {
            return band == ConfidenceBand.AUTO_EXECUTE ? autoCorrect : confirmCorrect;
        }

        AtomicLong incorrect(ConfidenceBand band) {
            return band == ConfidenceBand.AUTO_EXECUTE ? autoIncorrect : confirmIncorrect;
        }
    }
}
