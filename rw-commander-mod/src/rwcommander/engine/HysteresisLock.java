package rwcommander.engine;

/** Keeps the current decision for a minimum time unless a candidate beats it by a margin or an emergency fires. */
public final class HysteresisLock<T> {
    public static final class Result<T> {
        public final T choice;
        public final boolean switched;
        public final boolean locked;
        public final long heldTicks;
        public final long heldMillis;

        Result(T choice, boolean switched, boolean locked, long heldTicks, long heldMillis) {
            this.choice = choice;
            this.switched = switched;
            this.locked = locked;
            this.heldTicks = heldTicks;
            this.heldMillis = heldMillis;
        }
    }

    private T current;
    private long sinceTick = Long.MIN_VALUE;
    private long sinceMillis = 0L;

    public T current() {
        return current;
    }

    public long heldTicks(long tick) {
        if (sinceTick == Long.MIN_VALUE || tick < sinceTick) return 0L;
        return tick - sinceTick;
    }

    public long heldMillis(long millis) {
        return Math.max(0L, millis - sinceMillis);
    }

    public void reset() {
        current = null;
        sinceTick = Long.MIN_VALUE;
        sinceMillis = 0L;
    }

    /**
     * @param candidate      the newly preferred choice
     * @param candidateScore score of the candidate
     * @param incumbentScore score of the current choice under the same scoring
     * @param nowTick        game tick (or any monotonic tick)
     * @param nowMillis      wall clock for diagnostics
     * @param minLockTicks   minimum time to keep the current choice
     * @param margin         candidate must beat incumbent by this margin after the lock
     * @param emergency      bypasses the lock entirely
     */
    public Result<T> choose(T candidate, double candidateScore, double incumbentScore, long nowTick,
                              long nowMillis, long minLockTicks, double margin, boolean emergency) {
        return choose(candidate, candidateScore, incumbentScore, nowTick, nowMillis,
                minLockTicks, margin, emergency, false);
    }

    /**
     * @param release breaks a HOLD-equivalent lock when the new situation offers a real action.
     *                It never pins the commander to a no-action choice.
     */
    public Result<T> choose(T candidate, double candidateScore, double incumbentScore, long nowTick,
                              long nowMillis, long minLockTicks, double margin, boolean emergency,
                              boolean release) {
        if (current == null) {
            current = candidate;
            sinceTick = nowTick;
            sinceMillis = nowMillis;
            return new Result<>(current, true, false, 0L, 0L);
        }
        if (candidate == null || candidate.equals(current)) {
            return new Result<>(current, false, false, heldTicks(nowTick), heldMillis(nowMillis));
        }
        long held = heldTicks(nowTick);
        if (emergency || release) {
            current = candidate;
            sinceTick = nowTick;
            sinceMillis = nowMillis;
            return new Result<>(current, true, false, held, heldMillis(nowMillis));
        }
        if (held < minLockTicks) {
            return new Result<>(current, false, true, held, heldMillis(nowMillis));
        }
        if (candidateScore >= incumbentScore + margin) {
            long heldMs = heldMillis(nowMillis);
            current = candidate;
            sinceTick = nowTick;
            sinceMillis = nowMillis;
            return new Result<>(current, true, false, held, heldMs);
        }
        return new Result<>(current, false, false, held, heldMillis(nowMillis));
    }
}
