#version 330

uniform sampler2D YSampler;
uniform sampler2D UVSampler;

layout(std140) uniform JldlcVideo {
    vec4 Size;
    vec4 Crop;
    vec4 Logo;  // a logo video placed whole: its centre (target uv), height (target heights), fade start
    vec4 Fill;  // rgb around it; a: 1 = placed (else the Crop region fills the target)
};

in vec2 texCoord;
out vec4 fragColor;

vec2 chroma(ivec2 c, ivec2 last) {
    c = clamp(c, ivec2(0), last);
    return vec2(texelFetch(UVSampler, ivec2(c.x * 2, c.y), 0).r, texelFetch(UVSampler, ivec2(c.x * 2 + 1, c.y), 0).r);
}

vec3 rgbAt(vec2 uv) {
    float y = texture(YSampler, uv).r;
    vec2 p = uv * Size.xy;
    vec2 f = vec2((p.x - 0.5) * 0.5, (p.y - 1.0) * 0.5);
    vec2 b = floor(f);
    vec2 t = f - b;
    ivec2 i = ivec2(b);
    ivec2 last = ivec2(Size.xy * 0.5) - 1;
    vec2 c = mix(mix(chroma(i, last), chroma(i + ivec2(1, 0), last), t.x),
                 mix(chroma(i + ivec2(0, 1), last), chroma(i + ivec2(1, 1), last), t.x), t.y);
    float l = (y * 255.0 - 16.0) / 219.0;
    vec2 d = (c * 255.0 - 128.0) / 224.0;
    return clamp(vec3(l + 1.5748 * d.y, l - 0.1873 * d.x - 0.4681 * d.y, l + 1.8556 * d.x), 0.0, 1.0);
}

void main() {
    vec2 uv = mix(Crop.xy, Crop.zw, texCoord);
    if (Fill.a > 0.5) {
        // a logo video placed whole: the Java side puts it by its crop (aspect and place exact), here the
        // area around it takes the fill colour and its edge dissolves in a circle into it
        vec2 d = (uv - 0.5) * vec2(Size.x / Size.y, 1.0);
        float m = 1.0 - smoothstep(Logo.w, 0.5, length(d));
        vec3 col = Fill.rgb;
        if (m > 0.001) {
            col = mix(Fill.rgb, rgbAt(clamp(uv, 0.0005, 0.9995)), m);
        }
        fragColor = vec4(col, 1.0);
        return;
    }
    float y = texture(YSampler, uv).r;
    vec2 p = uv * Size.xy;
    vec2 f = vec2((p.x - 0.5) * 0.5, (p.y - 1.0) * 0.5);
    vec2 b = floor(f);
    vec2 t = f - b;
    ivec2 i = ivec2(b);
    ivec2 last = ivec2(Size.xy * 0.5) - 1;
    vec2 c = mix(mix(chroma(i, last), chroma(i + ivec2(1, 0), last), t.x),
                 mix(chroma(i + ivec2(0, 1), last), chroma(i + ivec2(1, 1), last), t.x), t.y);
    float l = (y * 255.0 - 16.0) / 219.0;
    vec2 d = (c * 255.0 - 128.0) / 224.0;
    vec3 rgb = vec3(l + 1.5748 * d.y, l - 0.1873 * d.x - 0.4681 * d.y, l + 1.8556 * d.x);
    fragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
}
