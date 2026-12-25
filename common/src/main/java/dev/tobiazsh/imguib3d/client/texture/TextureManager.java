// Licensed under LGPL-3.0
// Copyright © 2026 Tobiazsh

package dev.tobiazsh.imguib3d.client.texture;

import java.util.*;

public final class TextureManager {

    private static final TextureManager INSTANCE = new TextureManager();

    public static TextureManager getInstance() {
        return INSTANCE;
    }

    private final Map<Long, ImGuiTexture> textures = new HashMap<>(); // Uploaded textures, key is the texture ID
    private final Set<ImGuiTexture> queuedTextures = new HashSet<>(); // Textures that are queued for upload, but not yet uploaded

    public Map<Long, ImGuiTexture> getTextures() {
        return Map.copyOf(textures);
    }

    public Set<ImGuiTexture> getQueuedTextures() {
        return Set.copyOf(queuedTextures);
    }

    /**
     * Registers a texture in the Map of USABLE textures. Do not register unuploaded or disposed textures.
     * Any match in the queued textures will be removed from the queue and added to the usable textures.
     *
     * <p>If the texture is already registered, it will <b>not</b> be replaced.
     * The existing texture will remain in the Map.
     *
     * <p><b>API Note:</b> Only register textures that are not disposed.
     *          Disposed textures will be automatically removed from the manager.
     *
     * @param texture The texture to register.
     */
    public void registerTexture(ImGuiTexture texture) {
        if (!texture.isUploaded() || texture.isDisposed())
            throw new IllegalArgumentException("Cannot register an unuploaded or disposed texture");

        queuedTextures.remove(texture);
        textures.putIfAbsent(texture.getTextureId(), texture);
    }

    /**
     * Queues a texture for upload. The texture will be uploaded in the next frame.
     * Do not queue disposed textures.
     *
     * <p>If the provided texture has already been uploaded, it will not be queued again.
     *
     * @param texture The texture to queue.
     */
    public void queueTexture(ImGuiTexture texture) {
        if (texture.isDisposed())
            throw new IllegalArgumentException("Cannot queue a disposed texture");

        if (texture.isUploaded())
            return;

        queuedTextures.add(texture);
    }

    public ImGuiTexture getTexture(long textureId) {
        return textures.get(textureId);
    }

    public void clean() {
        // Dispose undisposed, but marked as disposable textures
        textures.values().forEach(texture -> {
            if (texture.shouldDispose()) texture.dispose();
        });

        // Remove old textures
        textures.values().removeIf(ImGuiTexture::isDisposed);
        queuedTextures.removeIf(ImGuiTexture::isDisposed);
    }
}
