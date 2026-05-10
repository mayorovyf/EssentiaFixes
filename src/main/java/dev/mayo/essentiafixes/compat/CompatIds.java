package dev.mayo.essentiafixes.compat;

import net.minecraft.resources.ResourceLocation;

public final class CompatIds {
    private CompatIds() {
    }

    public static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
