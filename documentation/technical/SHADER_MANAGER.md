#  Shader Manager

ImGuiB3D for Minecraft 26.2 brings its own shader manager as a result to Minecraft's texture manager loads some textures from the
resources into an empty shader manager, obviously making the shader not discoverable in the main set.

**The shader manager is only available for Minecraft version 26.2. Every version above it does not require it anymore.** It has been moved out of the main source set with version 1.1.6.

The shader manager stores each shader's source code in a `String` along with the shader's type and the shader's ID
(often the file name) inside a `Shader` object. Both the shader's type and ID are bundled inside a `ShaderKey` object.
This is necessary since shaders of the same name may of a different type (e.g. vertex shader and fragment shader) and
therefore need to be stored separately.