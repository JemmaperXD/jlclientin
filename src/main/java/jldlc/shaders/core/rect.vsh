#version 330

// jldlc SDF rectangle. One quad per shape; everything the fragment shader needs is packed
// into the vertex (see RectElement usage for the exact packing).

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;    // xy = GUI position (pose already applied), z = edge softness
in vec4 Color;       // per-corner colour -> gradients
in vec2 UV0;         // fragment position relative to the shape centre, in shape units
in ivec2 UV1;        // half size * 8
in ivec2 UV2;        // corner radii, 8 bit each in 1/2 units: x = tl | tr << 8, y = br | bl << 8
in float LineWidth;  // rect: outline width (0 = filled); glass: opacity

out vec4 vColor;
out vec2 vLocal;
flat out vec2 vHalf;
flat out vec4 vRadius;
flat out float vSoft;
flat out float vParam;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);

    vColor = Color;
    vLocal = UV0;
    vHalf = vec2(UV1) / 8.0;
    int a = UV2.x & 0xFFFF;
    int b = UV2.y & 0xFFFF;
    vRadius = vec4(float(a & 255), float(a >> 8), float(b & 255), float(b >> 8)) * 0.5;
    vSoft = Position.z;
    vParam = LineWidth;
}
