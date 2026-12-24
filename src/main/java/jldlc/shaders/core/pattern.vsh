#version 330

// jldlc pattern quad: a world shape projected on the HUD (a block face, a circle on the ground) filled
// by an animated pattern (pattern.fsh). Packing, see pattern.fsh:
//   Position.xy = screen, Position.z = time (seconds)
//   Color       = main colour (alpha = opacity)
//   UV0         = local uv * q, LineWidth = q (1 / view depth): perspective-correct uv in the fragment
//   UV1         = pattern id, flags
//   UV2         = second colour: (r << 8 | g), (b << 8 | param)

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in float LineWidth;

out vec4 vColor;
out vec2 vUvq;
out float vQ;
flat out int vPattern;
flat out int vFlags;
flat out vec4 vColor2; // rgb, a = param
flat out float vTime;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    vColor = Color;
    vUvq = UV0;
    vQ = LineWidth;
    vPattern = UV1.x;
    vFlags = UV1.y;
    int a = UV2.x & 0xFFFF;
    int b = UV2.y & 0xFFFF;
    vColor2 = vec4(float(a >> 8), float(a & 255), float(b >> 8), float(b & 255)) / 255.0;
    vTime = Position.z;
}
