package io.github.fassionfruit.atrium.common;

import java.util.*;

public final class PatchRegistry {
    private final Map<String, PatchDescriptor> patches = new LinkedHashMap<>();

    public synchronized void register(PatchDescriptor patch) {
        Objects.requireNonNull(patch, "patch");
        if (patches.putIfAbsent(patch.id(), patch) != null) {
            throw new IllegalArgumentException("Duplicate patch id: " + patch.id());
        }
    }

    public synchronized List<PatchDescriptor> resolve(AtriumPlatform platform) {
        var selected = patches.values().stream()
                .filter(p -> p.enabled() && p.targetLoader() == platform.loader()
                        && p.targetVersion().equals(platform.minecraftVersion()))
                .toList();
        var ids = new HashSet<String>();
        for (var patch : selected) {
            if (!ids.add(patch.id())) throw new IllegalStateException("Duplicate selected patch: " + patch.id());
            for (var conflict : patch.conflicts()) if (ids.contains(conflict)) {
                throw new IllegalStateException("Patch conflict: " + patch.id() + " vs " + conflict);
            }
        }
        var ordered = new ArrayList<PatchDescriptor>();
        var visiting = new HashSet<String>();
        var visited = new HashSet<String>();
        for (var patch : selected) visit(patch, ids, visiting, visited, ordered);
        return List.copyOf(ordered);
    }

    private void visit(PatchDescriptor patch, Set<String> selected, Set<String> visiting,
                       Set<String> visited, List<PatchDescriptor> ordered) {
        if (visited.contains(patch.id())) return;
        if (!visiting.add(patch.id())) throw new IllegalStateException("Patch dependency cycle at " + patch.id());
        for (var dependency : patch.dependencies()) {
            if (!selected.contains(dependency)) throw new IllegalStateException(
                    "Missing patch dependency: " + patch.id() + " -> " + dependency);
            visit(patches.get(dependency), selected, visiting, visited, ordered);
        }
        visiting.remove(patch.id());
        visited.add(patch.id());
        ordered.add(patch);
    }
}
