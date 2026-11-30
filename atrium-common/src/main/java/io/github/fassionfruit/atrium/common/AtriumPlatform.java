package io.github.fassionfruit.atrium.common;

import java.util.Objects;

public record AtriumPlatform(Loader loader, String minecraftVersion) {
    public AtriumPlatform {
        Objects.requireNonNull(loader, "loader");
        if (minecraftVersion == null || minecraftVersion.isBlank()) {
            throw new IllegalArgumentException("minecraftVersion must not be blank");
        }
    }

    public enum Loader { PAPER, FABRIC, NEOFORGE }
}
