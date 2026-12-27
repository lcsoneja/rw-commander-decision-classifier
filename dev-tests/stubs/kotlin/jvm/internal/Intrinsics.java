package kotlin.jvm.internal;
public final class Intrinsics {
    public static void checkNotNullParameter(Object value, String name) {
        if (value == null) throw new NullPointerException(name + " must not be null");
    }
    public static boolean areEqual(Object a, Object b) { return a == null ? b == null : a.equals(b); }
}
