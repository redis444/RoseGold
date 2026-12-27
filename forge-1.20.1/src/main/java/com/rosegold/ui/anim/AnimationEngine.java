package com.rosegold.ui.anim;

import java.util.HashMap;
import java.util.Map;

public final class AnimationEngine {
    private final Map<String, Float> values = new HashMap<>();
    private long lastNanos = System.nanoTime();
    private float deltaSeconds = 0.016f;

    public void beginFrame() {
        long now = System.nanoTime();
        float dt = (now - lastNanos) / 1_000_000_000.0f;
        lastNanos = now;
        this.deltaSeconds = Math.max(0.0001f, Math.min(dt, 0.05f));
    }

    public float smooth(String key, float target, float speed) {
        float current = values.getOrDefault(key, target);
        float factor = 1.0f - (float) Math.exp(-speed * deltaSeconds);
        float next = current + (target - current) * factor;
        if (Math.abs(target - next) < 0.0005f) next = target;
        values.put(key, next);
        return next;
    }

    public void clear() { values.clear(); }

    public float get(String key, float fallback) {
        return values.getOrDefault(key, fallback);
    }
}