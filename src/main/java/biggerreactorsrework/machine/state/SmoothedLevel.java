package biggerreactorsrework.machine.state;

/** Added 2026-12-23: eases a drawn level between two synchronized amounts; a different content starts at its own level. */
public final class SmoothedLevel {
    private static final float SECONDS = 0.25f;
    private String content = "";
    private float value;
    private long lastNanos;

    public float update(String nextContent, float target, long nanos) {
        if (!content.equals(nextContent)) {
            content = nextContent;
            value = target;
        } else {
            float elapsed = Math.clamp((nanos - lastNanos) / 1_000_000_000f, 0f, 1f);
            value += (target - value) * (1 - (float) Math.exp(-elapsed / SECONDS));
        }
        lastNanos = nanos;
        return value;
    }
}
