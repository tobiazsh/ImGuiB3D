// Portions of this code are derived from Enaium's "fabric-mod-ImGui" project:
// https://github.com/Enaium/fabric-mod-ImGui
//
// Specifically, code was derived from:
// https://github.com/Enaium/fabric-mod-ImGui/blob/2fe781209243484223931175b59d439872bea934/game/26.3/src/main/java/cn/enaium/fabric/imgui/DefaultImGui.java
//
// The original work is licensed under the Apache License 2.0.
// A copy of the license is available at:
// /licenses/third_party/enaium_imgui_fabric/LICENSE.txt
//
// Enaium's implementation also appears to be based, at least in part, on the OpenGL backend from
// the imgui-java project, which is licensed under the MIT License.
// A copy of the MIT License is available at:
// /licenses/third_party/imgui_java/LICENSE.txt
//
// Modifications made in this project are licensed under LGPL-3.0.
// Copyright © 2026 Tobiazsh

package dev.tobiazsh.imguib3d.client;

import com.google.auto.service.AutoService;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.backend.opengl.*;
import dev.tobiazsh.imguib3d.client.backend.ImGuiImplBlaze3D;
import dev.tobiazsh.imguib3d.client.access.GlDeviceAccessor;
import dev.tobiazsh.imguib3d.client.access.GpuDeviceAccessor;
import dev.tobiazsh.imguib3d.client.font.FontManager;
import dev.tobiazsh.imguib3d.client.texture.ImGuiTexture;
import dev.tobiazsh.imguib3d.client.texture.TextureManager;
import imgui.ImDrawData;
import imgui.ImGui;
import imgui.flag.ImGuiConfigFlags;
import imgui.gl3.ImGuiImplGl3;
import imgui.sdl3.ImGuiImplSdl3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLVideo;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@AutoService(ImGuiImplementation.class)
public class ImGuiImpl extends ImGuiImplementation {
    public ImGuiImplSdl3 imGuiImplSdl3 = new ImGuiImplSdl3();
    public @Nullable ImGuiImplGl3 imGuiImplGl3;
    public @Nullable ImGuiImplBlaze3D imGuiImplBlaze3D;

    private static final Logger LOGGER = LogManager.getLogger("ImGuiB3D ImGuiImpl");

    private long currentWindowHandle = 0L;
    private boolean textInputStarted;

    // Used by AutoService!
    public ImGuiImpl() {
        this(null);
    }

    public ImGuiImpl(@Nullable String id) {
        super(id);

        if (isPreferredGraphicsApiVulkan()) {
            imGuiImplBlaze3D = new ImGuiImplBlaze3D();
        } else {
            imGuiImplGl3 = new ImGuiImplGl3();
        }
    }

    @Override
    protected void init(long windowHandle) {
        imGuiImplSdl3.init(windowHandle);
        this.currentWindowHandle = windowHandle;

        if (imGuiImplGl3 != null) {
            imGuiImplGl3.init();
            imGuiImplSdl3.initForOpenGL(windowHandle, 0);
        } else {
            imGuiImplSdl3.initForVulkan(windowHandle);
        }

        // ImGuiImplBlaze3D is lazily initialized in newFrame()
    }

    @Override
    public void draw(ImGuiDrawable imGuiDrawable) {
        if (!isInitialized)
            return;

        startTextInputOnDemand(currentWindowHandle);

        final RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        final GpuDevice gpuDevice = RenderSystem.getDevice();

        TextureManager.getInstance().clean();

        for (ImGuiTexture queued : TextureManager.getInstance().getQueuedTextures())
            queued.upload();

        if (imGuiImplBlaze3D != null)
            drawBlaze3D(gpuDevice, renderTarget, imGuiDrawable);
        else
            drawOpenGL(gpuDevice, renderTarget, imGuiDrawable);

        if (ImGui.getIO().hasConfigFlags(ImGuiConfigFlags.ViewportsEnable)) {
            final long context = SDLVideo.SDL_GL_GetCurrentContext();
            final long window = SDLVideo.SDL_GL_GetCurrentWindow();
            ImGui.updatePlatformWindows();
            ImGui.renderPlatformWindowsDefault();

            SDLVideo.SDL_GL_MakeCurrent(window, context); // Restore the original OpenGL context after rendering ImGui windows
        }
    }

    private void drawOpenGL(
            @NonNull final GpuDevice gpuDevice,
            @NonNull final RenderTarget renderTarget,
            @NonNull final ImGuiDrawable imGuiDrawable
    ) {
        if (imGuiImplGl3 == null)
            return; // Just for safety in case the method is being called somewhere where it shouldn't be

        final GpuDeviceBackend gpuDeviceBackend = ((GpuDeviceAccessor) gpuDevice).imGuiB3D$getBackend();
        final DirectStateAccess directStateAccess = ((GlDeviceAccessor) gpuDeviceBackend).imGuiB3D$getDirectStateAccess();
        final FrameBufferCache frameBufferCache = ((GlDeviceAccessor) gpuDeviceBackend).imGuiB3D$getFrameBufferCache();

        final List<FrameBufferAttachment> attachmentList = Collections.singletonList((GlTexture) renderTarget.getColorTexture());


        directStateAccess.stateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, frameBufferCache.getFbo(directStateAccess, attachmentList, null));
        GL11C.glViewport(0, 0, renderTarget.width, renderTarget.height);

        final boolean rebuilt = rebuildFontAtlasIfNeeded(ImGui.getIO());

        if (rebuilt)
            imGuiImplGl3.destroyFontsTexture();

        imGuiImplGl3.newFrame();
        imGuiImplSdl3.newFrame();

        ImGui.newFrame();

        imGuiDrawable.draw(ImGui.getIO());

        ImGui.render();
        imGuiImplGl3.renderDrawData(ImGui.getDrawData());

        directStateAccess.stateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    private void drawBlaze3D(
            @NonNull final GpuDevice gpuDevice,
            @NonNull final RenderTarget renderTarget,
            @NonNull final ImGuiDrawable imGuiDrawable
    ) {
        if (imGuiImplBlaze3D == null)
            return; // Just for safety in case the method is being called somewhere where it shouldn't be

        FontManager.getInstance().disposeMarkedIfNeeded();
        final boolean rebuilt = rebuildFontAtlasIfNeeded(ImGui.getIO());

        imGuiImplBlaze3D.newFrame(rebuilt);
        imGuiImplSdl3.newFrame();
        ImGui.newFrame();

        imGuiDrawable.draw(ImGui.getIO());

        ImGui.render();

        final ImDrawData drawData = ImGui.getDrawData();
        final CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();

        imGuiImplBlaze3D.uploadDrawData(drawData, commandEncoder);

        try (
                RenderPass renderPass = commandEncoder.createRenderPass(
                        () -> "ImGui RenderPass",
                        Objects.requireNonNull(imGuiImplBlaze3D.getRenderPassLayout()),
                        Objects.requireNonNull(renderTarget.getColorTextureView())
                )
        ) {
            imGuiImplBlaze3D.renderDrawData(drawData, renderPass);
        } catch (NullPointerException e) {
            LOGGER.error("Failed to create render pass. Something might be horribly wrong!", e);
            return;
        }

        commandEncoder.submit();
    }

    /**
     * Nothing starts or stops the text input automatically, therefore we need to start or stop it on demand based on
     * ImGui's state.
     *
     * @param windowHandle The handle of the SDL window to start or stop text input for.
     */
    private void startTextInputOnDemand(final long windowHandle) {
        if (windowHandle == 0L)
            return;

        final boolean wantsTextInput = ImGui.getIO().getWantTextInput();

        if (textInputStarted == wantsTextInput)
            return;

        textInputStarted = wantsTextInput;

        if (wantsTextInput) SDLKeyboard.SDL_StartTextInput(windowHandle);
        else SDLKeyboard.SDL_StopTextInput(windowHandle);
    }

    public ImGuiImplSdl3 getSdl3Implementation() {
        return imGuiImplSdl3;
    }

    public boolean isPreferredGraphicsApiVulkan() {
        var graphicsApi = Minecraft.getInstance().options.preferredGraphicsBackend().get();
        return graphicsApi == PreferredGraphicsApi.DEFAULT     // VULKAN is default in 26.4+
                || graphicsApi == PreferredGraphicsApi.VULKAN;
    }

    @Override
    public boolean isCompatibleWithEnvironment() {
        return ImGuiB3DClient.isMCVersionCompatible();
    }

    @Override
    public int priority() {
        return 10;
    }

    @Override
    public void destroy() {
        if (imGuiImplGl3 != null) {
            imGuiImplGl3.shutdown();
            imGuiImplGl3 = null;
        }

        if (imGuiImplBlaze3D != null) {
            imGuiImplBlaze3D.dispose();
            imGuiImplBlaze3D = null;
        }

        imGuiImplSdl3 = null;
        super.destroy();
    }
}
