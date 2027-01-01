package rwcommander;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.arch.FeatureEncoder;
import rwcommander.arch.ModProfile;
import rwcommander.arch.UnitProfile;
import rwcommander.engine.DecisionDecoder;
import rwcommander.engine.FeasibilityGuard;
import rwcommander.engine.HysteresisLock;
import rwcommander.engine.TacticalFocus;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phase 3 probe:
 *  - Validator legality-only + FeasibilityGuard veto preservation + HysteresisLock ownership
 *  - FeatureEncoder log-relative/soft-distance normalization at extreme late-game values
 *  - Local-order odds for attack / L1 engage and journal serialization
 */
public final class Phase3Probe {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (cond) {
            passed++;
            System.out.println("  PASS " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    private static boolean near(double a, double b, double eps) {
        return Math.abs(a - b) <= eps;
    }

    private static UnitRuntimeState unit(long id, String type, float x, float y, boolean building,
                                         boolean destroyed, boolean alive, Long targetId, double price) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 1);
        WorldPosition pos = new WorldPosition(x, y, 0f);
        Map<String, Object> props = new HashMap<>();
        if (price > 0) props.put("price.credits", price);
        return new UnitRuntimeState(ref, pos, 0f, type, building ? 1000f : 500f,
                building ? 1000f : 500f, 0f, 0f, 0f, 0f, 0f, 1f, 12f,
                destroyed, true, alive, false, false, false, false, !building, !building,
                building, false, false, targetId, new HashSet<String>(),
                new ArrayList<UnitAvailableAction>(), props);
    }

    private static ObservationSnapshot snapshot() {
        ObservationSnapshot s = new ObservationSnapshot();
        s.tick = 1000;
        s.baseX = 100f;
        s.baseY = 100f;
        s.credits = 10000.0;
        s.mapWidthTiles = 500;
        s.mapHeightTiles = 500;
        s.tileWidth = 20f;
        s.tileHeight = 20f;
        s.stats = UnitStatTable.empty();
        s.tracker = new ContactTracker();
        return s;
    }

    private static void refreshStats(ObservationSnapshot s) {
        for (UnitRuntimeState u : s.own) s.stats.learn(u);
        for (UnitRuntimeState u : s.visibleEnemies) s.stats.learn(u);
        s.counters = new CounterMatrix(s.stats);
        s.tracker.update(s.visibleEnemies, s.tick, s.stats);
    }

    private static DecisionOption byId(List<DecisionOption> options, String id) {
        for (DecisionOption o : options) if (o != null && id.equals(o.id)) return o;
        return null;
    }

    private static DecisionOption option(String id, String kind, long unitId, boolean feasible) {
        DecisionOption o = new DecisionOption();
        o.id = id;
        o.kind = kind;
        o.feasible = feasible;
        o.cost = 0.0;
        if (unitId >= 0) o.unitIds.add(unitId);
        return o;
    }

    private static ObservationSnapshot featureSnap(double credits, int ownCount, int enemyCount,
                                                    ModProfile profile) {
        ObservationSnapshot s = snapshot();
        s.credits = credits;
        s.stats = UnitStatTable.empty();
        s.counters = new CounterMatrix(s.stats);
        for (int i = 0; i < ownCount; i++) {
            s.own.add(unit(1000L + i, "big_tank", 100f + (i % 10), 100f + (i / 10), false, false, true, null, 0));
        }
        for (int i = 0; i < enemyCount; i++) {
            s.visibleEnemies.add(unit(2000L + i, "big_tank", 400f + (i % 10), 400f + (i / 10),
                    false, false, true, null, 0));
        }
        s.tracker.update(s.visibleEnemies, s.tick, s.stats);
        return s;
    }

    public static void main(String[] args) throws Exception {
        CommanderConfig cfg = new CommanderConfig();
        Validator validator = new Validator(cfg);

        System.out.println("== 1. Simplified control layers ==");
        ObservationSnapshot base = snapshot();
        base.own.add(unit(1L, "probe_tank", 100f, 100f, false, false, true, null, 500));
        refreshStats(base);
        DecisionOption guarded = option(OptionGenerator.DEFEND, "ATTACK_MOVE", 1L, true);
        guarded.vetoReason = "feasibility guard: synthetic upstream veto";
        validator.validate(base, Collections.singletonList(guarded));
        check("Validator preserves an upstream FeasibilityGuard veto",
                "feasibility guard: synthetic upstream veto".equals(guarded.vetoReason));

        DecisionOption legalRepeat = option(OptionGenerator.DEFEND, "ATTACK_MOVE", 1L, true);
        for (int i = 0; i < 10; i++) validator.validate(base, Collections.singletonList(legalRepeat));
        check("Validator applies no repeat cap or cooldown to a legal DEFEND",
                legalRepeat.vetoReason == null);

        FeasibilityGuard guard = new FeasibilityGuard(cfg);
        DecisionOption badBuild = option(OptionGenerator.EXPAND, "BUILD", 1L, true);
        badBuild.targetTypeId = "probe_factory";
        FeasibilityGuard.Result gr = guard.check(base, badBuild);
        check("FeasibilityGuard still vetoes a BUILD with no live builder",
                !gr.allowed && gr.reason.contains("no live builder"));

        HysteresisLock<String> lock = new HysteresisLock<>();
        lock.choose("expand", 1.0, 0.0, 100, 0, 480, 0.1, false);
        HysteresisLock.Result<String> locked = lock.choose("attack", 0.9, 0.1, 300, 200, 480, 0.1, false);
        HysteresisLock.Result<String> freed = lock.choose("attack", 0.9, 0.1, 700, 600, 480, 0.1, false);
        check("HysteresisLock remains the single min-lock owner",
                locked.locked && "expand".equals(locked.choice)
                        && freed.switched && "attack".equals(freed.choice));

        System.out.println("== 2. Late-game feature saturation ==");
        double ref = FeatureEncoder.logSoftCap(20000.0, 20000.0);
        double mid = FeatureEncoder.logSoftCap(1_000_000.0, 20000.0);
        double high = FeatureEncoder.logSoftCap(1_000_000_000.0, 20000.0);
        check("logSoftCap reference maps to 0.5", near(ref, 0.5, 1e-9));
        check("logSoftCap strictly distinguishes 20k < 1M < 1B",
                ref < mid && mid < high && high < 1.0);
        check("logSoftCap sanitizes infinity and negative values",
                FeatureEncoder.logSoftCap(Double.POSITIVE_INFINITY, 20000.0) <= 0.999999
                        && FeatureEncoder.logSoftCap(-10.0, 20000.0) == 0.0);
        double d0 = FeatureEncoder.softDistance(0.0, 4000.0);
        double d4k = FeatureEncoder.softDistance(4000.0, 4000.0);
        double d4m = FeatureEncoder.softDistance(4_000_000.0, 4000.0);
        check("softDistance maps 0->1, reference->0.5, and never collapses to 0",
                near(d0, 1.0, 1e-9) && near(d4k, 0.5, 1e-9) && d4m > 0.0 && d4m < d4k);

        UnitStat bigTank = new UnitStat("big_tank", 20000, 1000, 10, 12, "LAND",
                true, true, true, true, 180, 1000, 80, false, "factory", "probe",
                80, 0, 0, 0, 0, 0, 0, 0);
        ModProfile bigProfile = new ModProfile(Collections.singletonList(UnitProfile.fromStat(bigTank, null)));
        FeatureEncoder encoder = new FeatureEncoder();
        float[] early = encoder.encode(featureSnap(20000, 1, 1, bigProfile), bigProfile,
                null, null, FeatureEncoder.TargetInfo.unknown());
        float[] late = encoder.encode(featureSnap(1_000_000, 50, 50, bigProfile), bigProfile,
                null, null, FeatureEncoder.TargetInfo.unknown());
        float[] extreme = encoder.encode(featureSnap(1_000_000_000, 200, 200, bigProfile), bigProfile,
                null, null, FeatureEncoder.TargetInfo.unknown());
        check("S_CREDITS stays strictly ordered at 20k/1M/1B",
                early[FeatureEncoder.S_CREDITS] < late[FeatureEncoder.S_CREDITS]
                        && late[FeatureEncoder.S_CREDITS] < extreme[FeatureEncoder.S_CREDITS]);
        check("S_OWN_UNITS no longer clamps at 40",
                early[FeatureEncoder.S_OWN_UNITS] < late[FeatureEncoder.S_OWN_UNITS]
                        && late[FeatureEncoder.S_OWN_UNITS] < extreme[FeatureEncoder.S_OWN_UNITS]);
        check("S_OWN_POWER stays strictly ordered for 20k/1M/4M",
                early[FeatureEncoder.S_OWN_POWER] < late[FeatureEncoder.S_OWN_POWER]
                        && late[FeatureEncoder.S_OWN_POWER] < extreme[FeatureEncoder.S_OWN_POWER]);
        check("S_ENEMY_POWER stays strictly ordered for 20k/1M/4M",
                early[FeatureEncoder.S_ENEMY_POWER] < late[FeatureEncoder.S_ENEMY_POWER]
                        && late[FeatureEncoder.S_ENEMY_POWER] < extreme[FeatureEncoder.S_ENEMY_POWER]);
        check("S_ENEMIES no longer clamps at 20",
                early[FeatureEncoder.S_ENEMIES] < late[FeatureEncoder.S_ENEMIES]
                        && late[FeatureEncoder.S_ENEMIES] < extreme[FeatureEncoder.S_ENEMIES]);
        check("extreme features stay finite and within 0..1",
                !FeatureEncoder.hasNaN(extreme) && all01(extreme));
        ObservationSnapshot maxSnap = featureSnap(Double.MAX_VALUE, 1, 0, bigProfile);
        float[] maxFeatures = encoder.encode(maxSnap, bigProfile, null, null,
                FeatureEncoder.TargetInfo.unknown());
        check("Double.MAX_VALUE credits stays finite/bounded",
                !FeatureEncoder.hasNaN(maxFeatures) && maxFeatures[FeatureEncoder.S_CREDITS] > 0f
                        && maxFeatures[FeatureEncoder.S_CREDITS] <= 0.999999f);

        System.out.println("== 3. Local-order odds ==");
        ObservationSnapshot local = snapshot();
        local.own.add(unit(10L, "probe_tank", 100f, 100f, false, false, true, null, 500));
        local.visibleEnemies.add(unit(20L, "probe_weak", 200f, 100f, false, false, true, null, 200));
        local.visibleEnemies.add(unit(30L, "probe_strong", 4000f, 4000f, false, false, true, null, 50000));
        refreshStats(local);
        check("setup: global attack gate would reject (own 500 < 75% of visible 50200)",
                local.ownCombatPower() < local.visibleEnemyPower() * cfg.attackPowerRatio);
        LocalOrderOdds odds = LocalOrderOdds.selectBest(local, cfg.localOrderRadiusPx,
                cfg.localEnemyClusterRadiusPx, cfg.attackPowerRatio);
        check("local order selects the weak nearby contact",
                odds != null && odds.targetEnemyId != null && odds.targetEnemyId == 20L
                        && odds.feasible && odds.localOwnUnits == 1
                        && near(odds.localOwnPower, 500.0, 1e-6)
                        && near(odds.localEnemyPower, 200.0, 1e-6)
                        && near(odds.winProbability, 500.0 / 700.0, 1e-9));

        OptionGenerator gen = new OptionGenerator(cfg);
        List<DecisionOption> options = gen.generate(local, false);
        DecisionOption attack = byId(options, OptionGenerator.ATTACK);
        check("OptionGenerator attack is feasible via local odds despite far enemy",
                attack != null && attack.feasible && attack.targetEnemyId != null
                        && attack.targetEnemyId == 20L && attack.localOrderOdds != null
                        && near(attack.localOrderOdds, 500.0 / 700.0, 1e-9)
                        && attack.localOrderTargetTypeId != null
                        && "probe_weak".equals(attack.localOrderTargetTypeId)
                        && attack.summary != null && attack.summary.contains("local-order")
                        && attack.note != null && attack.note.contains("local-order"));
        check("OptionGenerator keeps the stable attack option id", attack != null
                && OptionGenerator.ATTACK.equals(attack.id));

        Layer1Controller l1 = new Layer1Controller(cfg);
        List<DecisionOption> l1Options = l1.generate(local, false);
        DecisionOption engage = byId(l1Options, Layer1Controller.ENGAGE);
        check("Layer1 engage uses the same local-order target/odds",
                engage != null && engage.feasible && engage.targetEnemyId != null
                        && engage.targetEnemyId == 20L && engage.localOrderOdds != null
                        && near(engage.localOrderOdds, 500.0 / 700.0, 1e-9));

        // Enemy clustering: a nearby enemy buddy joins the local enemy power.
        ObservationSnapshot clustered = snapshot();
        clustered.own.add(unit(11L, "probe_tank", 100f, 100f, false, false, true, null, 300));
        clustered.visibleEnemies.add(unit(21L, "probe_weak", 200f, 100f, false, false, true, null, 200));
        clustered.visibleEnemies.add(unit(22L, "probe_buddy", 400f, 100f, false, false, true, null, 300));
        refreshStats(clustered);
        LocalOrderOdds cluster = LocalOrderOdds.selectBest(clustered, cfg.localOrderRadiusPx,
                cfg.localEnemyClusterRadiusPx, cfg.attackPowerRatio);
        check("enemy units within the cluster radius combine into local enemy power",
                cluster != null && cluster.localEnemyUnits == 2
                        && near(cluster.localEnemyPower, 500.0, 1e-6)
                        && !cluster.feasible);

        ObservationSnapshot separated = snapshot();
        separated.own.add(unit(12L, "probe_tank", 100f, 100f, false, false, true, null, 300));
        separated.visibleEnemies.add(unit(23L, "probe_weak", 200f, 100f, false, false, true, null, 200));
        separated.visibleEnemies.add(unit(24L, "probe_buddy", 1400f, 100f, false, false, true, null, 300));
        refreshStats(separated);
        LocalOrderOdds separatedOdds = LocalOrderOdds.selectBest(separated, cfg.localOrderRadiusPx,
                cfg.localEnemyClusterRadiusPx, cfg.attackPowerRatio);
        check("an enemy outside the cluster radius does not inflate local enemy power",
                separatedOdds != null && separatedOdds.localEnemyUnits == 1
                        && near(separatedOdds.localEnemyPower, 200.0, 1e-6)
                        && separatedOdds.feasible);

        // Journal exposure.
        File logDir = new File("rw-commander-mod/build/phase3-probe-logs");
        File journalFile = new File(logDir, "commander-probe.jsonl");
        if (journalFile.exists()) journalFile.delete();
        DecisionJournal journal = new DecisionJournal(logDir.getPath(), "probe");
        DecisionJournal.Outcome out = new DecisionJournal.Outcome();
        out.chosenId = OptionGenerator.ATTACK;
        out.executedId = OptionGenerator.ATTACK;
        out.mode = "architecture";
        out.authority = "architecture";
        out.authorityReason = "test";
        DecisionJournal.Outcome l1Out = new DecisionJournal.Outcome();
        l1Out.layer = DecisionJournal.LAYER_1;
        l1Out.chosenId = Layer1Controller.ENGAGE;
        l1Out.executedId = Layer1Controller.ENGAGE;
        l1Out.mode = "architecture";
        journal.append(local, options, out, l1Options, l1Out, cfg);
        String json = new String(Files.readAllBytes(journal.file().toPath()), StandardCharsets.UTF_8);
        check("journal exposes options[].localOrderOdds for attack and layer1 engage",
                json.contains("\"localOrderOdds\":0.7143")
                        && json.contains("\"localOrderTargetTypeId\":\"probe_weak\"")
                        && json.contains("\"localPowerRatio\":2.5000")
                        && json.contains("\"localOwnPower\":500.0000")
                        && json.contains("\"localEnemyPower\":200.0000")
                        && json.contains("\"localOrderUnits\":1"));

        System.out.println("== 4. HOLD reasons, no-HOLD preference, and hold-lock release ==");
        ObservationSnapshot noContact = snapshot();
        noContact.own.add(unit(40L, "probe_tank", 100f, 100f, false, false, true, null, 500));
        refreshStats(noContact);
        LocalOrderOdds noContactOdds = LocalOrderOdds.selectBest(noContact, cfg.localOrderRadiusPx,
                cfg.localEnemyClusterRadiusPx, cfg.attackPowerRatio);
        check("LocalOrderOdds returns an explicit non-null insufficient_contact result",
                noContactOdds != null && !noContactOdds.contactAvailable
                        && !noContactOdds.feasible
                        && LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT.equals(noContactOdds.status));
        List<DecisionOption> noContactOptions = gen.generate(noContact, false);
        DecisionOption noContactAttack = byId(noContactOptions, OptionGenerator.ATTACK);
        check("OptionGenerator attack exposes localOrderStatus=insufficient_contact",
                noContactAttack != null && !noContactAttack.feasible
                        && LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT.equals(noContactAttack.localOrderStatus));

        List<DecisionOption> expandOrHold = Arrays.asList(
                option(OptionGenerator.EXPAND, "BUILD", 1L, true),
                option(OptionGenerator.HOLD, "HOLD", -1L, true));
        DecisionEngine.AuthorityChoice defendHint = DecisionEngine.resolveAuthority(expandOrHold,
                OptionGenerator.DEFEND, false, DecisionJournal.LAYER_2);
        check("Layer 2 does not choose HOLD over legal EXPAND when DEFEND hint is infeasible",
                defendHint != null && OptionGenerator.EXPAND.equals(defendHint.optionId));
        DecisionEngine.AuthorityChoice holdHint = DecisionEngine.resolveAuthority(expandOrHold,
                OptionGenerator.HOLD, false, DecisionJournal.LAYER_2);
        check("Layer 2 HOLD hint is rejected while a legal non-HOLD option exists",
                holdHint != null && OptionGenerator.EXPAND.equals(holdHint.optionId));

        List<DecisionOption> scoutOrHold = Arrays.asList(
                option(Layer1Controller.SCOUT, "SCOUT", 1L, true),
                option(Layer1Controller.HOLD, "HOLD", -1L, true));
        DecisionEngine.AuthorityChoice regroupHint = DecisionEngine.resolveAuthority(scoutOrHold,
                Layer1Controller.REGROUP, false, DecisionJournal.LAYER_1);
        check("Layer 1 prefers legal SCOUT over HOLD when REGROUP hint is infeasible",
                regroupHint != null && Layer1Controller.SCOUT.equals(regroupHint.optionId));
        DecisionEngine.AuthorityChoice l1HoldHint = DecisionEngine.resolveAuthority(scoutOrHold,
                Layer1Controller.HOLD, false, DecisionJournal.LAYER_1);
        check("Layer 1 HOLD hint is rejected while a legal non-HOLD option exists",
                l1HoldHint != null && Layer1Controller.SCOUT.equals(l1HoldHint.optionId));
        DecisionEngine.AuthorityChoice onlyHold = DecisionEngine.resolveAuthority(
                Collections.singletonList(option(Layer1Controller.HOLD, "HOLD", -1L, true)),
                Layer1Controller.HOLD, false, DecisionJournal.LAYER_1);
        check("Layer 1 HOLD remains a legal fallback when it is the only legal option",
                onlyHold != null && Layer1Controller.HOLD.equals(onlyHold.optionId));

        ObservationSnapshot combatNoEnemy = snapshot();
        combatNoEnemy.own.add(unit(41L, "probe_tank", 100f, 100f, false, false, true, null, 500));
        refreshStats(combatNoEnemy);
        check("HOLD reason reports no_contact",
                HoldReason.NO_CONTACT.equals(HoldReason.classify(combatNoEnemy, expandOrHold,
                        false, "")));
        ObservationSnapshot noUnits = snapshot();
        refreshStats(noUnits);
        check("HOLD reason reports no_combat_units",
                HoldReason.NO_COMBAT_UNITS.equals(HoldReason.classify(noUnits, Collections.singletonList(
                        option(OptionGenerator.HOLD, "HOLD", -1L, true)), true, "")));

        ObservationSnapshot broken = snapshot();
        broken.credits = 0.0;
        broken.incomePerMin = 0.0;
        broken.own.add(unit(42L, "probe_tank", 100f, 100f, false, false, true, null, 500));
        refreshStats(broken);
        DecisionOption brokeExpand = option(OptionGenerator.EXPAND, "BUILD", 1L, false);
        brokeExpand.infeasibleReason = "not enough resources: credits";
        List<DecisionOption> brokeOptions = Arrays.asList(brokeExpand,
                option(OptionGenerator.HOLD, "HOLD", -1L, true));
        check("HOLD reason reports collapsed_economy",
                HoldReason.COLLAPSED_ECONOMY.equals(HoldReason.classify(broken, brokeOptions,
                        false, "")));

        ObservationSnapshot strongEnemy = snapshot();
        strongEnemy.own.add(unit(43L, "probe_tank", 100f, 100f, false, false, true, null, 500));
        strongEnemy.visibleEnemies.add(unit(44L, "probe_strong", 200f, 100f, false, false, true, null, 50000));
        refreshStats(strongEnemy);
        DecisionOption weakAttack = option(OptionGenerator.ATTACK, "ATTACK_MOVE", 1L, false);
        weakAttack.localOrderStatus = LocalOrderOdds.STATUS_INSUFFICIENT_ODDS;
        weakAttack.infeasibleReason = "local order powerRatio below attackPowerRatio";
        check("HOLD reason reports local_odds_insufficient",
                HoldReason.LOCAL_ODDS_INSUFFICIENT.equals(HoldReason.classify(strongEnemy,
                        Arrays.asList(weakAttack, option(OptionGenerator.HOLD, "HOLD", -1L, true)),
                        false, "")));
        check("HOLD reason reports veto_fallback",
                HoldReason.VETO_FALLBACK.equals(HoldReason.classify(strongEnemy, expandOrHold,
                        false, "chosen DEFEND vetoed at submit (hazard); HOLD")));

        HysteresisLock<String> releaseLock = new HysteresisLock<>();
        releaseLock.choose("hold", 1.0, 0.0, 100, 0, 480, 0.1, false);
        HysteresisLock.Result<String> released = releaseLock.choose("attack", 0.9, 0.1, 300, 200,
                480, 0.1, false, true);
        check("HysteresisLock release breaks a HOLD-equivalent lock",
                released.switched && "attack".equals(released.choice));

        CommanderConfig strictCfg = new CommanderConfig();
        strictCfg.archRandomness = 0.0;
        strictCfg.archRandomSeed = 1;
        DecisionDecoder decoder = new DecisionDecoder(strictCfg);
        String[] focuses = {TacticalFocus.TECH_UP, TacticalFocus.DEFEND_CHOKE};
        DecisionDecoder.Beat holdBeat = decoder.selectIndividual(focuses, new double[]{1000.0, 0.0},
                null, null, null, 0f, 0f, 0.0, 100, false);
        DecisionDecoder.Beat escapeBeat = decoder.selectIndividual(focuses, new double[]{0.0, 1000.0},
                null, null, null, 0f, 0f, 0.0, 200, false);
        check("DecisionDecoder releases a HOLD-equivalent focus within the min-lock",
                TacticalFocus.TECH_UP.equals(holdBeat.choice)
                        && TacticalFocus.DEFEND_CHOKE.equals(escapeBeat.choice)
                        && escapeBeat.switched && escapeBeat.note.contains("holdRelease"));

        DecisionDecoder lockDecoder = new DecisionDecoder(strictCfg);
        String[] combatFocuses = {TacticalFocus.DEFEND_CHOKE, TacticalFocus.PUSH_OBJECTIVE};
        lockDecoder.selectIndividual(combatFocuses, new double[]{1000.0, 0.0},
                null, null, null, 0f, 0f, 0.0, 100, false);
        DecisionDecoder.Beat stillLocked = lockDecoder.selectIndividual(combatFocuses,
                new double[]{0.0, 1000.0}, null, null, null, 0f, 0f, 0.0, 200, false);
        check("DecisionDecoder still locks ordinary non-HOLD focuses",
                TacticalFocus.DEFEND_CHOKE.equals(stillLocked.choice) && stillLocked.locked);

        DecisionJournal.Outcome holdOut = new DecisionJournal.Outcome();
        holdOut.chosenId = OptionGenerator.HOLD;
        holdOut.executedId = OptionGenerator.HOLD;
        holdOut.holdReason = HoldReason.NO_CONTACT;
        holdOut.localOrderStatus = LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT;
        DecisionJournal.Outcome holdL1 = new DecisionJournal.Outcome();
        holdL1.layer = DecisionJournal.LAYER_1;
        holdL1.chosenId = Layer1Controller.HOLD;
        holdL1.executedId = Layer1Controller.HOLD;
        holdL1.holdReason = HoldReason.NO_CONTACT;
        holdL1.localOrderStatus = LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT;
        File journal2 = new File(logDir, "commander-probe-hold.jsonl");
        if (journal2.exists()) journal2.delete();
        DecisionJournal journalHold = new DecisionJournal(logDir.getPath(), "probe-hold");
        journalHold.append(noContact, noContactOptions, holdOut, noContactOptions, holdL1, cfg);
        journalHold.close();
        String holdJson = new String(Files.readAllBytes(journal2.toPath()), StandardCharsets.UTF_8);
        check("journal exposes holdReason and localOrderStatus at top level and layer1",
                holdJson.contains("\"holdReason\":\"no_contact\"")
                        && holdJson.contains("\"localOrderStatus\":\"insufficient_contact\"")
                        && holdJson.contains("\"localOrderStatus\":\"insufficient_contact\""));

        MatchStats holdStats = new MatchStats("probe-hold");
        holdStats.recordHoldReason(false, HoldReason.NO_CONTACT);
        holdStats.recordHoldReason(true, HoldReason.COLLAPSED_ECONOMY);
        holdStats.recordLocalOrderStatuses(noContactOptions);
        File report = PerformanceReport.write(logDir.getPath(), "probe-hold", holdStats, noContact,
                cfg, journalHold, null, false);
        String reportText = report == null ? "" : new String(Files.readAllBytes(report.toPath()),
                StandardCharsets.UTF_8);
        check("performance report includes HOLD reasons and local-order status counts",
                reportText.contains("== HOLD reasons and local-order status ==")
                        && reportText.contains("no_contact: 1")
                        && reportText.contains("collapsed_economy: 1")
                        && reportText.contains("insufficient_contact options: 1"));

        System.out.println("== Summary ==");
        System.out.println("passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    private static boolean all01(float[] f) {
        for (float v : f) {
            if (Float.isNaN(v) || Float.isInfinite(v) || v < 0f || v > 1f) return false;
        }
        return true;
    }
}
