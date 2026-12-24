#version 330

// ShaderHands: a soft aura laid around the first-person hands and a light tint over them.
// Output is premultiplied: rgb added as light where the alpha is 0 (the glow), laid over the hand
// where the alpha is > 0 (the fill).
uniform sampler2D DepthSampler; // only the hands have depth < 1 right now
uniform sampler2D GlowSampler;  // their shape, blurred (r)

layout(std140) uniform JldlcHands {
    vec4 Screen; // w, h, 1/w, 1/h
    vec4 Params; // time, unused, fill, glow
    vec4 Color1;
    vec4 Color2;
    vec4 Extra;  // edge, unused...
    vec4 Unused;
};

in vec2 texCoord;
out vec4 fragColor;

float hand(vec2 uv) {
    return texture(DepthSampler, uv).r < 0.99999 ? 1.0 : 0.0;
}

void main() {
    float inside = hand(texCoord);
    float glowMask = texture(GlowSampler, texCoord).r;
    if (inside < 0.5 && glowMask < 0.003) {
        discard;
    }
    float t = Params.x;
    vec3 c1 = Color1.rgb;
    vec3 c2 = Color2.rgb;
    float rim = 0.0;
    if (inside > 0.5) {
        vec2 o = Screen.zw * 2.0;
        float bg = 4.0 - hand(texCoord + vec2(o.x, 0.0)) - hand(texCoord - vec2(o.x, 0.0))
            - hand(texCoord + vec2(0.0, o.y)) - hand(texCoord - vec2(0.0, o.y));
        rim = clamp(bg, 0.0, 1.0);
    }
    float outside = (1.0 - inside) * pow(clamp(glowMask * 1.6, 0.0, 1.0), 0.75);
    vec3 g = mix(c1, c2, 0.5 + 0.5 * sin(texCoord.y * 6.0 + t * 1.5));
    vec3 light = g * outside * Params.w * 1.6;
    vec4 over = vec4(mix(c1, c2, texCoord.y), 1.0) * inside * Params.z * 0.45;
    light += mix(c1, vec3(1.0), 0.35) * rim * Extra.x;
    fragColor = vec4(min(over.rgb + light, vec3(4.0)), clamp(over.a, 0.0, 1.0));
}
