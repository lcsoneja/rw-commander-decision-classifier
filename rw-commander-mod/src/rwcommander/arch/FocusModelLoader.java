package rwcommander.arch;

import io.github.rwx.mod.api.Api;
import io.github.rwx.mod.api.ResourceStream;

import java.io.File;
import java.nio.file.Files;

/**
 * Loads the two small local ONNX focus models (Layer 2 Team Strategy, Layer 1 Individual AI)
 * from an external folder or from the mod's bundled assets. Missing/corrupt models are reported
 * as errors; the controllers then use deterministic rules fallback.
 */
public final class FocusModelLoader {
    public static final String TEAM_FILE = "team_strategy.onnx";
    public static final String INDIVIDUAL_FILE = "individual_tactic.onnx";
    public static final String LEGACY_TEAM_FILE = "layer1_team_focus.onnx";
    public static final String LEGACY_INDIVIDUAL_FILE = "layer2_individual_focus.onnx";
    public static final String ASSET_TEAM = "assets/models/" + TEAM_FILE;
    public static final String ASSET_INDIVIDUAL = "assets/models/" + INDIVIDUAL_FILE;
    public static final String LEGACY_ASSET_TEAM = "assets/models/" + LEGACY_TEAM_FILE;
    public static final String LEGACY_ASSET_INDIVIDUAL = "assets/models/" + LEGACY_INDIVIDUAL_FILE;

    private FocusModelLoader() {
    }

    public static final class Loaded implements AutoCloseable {
        public final FocusModel team;
        public final FocusModel individual;
        public final String source;
        public final String error;

        Loaded(FocusModel team, FocusModel individual, String source, String error) {
            this.team = team;
            this.individual = individual;
            this.source = source == null ? "" : source;
            this.error = error == null ? "" : error;
        }

        public boolean ready() {
            return team != null && individual != null;
        }

        @Override
        public void close() {
            if (team != null) team.close();
            if (individual != null) individual.close();
        }
    }

    public static Loaded load(Api api, String externalDir, String launchDir) {
        try {
            File dir = null;
            if (externalDir != null && !externalDir.trim().isEmpty()) {
                dir = new File(externalDir.trim());
            } else if (launchDir != null && !launchDir.isEmpty()) {
                File candidate = new File(launchDir, "rw-commander-model");
                if (candidate.isDirectory()) dir = candidate;
            }
            if (dir != null && dir.isDirectory()) {
                File team = firstFile(dir, TEAM_FILE, LEGACY_TEAM_FILE);
                File individual = firstFile(dir, INDIVIDUAL_FILE, LEGACY_INDIVIDUAL_FILE);
                if (team != null && individual != null) {
                    FocusModel tm = FocusModel.load(Files.readAllBytes(team.toPath()));
                    try {
                        FocusModel im = FocusModel.load(Files.readAllBytes(individual.toPath()));
                        return new Loaded(tm, im, "external:" + dir.getAbsolutePath(), "");
                    } catch (Throwable t) {
                        tm.close();
                        throw t;
                    }
                }
            }
            if (api != null) {
                byte[] teamBytes = readAsset(api, ASSET_TEAM, LEGACY_ASSET_TEAM);
                byte[] indBytes = readAsset(api, ASSET_INDIVIDUAL, LEGACY_ASSET_INDIVIDUAL);
                if (teamBytes == null || indBytes == null) {
                    return new Loaded(null, null, "unavailable",
                            "bundled ONNX asset missing (expected " + ASSET_TEAM + " and " + ASSET_INDIVIDUAL + ")");
                }
                FocusModel tm = FocusModel.load(teamBytes);
                try {
                    FocusModel im = FocusModel.load(indBytes);
                    return new Loaded(tm, im, "bundled-asset:" + ASSET_TEAM + "," + ASSET_INDIVIDUAL, "");
                } catch (Throwable t) {
                    tm.close();
                    throw t;
                }
            }
            return new Loaded(null, null, "none", "no focus model folder or bundled assets available");
        } catch (Throwable t) {
            return new Loaded(null, null, "unavailable", String.valueOf(t));
        }
    }

    private static File firstFile(File dir, String primary, String legacy) {
        File f = new File(dir, primary);
        if (f.isFile()) return f;
        File l = new File(dir, legacy);
        return l.isFile() ? l : null;
    }

    private static byte[] readAsset(Api api, String primary, String legacy) {
        for (String path : new String[]{primary, legacy}) {
            try (ResourceStream rs = api.getAssets().open(path)) {
                byte[] b = rs.readBytes();
                if (b != null && b.length > 0) return b;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }
}
