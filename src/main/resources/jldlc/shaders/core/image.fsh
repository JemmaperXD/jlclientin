#version 330

// A texture stretched over a rounded box (anti-aliased edge), multiplied by the vertex colour.
// vParam > 0: only a region of the texture is shown (e.g. a face in a skin). Region packed as
// integers in 1/4095 steps: vSoft = u0 << 12 | v0, vParam = width << 12 | height.

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec4 vColor;
in vec2 vLocal;
flat in vec2 vHalf;
flat in vec4 vRadius;
flat in float vSoft;
flat in float vParam;

out vec4 fragColor;

float roundedBox(vec2 p, vec2 b, vec4 r) {
    float rad = p.x < 0.0 ? (p.y < 0.0 ? r.x : r.w) : (p.y < 0.0 ? r.y : r.z);
    rad = min(rad, min(b.x, b.y));
    vec2 q = abs(p) - b + rad;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

void main() {
    float d = roundedBox(vLocal, vHalf, vRadius);
    float fw = max(fwidth(d), 1.0e-4);
    float coverage = clamp(0.5 - d / fw, 0.0, 1.0);
    vec2 uv = clamp(vLocal / (2.0 * vHalf) + 0.5, 0.0, 1.0);
    if (vParam > 0.5) {
        int o = int(round(vSoft));
        int s = int(round(vParam));
        vec2 origin = vec2(float(o >> 12), float(o & 4095)) / 4095.0;
        vec2 size = vec2(float(s >> 12), float(s & 4095)) / 4095.0;
        // stay half a texel inside the region so nearest sampling never bleeds into the next one
        vec2 texel = 0.5 / vec2(textureSize(Sampler0, 0));
        uv = clamp(origin + uv * size, origin + texel, origin + size - texel);
    }
    vec4 tex = texture(Sampler0, uv);
    vec4 color = vec4(tex.rgb * vColor.rgb, tex.a * vColor.a * coverage);
    if (color.a <= 0.002) {
        discard;
    }
    fragColor = color * ColorModulator;
}
