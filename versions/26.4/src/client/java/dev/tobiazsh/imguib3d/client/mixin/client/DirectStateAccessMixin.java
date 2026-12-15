package dev.tobiazsh.imguib3d.client.mixin.client;

import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import dev.tobiazsh.imguib3d.client.access.DirectStateAccessAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(DirectStateAccess.class)
public class DirectStateAccessMixin implements DirectStateAccessAccessor {
    @Shadow
    @Final
    protected GlStateManager stateManager;

    @Override
    public GlStateManager imGuiB3D$getGlStageManager() {
        return stateManager;
    }
}
