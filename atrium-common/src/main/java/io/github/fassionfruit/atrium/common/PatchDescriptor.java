package io.github.fassionfruit.atrium.common;

import java.util.List;
import java.util.Objects;

public record PatchDescriptor(
        String id,
        String name,
        String description,
        String targetVersion,
        AtriumPlatform.Loader targetLoader,
        List<String> dependencies,
        List<String> conflicts,
        boolean enabled
) {
    public PatchDescriptor {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Patch id is blank");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(targetVersion, "targetVersion");
        Objects.requireNonNull(targetLoader, "targetLoader");
        dependencies = List.copyOf(dependencies == null ? List.of() : dependencies);
        conflicts = List.copyOf(conflicts == null ? List.of() : conflicts);
    }
}
