package rwcommander;

import io.github.rwx.mod.api.Api;
import io.github.rwx.mod.api.ResourceStream;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;

/** Loads the small local ONNX NLI model from an external folder or from bundled mod assets. */
public final class ModelLoader {
    public static final String MODEL_FILE = "mobilebert_mnli_int8.onnx";
    public static final String ALT_MODEL_FILE = "model_quantized.onnx";
    public static final String VOCAB_FILE = "vocab.txt";
    public static final String ASSET_MODEL = "assets/models/" + MODEL_FILE;
    public static final String ASSET_VOCAB = "assets/models/" + VOCAB_FILE;

    public static final class Loaded {
        public final OnnxNliClassifier classifier;
        public final String source;
        public final long modelBytes;

        Loaded(OnnxNliClassifier classifier, String source, long modelBytes) {
            this.classifier = classifier;
            this.source = source;
            this.modelBytes = modelBytes;
        }
    }

    public static Loaded load(Api api, CommanderConfig cfg, String launchDir) throws Exception {
        File externalDir = null;
        if (cfg.modelDir != null && !cfg.modelDir.trim().isEmpty()) {
            externalDir = new File(cfg.modelDir.trim());
        } else {
            File candidate = new File(launchDir, "rw-commander-model");
            if (candidate.isDirectory()) externalDir = candidate;
        }
        if (externalDir != null && externalDir.isDirectory()) {
            File model = new File(externalDir, MODEL_FILE);
            if (!model.isFile()) model = new File(externalDir, ALT_MODEL_FILE);
            File vocab = new File(externalDir, VOCAB_FILE);
            if (model.isFile() && vocab.isFile()) {
                byte[] bytes = Files.readAllBytes(model.toPath());
                try (InputStream vin = new FileInputStream(vocab)) {
                    OnnxNliClassifier c = OnnxNliClassifier.load(bytes, vin, cfg.classifierThreads);
                    return new Loaded(c, "external:" + model.getAbsolutePath(), bytes.length);
                }
            }
        }
        // Bundled mod assets
        if (api != null) {
            try (ResourceStream ms = api.getAssets().open(ASSET_MODEL);
                 ResourceStream vs = api.getAssets().open(ASSET_VOCAB)) {
                byte[] bytes = ms.readBytes();
                byte[] vocab = vs.readBytes();
                OnnxNliClassifier c = OnnxNliClassifier.load(bytes, new ByteArrayInputStream(vocab), cfg.classifierThreads);
                return new Loaded(c, "bundled-asset:" + ASSET_MODEL, bytes.length);
            }
        }
        throw new IllegalStateException("No classifier model found (looked in "
                + (externalDir == null ? "no external dir" : externalDir.getAbsolutePath()) + " and bundled asset " + ASSET_MODEL + ")");
    }
}
