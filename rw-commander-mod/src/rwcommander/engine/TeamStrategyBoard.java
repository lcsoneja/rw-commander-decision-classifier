package rwcommander.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * In-process team-layer coordination board shared by allied commander instances.
 *
 * <p>Allies sharing the same ally group publish their Layer 2 {@link TeamDirective}. The
 * lowest team id among fresh publishers is the leader; every ally resolves to that
 * leader's directive so a 2v2 or larger team shares one Team-Layer strategy instead of
 * pulling in different directions. If the leader stops publishing (defeated or silent)
 * its directive expires and the next lowest fresh team takes over.</p>
 *
 * <p>The board also records short-lived expansion claims so two allies do not both send
 * builders to the same resource pool. No mod names, unit names, factions, or currency
 * strings are involved: coordination uses only team ids, directive constants, and
 * world coordinates.</p>
 */
public final class TeamStrategyBoard {
    /** How long a published directive stays valid (ticks). */
    public static final int DEFAULT_TTL_TICKS = 1440;
    /** How long an expansion claim reserves a resource pool (ticks). */
    public static final int DEFAULT_CLAIM_TTL_TICKS = 3600;
    /** World-space radius within which two claims are treated as the same resource pool. */
    public static final float DEFAULT_CLAIM_RADIUS = 180.0f;

    /** Result of resolving the effective directive for one team. */
    public static final class SharedDirective {
        public final TeamDirective directive;
        public final int leaderTeam;
        public final boolean fromAlly;
        public final long ageTicks;

        SharedDirective(TeamDirective directive, int leaderTeam, boolean fromAlly, long ageTicks) {
            this.directive = directive;
            this.leaderTeam = leaderTeam;
            this.fromAlly = fromAlly;
            this.ageTicks = ageTicks;
        }
    }

    /** One ally's temporary expansion claim. */
    public static final class Claim {
        public final int team;
        public final float x;
        public final float y;
        public final String optionId;
        public final long tick;

        Claim(int team, float x, float y, String optionId, long tick) {
            this.team = team;
            this.x = x;
            this.y = y;
            this.optionId = optionId == null ? "" : optionId;
            this.tick = tick;
        }
    }

    private static final class DirectiveEntry {
        TeamDirective directive;
        long tick;
    }

    private static final class ClaimEntry {
        int allyGroup;
        int team;
        float x;
        float y;
        String optionId;
        long tick;
    }

    private final Object lock = new Object();
    private final Map<String, DirectiveEntry> directives = new LinkedHashMap<>();
    private final List<ClaimEntry> claims = new ArrayList<>();
    private final int ttlTicks;
    private final int claimTtlTicks;
    private final float claimRadius;
    private final boolean sharingEnabled;

    public TeamStrategyBoard() {
        this(DEFAULT_TTL_TICKS, DEFAULT_CLAIM_TTL_TICKS, DEFAULT_CLAIM_RADIUS, true);
    }

    public TeamStrategyBoard(int ttlTicks, int claimTtlTicks, float claimRadius, boolean sharingEnabled) {
        this.ttlTicks = Math.max(1, ttlTicks);
        this.claimTtlTicks = Math.max(1, claimTtlTicks);
        this.claimRadius = claimRadius > 0f && !Float.isInfinite(claimRadius) && !Float.isNaN(claimRadius)
                ? claimRadius : DEFAULT_CLAIM_RADIUS;
        this.sharingEnabled = sharingEnabled;
    }

    public boolean sharingEnabled() {
        return sharingEnabled;
    }

    public int ttlTicks() {
        return ttlTicks;
    }

    public int claimTtlTicks() {
        return claimTtlTicks;
    }

    private static String key(int allyGroup, int team) {
        return allyGroup + ":" + team;
    }

    private static boolean isFresh(long publishedTick, long nowTick, int ttl) {
        if (publishedTick > nowTick + 60) return false; // stale entry from before a match restart
        return nowTick - publishedTick <= ttl;
    }

    /** Publishes this team's Layer 2 directive for its ally group. */
    public void publish(int allyGroup, int team, TeamDirective directive, long tick) {
        if (directive == null) return;
        synchronized (lock) {
            pruneDirectives(allyGroup, tick);
            DirectiveEntry e = new DirectiveEntry();
            e.directive = directive;
            e.tick = tick;
            directives.put(key(allyGroup, team), e);
        }
    }

    /**
     * Resolves the shared Team-Layer directive for a team. When sharing is disabled or no
     * fresh ally has published, returns the local fallback (fromAlly=false).
     */
    public SharedDirective resolve(int allyGroup, int team, long tick, TeamDirective localFallback) {
        TeamDirective fallback = localFallback == null
                ? TeamDirective.none(tick, ArchitectureMode.SKIPPED) : localFallback;
        if (!sharingEnabled) {
            return new SharedDirective(fallback, team, false, 0L);
        }
        synchronized (lock) {
            pruneDirectives(allyGroup, tick);
            DirectiveEntry best = null;
            int leader = Integer.MAX_VALUE;
            for (Map.Entry<String, DirectiveEntry> en : directives.entrySet()) {
                String[] parts = en.getKey().split(":", 2);
                if (parts.length != 2) continue;
                int group;
                int t;
                try {
                    group = Integer.parseInt(parts[0]);
                    t = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ex) {
                    continue;
                }
                if (group != allyGroup) continue;
                DirectiveEntry de = en.getValue();
                if (de == null || de.directive == null) continue;
                if (!isFresh(de.tick, tick, ttlTicks)) continue;
                if (t < leader) {
                    leader = t;
                    best = de;
                }
            }
            if (best == null) {
                return new SharedDirective(fallback, team, false, 0L);
            }
            return new SharedDirective(best.directive, leader, leader != team,
                    Math.max(0L, tick - best.tick));
        }
    }

    /**
     * Records this team's intent to expand at a world position. If an ally already holds a
     * fresh claim at that spot, the ally's claim is returned unchanged (first claim wins).
     */
    public Claim claimExpansion(int allyGroup, int team, float x, float y, String optionId, long tick) {
        synchronized (lock) {
            pruneClaims(tick);
            ClaimEntry existing = findClaim(allyGroup, x, y, tick, team);
            if (existing != null && existing.team != team) {
                return new Claim(existing.team, existing.x, existing.y, existing.optionId, existing.tick);
            }
            if (existing != null) {
                existing.x = x;
                existing.y = y;
                existing.optionId = optionId == null ? "" : optionId;
                existing.tick = tick;
                return new Claim(existing.team, existing.x, existing.y, existing.optionId, existing.tick);
            }
            ClaimEntry c = new ClaimEntry();
            c.allyGroup = allyGroup;
            c.team = team;
            c.x = x;
            c.y = y;
            c.optionId = optionId == null ? "" : optionId;
            c.tick = tick;
            claims.add(c);
            return new Claim(c.team, c.x, c.y, c.optionId, c.tick);
        }
    }

    /**
     * Returns a fresh expansion claim held by another team in the same ally group near the
     * position, or null when the spot is free (or only claimed by {@code team} itself).
     */
    public Claim claimByOther(int allyGroup, int team, float x, float y, long tick) {
        synchronized (lock) {
            pruneClaims(tick);
            ClaimEntry best = null;
            double bestDist = Double.MAX_VALUE;
            for (ClaimEntry e : claims) {
                if (e.allyGroup != allyGroup || e.team == team) continue;
                if (e.tick > tick + 60 || tick - e.tick > claimTtlTicks) continue;
                double dx = e.x - x;
                double dy = e.y - y;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d <= claimRadius && d < bestDist) {
                    best = e;
                    bestDist = d;
                }
            }
            return best == null ? null : new Claim(best.team, best.x, best.y, best.optionId, best.tick);
        }
    }

    /** All fresh claims for an ally group (for logs/tests). */
    public List<Claim> claims(int allyGroup, long tick) {
        synchronized (lock) {
            pruneClaims(tick);
            List<Claim> out = new ArrayList<>();
            for (ClaimEntry e : claims) {
                if (e.allyGroup == allyGroup) out.add(new Claim(e.team, e.x, e.y, e.optionId, e.tick));
            }
            return out;
        }
    }

    /** Number of teams with a fresh published directive in this ally group. */
    public int activeTeams(int allyGroup, long tick) {
        synchronized (lock) {
            pruneDirectives(allyGroup, tick);
            int n = 0;
            for (Map.Entry<String, DirectiveEntry> en : directives.entrySet()) {
                if (!en.getKey().startsWith(allyGroup + ":")) continue;
                DirectiveEntry de = en.getValue();
                if (de != null && de.directive != null && isFresh(de.tick, tick, ttlTicks)) n++;
            }
            return n;
        }
    }

    /** Lowest fresh team id in the ally group, or -1 when no fresh directive exists. */
    public int leaderTeam(int allyGroup, long tick) {
        synchronized (lock) {
            pruneDirectives(allyGroup, tick);
            int leader = -1;
            for (Map.Entry<String, DirectiveEntry> en : directives.entrySet()) {
                String[] parts = en.getKey().split(":", 2);
                if (parts.length != 2) continue;
                int group;
                int t;
                try {
                    group = Integer.parseInt(parts[0]);
                    t = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ex) {
                    continue;
                }
                if (group != allyGroup) continue;
                DirectiveEntry de = en.getValue();
                if (de == null || de.directive == null) continue;
                if (!isFresh(de.tick, tick, ttlTicks)) continue;
                if (leader < 0 || t < leader) leader = t;
            }
            return leader;
        }
    }

    public String summary(int allyGroup, int team, long tick) {
        synchronized (lock) {
            pruneDirectives(allyGroup, tick);
            pruneClaims(tick);
            int teams = 0;
            int leader = -1;
            for (Map.Entry<String, DirectiveEntry> en : directives.entrySet()) {
                String[] parts = en.getKey().split(":", 2);
                if (parts.length != 2) continue;
                int group;
                int t;
                try {
                    group = Integer.parseInt(parts[0]);
                    t = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ex) {
                    continue;
                }
                if (group != allyGroup) continue;
                DirectiveEntry de = en.getValue();
                if (de == null || de.directive == null || !isFresh(de.tick, tick, ttlTicks)) continue;
                teams++;
                if (leader < 0 || t < leader) leader = t;
            }
            int groupClaims = 0;
            for (ClaimEntry e : claims) {
                if (e.allyGroup == allyGroup) groupClaims++;
            }
            String directive = "none";
            if (leader >= 0) {
                DirectiveEntry de = directives.get(key(allyGroup, leader));
                if (de != null && de.directive != null) directive = de.directive.directive;
            }
            return String.format(Locale.ROOT,
                    "share=%s team=%d leader=%s teams=%d directive=%s claims=%d ttl=%d",
                    sharingEnabled, team, leader < 0 ? "none" : "T" + leader, teams, directive,
                    groupClaims, ttlTicks);
        }
    }

    public void reset() {
        synchronized (lock) {
            directives.clear();
            claims.clear();
        }
    }

    public void resetGroup(int allyGroup) {
        synchronized (lock) {
            String prefix = allyGroup + ":";
            List<String> toRemove = new ArrayList<>();
            for (String k : directives.keySet()) {
                if (k.startsWith(prefix)) toRemove.add(k);
            }
            for (String k : toRemove) directives.remove(k);
            for (int i = claims.size() - 1; i >= 0; i--) {
                if (claims.get(i).allyGroup == allyGroup) claims.remove(i);
            }
        }
    }

    private void pruneDirectives(int allyGroup, long tick) {
        List<String> stale = new ArrayList<>();
        for (Map.Entry<String, DirectiveEntry> en : directives.entrySet()) {
            String[] parts = en.getKey().split(":", 2);
            if (parts.length != 2) {
                stale.add(en.getKey());
                continue;
            }
            int group;
            try {
                group = Integer.parseInt(parts[0]);
            } catch (NumberFormatException ex) {
                stale.add(en.getKey());
                continue;
            }
            if (group != allyGroup) continue;
            DirectiveEntry de = en.getValue();
            if (de == null || de.directive == null || !isFresh(de.tick, tick, ttlTicks)) {
                stale.add(en.getKey());
            }
        }
        for (String k : stale) directives.remove(k);
    }

    private void pruneClaims(long tick) {
        for (int i = claims.size() - 1; i >= 0; i--) {
            ClaimEntry e = claims.get(i);
            if (e == null || e.tick > tick + 60 || tick - e.tick > claimTtlTicks) claims.remove(i);
        }
    }

    private ClaimEntry findClaim(int allyGroup, float x, float y, long tick, int requestingTeam) {
        ClaimEntry best = null;
        double bestDist = Double.MAX_VALUE;
        for (ClaimEntry e : claims) {
            if (e.allyGroup != allyGroup) continue;
            if (e.tick > tick + 60 || tick - e.tick > claimTtlTicks) continue;
            double dx = e.x - x;
            double dy = e.y - y;
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d <= claimRadius && d < bestDist) {
                best = e;
                bestDist = d;
            }
        }
        return best;
    }
}
