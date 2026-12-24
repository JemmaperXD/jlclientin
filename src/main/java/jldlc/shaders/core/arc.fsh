#version 330

// A ring segment with round caps (progress rings). Same vertex layout as rect: the shape's box is
// the ring's bounding square, vRadius carries the start and the sweep as 16-bit fractions of a
// turn (start = x | y << 8, sweep = z | w << 8, clockwise from 12 o'clock), vParam = thickness.

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vColor;
in vec2 vLocal;
flat in vec2 vHalf;
flat in vec4 vRadius;
flat in float vSoft;
flat in float vParam;

out vec4 fragColor;

const float TAU = 6.28318530718;

void main() {
    float start = (vRadius.x * 2.0 + vRadius.y * 512.0) / 65535.0 * TAU;
    float sweep = (vRadius.z * 2.0 + vRadius.w * 512.0) / 65535.0 * TAU;
    float thickness = vParam;
    float ra = min(vHalf.x, vHalf.y) - thickness * 0.5;
    float rb = thickness * 0.5;

    float d;
    if (sweep >= TAU - 0.0005) {
        d = abs(length(vLocal) - ra) - rb;
    } else {
        // rotate so the middle of the arc points up (-y), then the IQ arc distance
        float mid = start + sweep * 0.5;
        vec2 dir = vec2(sin(mid), -cos(mid));
        vec2 side = vec2(cos(mid), sin(mid));
        vec2 q = vec2(abs(dot(vLocal, side)), dot(vLocal, dir));
        float h = sweep * 0.5;
        vec2 sc = vec2(sin(h), cos(h));
        d = (sc.y * q.x > sc.x * q.y ? length(q - sc * ra) : abs(length(q) - ra)) - rb;
    }

    float alpha;
    if (vSoft > 0.0) {
        alpha = 1.0 - smoothstep(-vSoft, vSoft, d);
    } else {
        float fw = max(fwidth(d), 1.0e-4);
        alpha = clamp(0.5 - d / fw, 0.0, 1.0);
    }
    vec4 color = vec4(vColor.rgb, vColor.a * alpha);
    if (color.a <= 0.002) {
        discard;
    }
    fragColor = color * ColorModulator;
}
