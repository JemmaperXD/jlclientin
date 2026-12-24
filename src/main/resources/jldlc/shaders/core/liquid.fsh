#version 330

// Liquid glass: the captured scene (Sampler0, blurred by the "frost" setting) seen through a
// rounded slab of glass whose rim is convex. Inside the rim the surface tilts, so the scene is
// refracted inwards (per colour channel a little differently = dispersion); a specular line and a
// soft glow run along the rim on the side facing the light (and, weaker, on the opposite side).
// The body is tinted with the vertex colour (alpha = tint strength) and its saturation adjusted.
//
// Parameters are integers packed into floats (exact below 2^24), see jldlc.internal.LensDrops:
//   vSoft  = refraction | dispersion << 6 | light angle << 12 | bezel (half units) << 18   (6 bit)
//   vParam = opacity | highlight << 8 | saturation / 2 << 16                              (8 bit)

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Globals {
    ivec3 CameraBlockPos;
    vec3 CameraOffset;
    vec2 ScreenSize;
    float GlintAlpha;
    float GameTime;
    int MenuBlurRadius;
    int UseRgss;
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
    // derivatives first, outside any branch
    vec2 ddx = dFdx(vLocal);
    vec2 ddy = dFdy(vLocal);
    float d = roundedBox(vLocal, vHalf, vRadius);
    float fw = max(fwidth(d), 1.0e-4); // GUI units per pixel across the edge

    // round(), not +0.5: above 2^23 floats can't hold halves, so x + 0.5 would round up by one
    int a = int(round(vSoft));
    int b = int(round(vParam));
    float refraction = float(a & 63) / 63.0;
    float dispersion = float((a >> 6) & 63) / 63.0;
    float angle = float((a >> 12) & 63) / 64.0 * 6.28318530718;
    float bezel = max(float((a >> 18) & 63) * 0.5, 0.5);
    float opacity = float(b & 255) / 255.0;
    float highlight = float((b >> 8) & 255) / 255.0;
    float saturation = float((b >> 16) & 255) / 255.0 * 2.0;

    float coverage = clamp(0.5 - d / fw, 0.0, 1.0);
    if (coverage * opacity <= 0.002) {
        discard;
    }

    // Outward normal of the rim, from a copy of the shape whose corners are at least as round as
    // the rim is wide, so the normal turns smoothly around corners (no crease on the diagonal).
    vec4 soft = max(vRadius, vec4(bezel));
    float e = 0.35;
    vec2 n = vec2(
        roundedBox(vLocal + vec2(e, 0.0), vHalf, soft) - roundedBox(vLocal - vec2(e, 0.0), vHalf, soft),
        roundedBox(vLocal + vec2(0.0, e), vHalf, soft) - roundedBox(vLocal - vec2(0.0, e), vHalf, soft));
    float nl = length(n);
    n = nl > 1.0e-5 ? n / nl : vec2(0.0);

    // rim profile: x = 1 at the edge -> 0 where the flat top begins; circular bevel, so the
    // surface (and the refraction) gets steep right at the edge
    float x = 1.0 - clamp(-d / bezel, 0.0, 1.0);
    float bend = 1.0 - sqrt(max(1.0 - x * x, 0.0));

    // refraction offset in GUI units -> framebuffer pixels (inverse of the local/pixel Jacobian,
    // which also takes care of GL's upward y and any scale/rotation of the GUI matrix)
    vec2 shift = -n * bend * refraction * (bezel * 1.1 + 2.5);
    mat2 jac = mat2(ddx, ddy);
    vec2 shiftPx = abs(determinant(jac)) > 1.0e-10 ? inverse(jac) * shift : vec2(0.0);

    vec2 uv = gl_FragCoord.xy / ScreenSize;
    vec2 off = shiftPx / ScreenSize;
    float k = dispersion * 0.5;
    vec3 scene = vec3(
        texture(Sampler0, clamp(uv + off * (1.0 + k), 0.0, 1.0)).r,
        texture(Sampler0, clamp(uv + off, 0.0, 1.0)).g,
        texture(Sampler0, clamp(uv + off * (1.0 - k), 0.0, 1.0)).b);

    // vibrancy
    float luma = dot(scene, vec3(0.2126, 0.7152, 0.0722));
    scene = clamp(mix(vec3(luma), scene, saturation), 0.0, 1.0);

    // tint, a little thinner on the rim so the refraction reads through it
    float tint = vColor.a * (1.0 - 0.5 * bend * refraction);
    vec3 rgb = mix(scene, vColor.rgb, tint);

    // light: wide soft glow + a crisp ~1.5 px line along the rim, strongest facing the light
    vec2 toLight = vec2(cos(angle), sin(angle)); // y points down: 225 deg = top-left
    float facing = dot(n, toLight);
    float spec = pow(max(facing, 0.0), 2.0) + 0.55 * pow(max(-facing, 0.0), 2.0);
    float glow = x * x * x * x;
    float line = clamp(1.0 - (-d) / (fw * 1.6), 0.0, 1.0);
    float sheen = 0.05 * (1.0 - clamp((vLocal.y + vHalf.y) / max(2.0 * vHalf.y, 1.0), 0.0, 1.0));
    float lit = highlight * (glow * (0.08 + 0.5 * spec) + line * (0.14 + 0.75 * spec) + sheen);
    rgb += (vec3(1.0) - rgb) * clamp(lit, 0.0, 1.0);

    fragColor = vec4(rgb, coverage * opacity) * ColorModulator;
}
