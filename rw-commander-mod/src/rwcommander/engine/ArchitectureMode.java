package rwcommander.engine;

/** Outcome modes for every architecture layer decision. */
public final class ArchitectureMode {
    public static final String ONNX = "onnx";
    public static final String ONNX_EMERGENCY = "onnx-emergency";
    public static final String ABSTAIN_FALLBACK = "abstain-fallback";
    public static final String RULES_FALLBACK = "rules-fallback";
    public static final String ERROR_FALLBACK = "error-fallback";
    public static final String SKIPPED = "skipped";

    private ArchitectureMode() {
    }

    public static boolean isOnnx(String mode) {
        return ONNX.equals(mode) || ONNX_EMERGENCY.equals(mode);
    }
}
