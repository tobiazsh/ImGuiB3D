# Texture API

The texture API consists of the [Texture Manager](TEXTURE_MANAGER.md) and the `ImGuiTexture` interface.

The ImGuiTexture interface provides a few common methods to interact with textures, such as `isUsable()`,
`isUploaded()`, etc. The ImGuiTexture interface is supposed to be implemented by each version of the ImGuiB3D API, since
each version brings slightly different needs for textures. It is worth taking a look into the implemented interface
on your specific version and read the JavaDoc if you want to know more about the methods and their usage.

Note: If you're disposing of a texture manually, please make sure to either understand what `dispose()` in `ImGuiTexture` does under the hood (tl;dr it disposes all texture immediately, sometimes leaving a hanging pointer to an unavailable texture) or use `disposeSafe()`, which disposes the textures between the frames, preventing a potential access violation and hanging pointer.