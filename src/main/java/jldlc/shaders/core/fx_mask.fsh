#version 330

uniform sampler2D OutlineSampler;

layout(std140) uniform JldlcFx {
    vec4 Screen;
    vec4 Style;
    vec4 Style2;
    vec4 Slots[128];
};

in vec2 texCoord;
out vec4 fragColor;

vec3 tint(int slot, vec2 uv) {
    float k = 0.5 + 0.5 * sin((uv.x * Screen.x / Screen.y + uv.y) * 4.0 + Style2.y * 2.0);
    return mix(Slots[slot * 2].rgb, Slots[slot * 2 + 1].rgb, k);
}

bool member(vec4 c, vec2 uv, out vec3 col) {
    col = vec3(0.0);
    if (c.a < 0.5) {
        return false;
    }
    ivec3 v = ivec3(c.rgb * 255.0 + 0.5);
    int g;
    if (v.r == 7 && v.b == 179) {
        g = int(Slots[v.g * 2 + 1].a + 0.5);
        col = tint(v.g, uv);
    } else {
        g = int(Style2.w + 0.5);
        col = c.rgb;
    }
    return g == int(Style2.z + 0.5);
}

void main() {
    ivec2 base = ivec2(gl_FragCoord.xy) * 2;
    ivec2 size = textureSize(OutlineSampler, 0) - 1;
    vec4 sum = vec4(0.0);
    for (int y = 0; y < 2; y++) {
        for (int x = 0; x < 2; x++) {
            vec3 col;
            if (member(texelFetch(OutlineSampler, min(base + ivec2(x, y), size), 0), texCoord, col)) {
                sum += vec4(col, 1.0);
            }
        }
    }
    fragColor = sum * 0.25;
}
