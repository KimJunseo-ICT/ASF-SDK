package com.minecrafteft.profile;

/**
 * Character level from cumulative experience (shared by server and client). Test values for now: every level takes
 * {@link #STEP} experience and a kill gives {@link #KILL}. Level 1 starts at 0; level L starts at (L-1)*STEP.
 */
public final class PlayerLevel {
    public static final long STEP=10_000,KILL=100;
    private PlayerLevel() { }
    /** Cumulative experience at which {@code level} begins. */
    public static long start(int level) { return (long)(Math.max(1,level)-1)*STEP; }
    /** Cumulative experience needed to reach the level after {@code level}. */
    public static long next(int level) { return start(level)+STEP; }
    public static int of(long experience) { return (int)Math.min(Integer.MAX_VALUE,Math.max(0,experience)/STEP+1); }
    /**
     * Keeps a stored level and experience consistent: a level set without experience (older saves, creative buttons)
     * starts at the beginning of that level; experience past the level raises it. Returns {level, experience}.
     */
    public static long[] settle(int level,long experience) {
        level=Math.max(1,level);experience=Math.max(0,experience);
        if(experience<start(level)) experience=start(level);
        else if(experience>=next(level)) level=of(experience);
        return new long[]{level,experience};
    }
}
