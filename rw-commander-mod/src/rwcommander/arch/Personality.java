package rwcommander.arch;

import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;

import java.util.Locale;

/**
 * Configurable commander personality: slight score-weight bias so matches do not feel identical.
 * Never changes legality; only reorders legal candidates. "Random" picks one concrete
 * personality at match start from rng_seed so a match is reproducible.
 */
public final class Personality {
    public static final String BALANCED = "Balanced";
    public static final String RUSHER = "Rusher";
    public static final String BOOMER = "Boomer";
    public static final String TURTLE = "Turtle";
    public static final String TECH_FOCUSED = "Tech_Focused";
    public static final String RANDOM = "Random";

    /** The five concrete personalities (Random resolves to one of these at match start). */
    public static final String[] CONCRETE_NAMES = {BALANCED, RUSHER, BOOMER, TURTLE, TECH_FOCUSED};
    public static final String[] NAMES = {BALANCED, RUSHER, BOOMER, TURTLE, TECH_FOCUSED, RANDOM};

    // Legacy aliases from the earlier build.
    public static final String AGGRESSIVE = RUSHER;
    public static final String DEFENSIVE = TURTLE;
    public static final String ECONOMIC = BOOMER;

    private final String name;
    private final double aggression;
    private final double caution;
    private final double greed;
    private final double tech;

    private Personality(String name, double aggression, double caution, double greed, double tech) {
        this.name = name;
        this.aggression = aggression;
        this.caution = caution;
        this.greed = greed;
        this.tech = tech;
    }

    public static String canonicalName(String raw) {
        if (raw == null) return BALANCED;
        String n = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        if (n.equals("rusher") || n.equals("aggressive") || n.equals("aggro")) return RUSHER;
        if (n.equals("boomer") || n.equals("economic") || n.equals("economy") || n.equals("greedy")) return BOOMER;
        if (n.equals("turtle") || n.equals("defensive") || n.equals("defender")) return TURTLE;
        if (n.equals("tech_focused") || n.equals("tech") || n.equals("techoriented")
                || n.equals("techfocus") || n.equals("technological")) return TECH_FOCUSED;
        if (n.equals("random") || n.equals("auto")) return RANDOM;
        return BALANCED;
    }

    public static boolean isRandomName(String raw) {
        return RANDOM.equals(canonicalName(raw));
    }

    /** Deterministically resolves a name; Random picks one of CONCRETE_NAMES from the seed. */
    public static Personality resolve(String raw, long seed) {
        String canonical = canonicalName(raw);
        if (RANDOM.equals(canonical)) {
            int idx = (int) Math.floorMod(seed, (long) CONCRETE_NAMES.length);
            canonical = CONCRETE_NAMES[idx];
        }
        return build(canonical);
    }

    /** Alias kept for older callers; Random resolves deterministically with seed 0. */
    public static Personality fromName(String raw) {
        return resolve(raw, 0L);
    }

    private static Personality build(String canonical) {
        if (RUSHER.equals(canonical)) return new Personality(RUSHER, 1.35, 0.80, 0.95, 0.95);
        if (BOOMER.equals(canonical)) return new Personality(BOOMER, 0.85, 0.95, 1.40, 1.05);
        if (TURTLE.equals(canonical)) return new Personality(TURTLE, 0.70, 1.45, 0.90, 0.95);
        if (TECH_FOCUSED.equals(canonical)) return new Personality(TECH_FOCUSED, 0.95, 0.95, 1.10, 1.40);
        return new Personality(BALANCED, 1.0, 1.0, 1.0, 1.0);
    }

    public String name() {
        return name;
    }

    public double aggression() {
        return aggression;
    }

    public double caution() {
        return caution;
    }

    public double greed() {
        return greed;
    }

    public double tech() {
        return tech;
    }

    /** Multiplier for a Layer 1 (Individual AI) focus. */
    public double weightForFocus(String focus) {
        if (TacticalFocus.PUSH_OBJECTIVE.equals(focus) || TacticalFocus.FLANK_HARASS.equals(focus)) {
            return aggression;
        }
        if (TacticalFocus.DEFEND_CHOKE.equals(focus) || TacticalFocus.RETREAT_AND_REGROUP.equals(focus)) {
            return caution;
        }
        if (TacticalFocus.EXPAND_ECONOMY.equals(focus)) return greed;
        if (TacticalFocus.TECH_UP.equals(focus)) return tech;
        return 1.0;
    }

    /** Multiplier for a Layer 2 (Team Strategy) directive. */
    public double weightForTeam(String directive) {
        if (TeamDirective.COORDINATE_PUSH.equals(directive)) return aggression;
        if (TeamDirective.TEAM_DEFEND.equals(directive)) return caution;
        if (TeamDirective.ECONOMIC_BOOM.equals(directive)) return greed;
        if (TeamDirective.TECH_RACE.equals(directive)) return tech;
        return 1.0;
    }

    public String summary() {
        return "personality=" + name
                + " aggression=" + String.format(Locale.ROOT, "%.2f", aggression)
                + " caution=" + String.format(Locale.ROOT, "%.2f", caution)
                + " greed=" + String.format(Locale.ROOT, "%.2f", greed)
                + " tech=" + String.format(Locale.ROOT, "%.2f", tech);
    }
}
