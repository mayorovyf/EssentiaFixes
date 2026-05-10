package dev.mayo.essentiafixes.compat;

import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

public final class SmithingRecipeReloadListener extends SimplePreparableReloadListener<Void> {
    private final ReloadableServerResources serverResources;
    private final Logger logger;

    public SmithingRecipeReloadListener(ReloadableServerResources serverResources, Logger logger) {
        this.serverResources = serverResources;
        this.logger = logger;
    }

    @Override
    protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        return null;
    }

    @Override
    protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
        SmithingRecipeFixer.rewrite(serverResources.getRecipeManager(), logger);
    }
}
