package io.github.atriummc.atrium.common.world;

import java.util.Map;
import java.util.Objects;

/** Platform-neutral block identifier and immutable properties. */
public record BlockState(String type, Map<String, String> properties) {
    public BlockState {
        type = Objects.requireNonNull(type, "type");
        if (type.isBlank()) throw new IllegalArgumentException("type must not be blank");
        properties = Map.copyOf(Objects.requireNonNull(properties, "properties"));
    }
    public BlockState(String type) { this(type, Map.of()); }
    public String property(String name) { return properties.get(name); }
}
