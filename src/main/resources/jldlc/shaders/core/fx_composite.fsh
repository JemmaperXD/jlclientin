#version 330

uniform sampler2D OutlineSampler;
uniform sampler2D GlowSampler;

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
    ivec2 p = ivec2(gl_FragCoord.xy);
    ivec2 size = textureSize(OutlineSampler, 0) - 1;
    vec4 glow = texture(GlowSampler, texCoord);
    vec3 col;
    bool inside = member(texelFetch(OutlineSampler, p, 0), texCoord, col);
    if (!inside && glow.a < 0.0015) {
        discard;
    }
    float fillK = Style.x;
    float lineK = Style.y;
    float lineW = min(Style.z, 6.0);
    float glowK = Style.w;
    vec4 over = vec4(0.0);
    vec3 light = vec3(0.0);
    if (inside) {
        float edge = clamp((1.0 - glow.a) * 1.8, 0.0, 1.0);
        float a = clamp(fillK * (0.55 + 0.9 * edge * edge), 0.0, 1.0);
        over = vec4(col * a, a);
    } else {
        if (lineK > 0.004 && lineW > 0.05) {
            float reach = (lineW + 1.0) * (lineW + 1.0);
            float best = 1e9;
            vec3 near = vec3(0.0);
            int r = int(ceil(lineW + 0.5));
            for (int y = -r; y <= r; y++) {
                for (int x = -r; x <= r; x++) {
                    float d2 = float(x * x + y * y);
                    if (d2 >= best || d2 > reach) {
                        continue;
                    }
                    vec3 c;
                    if (member(texelFetch(OutlineSampler, clamp(p + ivec2(x, y), ivec2(0), size), 0), texCoord, c)) {
                        best = d2;
                        near = c;
                    }
                }
            }
            if (best < 1e8) {
                float a = clamp(lineW + 1.0 - sqrt(best), 0.0, 1.0) * lineK;
                over = vec4(near * a, a);
            }
        }
        if (glowK > 0.004) {
            vec3 tone = glow.rgb / max(glow.a, 1e-4);
            float g = pow(clamp(glow.a * (2.6 - Style2.x), 0.0, 1.0), 1.25);
            light = tone * g * glowK * 1.5 * (1.0 - over.a);
        }
    }
    fragColor = vec4(over.rgb + light, over.a);
}
