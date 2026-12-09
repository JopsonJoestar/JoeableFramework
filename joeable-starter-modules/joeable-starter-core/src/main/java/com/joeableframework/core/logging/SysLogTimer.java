package com.joeableframework.core.logging;

import org.springframework.util.StopWatch;
import org.springframework.util.StringUtils;

public final class SysLogTimer {

    private static final ThreadLocal<StopWatch> CURRENT_STAGES = new ThreadLocal<>();
    private static final Scope NO_STAGE = () -> {};

    private SysLogTimer() {
    }

    /** Starts a named stage for the current synchronous operation log. */
    public static Scope stage(String name) {
        StopWatch stages = CURRENT_STAGES.get();
        if (stages == null || stages.isRunning() || !StringUtils.hasText(name)) {
            return NO_STAGE;
        }
        stages.start(name);
        return stages::stop;
    }

    static Scope bind(StopWatch stages) {
        StopWatch previous = CURRENT_STAGES.get();
        CURRENT_STAGES.set(stages);
        return () -> {
            if (previous == null) {
                CURRENT_STAGES.remove();
            } else {
                CURRENT_STAGES.set(previous);
            }
        };
    }

    @FunctionalInterface
    public interface Scope extends AutoCloseable {

        @Override
        void close();
    }
}
