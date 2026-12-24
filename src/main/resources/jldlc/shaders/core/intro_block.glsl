layout(std140) uniform JldlcIntro {
    vec4 Screen;
    vec4 Rect;
    vec4 Sig;
    vec4 Box;
    vec4 Clock;
    vec4 Pen;
    vec4 Shine;
    vec4 Dis;
    vec4 Tip;
    vec4 Drop;
    vec4 Floor;
    vec4 Load;
    vec4 Stream;
    vec4 Ripple[6];
    vec4 RippleTint[6];
};

const vec3 ROSE = vec3(1.0, 0.365, 0.561);
const vec3 MAGENTA = vec3(0.82, 0.298, 1.0);
const vec3 VIOLET = vec3(0.486, 0.42, 1.0);

vec3 palette(float u) {
    u = clamp(u, 0.0, 1.0) * 2.0;
    return u < 1.0 ? mix(ROSE, MAGENTA, u) : mix(MAGENTA, VIOLET, u - 1.0);
}
