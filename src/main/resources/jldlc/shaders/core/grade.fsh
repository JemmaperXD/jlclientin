#version 330

// Colour grading of the finished world (the Shaders module): sharpening, a soft glow around bright
// parts, contrast, vibrance, warmth and a vignette, all in one pass.
uniform sampler2D InSampler;
uniform sampler2D BloomSampler;

layout(std140) uniform JldlcGrade {
    vec4 Look;   // x = vibrance, y = contrast, z = warmth (-1..1), w = vignette
    vec4 Detail; // x = sharpen, y = glow, zw = one texel
    vec4 Extra;  // x = exposure, y = glow threshold
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;

    if (Detail.x > 0.0) {
        vec2 t = Detail.zw;
        vec3 n = texture(InSampler, texCoord + vec2(t.x, 0.0)).rgb
               + texture(InSampler, texCoord - vec2(t.x, 0.0)).rgb
               + texture(InSampler, texCoord + vec2(0.0, t.y)).rgb
               + texture(InSampler, texCoord - vec2(0.0, t.y)).rgb;
        vec3 detail = c - n * 0.25;
        // limit the boost so edges don't ring
        c += clamp(detail * Detail.x * 1.2, -0.08, 0.08);
    }

    if (Detail.y > 0.0) {
        vec3 b = texture(BloomSampler, texCoord).rgb;
        float lum = dot(b, vec3(0.2126, 0.7152, 0.0722));
        float k = smoothstep(Extra.y, 1.0, lum);
        c += b * k * Detail.y * 0.6;
    }

    c *= Extra.x;

    // contrast around mid grey, soft at the ends
    c = clamp(c, 0.0, 1.0);
    c = mix(c, c * c * (3.0 - 2.0 * c), clamp(Look.y - 1.0, -1.0, 1.0) * 1.5);

    // vibrance: lifts dull colours more than already saturated ones
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float sat = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    float amount = (Look.x - 1.0) * (1.0 - sat * 0.7);
    c = mix(vec3(l), c, 1.0 + amount);

    // warmth
    c *= vec3(1.0 + Look.z * 0.07, 1.0 + Look.z * 0.015, 1.0 - Look.z * 0.08);

    // vignette
    vec2 d = texCoord - 0.5;
    float v = 1.0 - smoothstep(0.2, 0.85, length(d * vec2(1.0, 0.85)));
    c *= mix(1.0, v, Look.w);

    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
