#version 330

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

// Signed distance to a rounded box centred at 0 (y points down). r = tl, tr, br, bl.
float roundedBox(vec2 p, vec2 b, vec4 r) {
    float rad = p.x < 0.0 ? (p.y < 0.0 ? r.x : r.w) : (p.y < 0.0 ? r.y : r.z);
    rad = min(rad, min(b.x, b.y));
    vec2 q = abs(p) - b + rad;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

void main() {
    float d = roundedBox(vLocal, vHalf, vRadius);
    if (vParam > 0.0) {
        // outline: a ring of width vParam just inside the edge
        d = abs(d + vParam * 0.5) - vParam * 0.5;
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
