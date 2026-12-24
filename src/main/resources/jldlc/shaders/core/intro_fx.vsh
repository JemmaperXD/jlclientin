#version 330

#jldlc_include "intro_block.glsl"

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 local;
out vec4 tint;

void main() {
    gl_Position = vec4(Position.xy * Screen.zw * 2.0 - 1.0, 0.0, 1.0);
    local = UV0;
    tint = Color;
}
