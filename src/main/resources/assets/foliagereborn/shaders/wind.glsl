uniform vec4 frWeather;
uniform vec2 frEye;
uniform ivec4 frTiles;
uniform ivec4 frSprays[FR_RECT_PAIRS];
uniform float frDistance;
uniform int frCount;
uniform vec4 frBodies[8];
uniform vec4 frPush[8];
uniform float frBend;

// Atlas coordinates are identical on both windings and on the shared fold.
float frFlex(vec2 uv) {
    vec2 pixel = uv * vec2(frTiles.xy);
    ivec2 tile = ivec2(pixel) / frTiles.z;
    int start = tile.x + 31 * tile.y;
    for (int i = 0; i < frTiles.w; ++i) {
        int slot = (start + i) & (2 * FR_RECT_PAIRS - 1);
        ivec4 pair = frSprays[slot >> 1];
        ivec2 rect = (slot & 1) == 0 ? pair.xy : pair.zw;
        if (rect.y == 0) break;
        vec2 lo = vec2(rect.x & 65535, (rect.x >> 16) & 65535);
        vec2 hi = vec2(rect.y & 65535, (rect.y >> 16) & 65535);
        if (all(greaterThan(pixel, lo)) && all(lessThan(pixel, hi))) {
            vec2 local = (pixel - lo) / (hi - lo);
            return (1.0 - smoothstep(0.02, 0.9, local.y)) * (0.72 + 0.56 * abs(local.x - 0.5));
        }
    }
    return 0.0;
}

vec3 frBreeze(vec3 pos, vec2 world, float sky) {
    vec2 p = world * (6.2831853 / 256.0);
    float t = frWeather.x;
    float gust = 0.76 + 0.24 * sin(dot(p, vec2(5, 3)) - 7.0 * t);
    float sway = sin(dot(p, vec2(13, 7)) - 17.0 * t);
    float flutter = sin(dot(p, vec2(43, -31)) - 61.0 * t);
    float light = smoothstep(8.0, 224.0, sky);
    float storm = frWeather.y + frWeather.z;
    float amplitude = (0.036 + 0.039 * storm) * frWeather.w * gust * light;
    amplitude *= 1.0 - smoothstep(0.5 * frDistance, frDistance, length(pos));
    vec2 drift = vec2(0.89, 0.46) * (sway + 0.18 * storm)
               + vec2(-0.46, 0.89) * (0.22 + 0.09 * storm) * flutter;
    return amplitude * vec3(drift.x, 0.16 * flutter, drift.y);
}

// Blend nearby impulses in camera space. Limit their sum when several actors overlap.
vec3 frContact(vec3 pos) {
    vec3 offset = vec3(0.0);
    for (int i = 0; i < frCount; ++i) {
        vec3 d = pos - frBodies[i].xyz;
        d.y -= clamp(d.y, -frPush[i].w, frPush[i].w);
        float radius = frBodies[i].w;
        float influence = 1.0 - smoothstep(0.05, 1.0, dot(d, d) / (radius * radius));
        vec3 push = frPush[i].xyz;
        vec3 away = d * inversesqrt(0.01 + dot(d, d));
        offset += influence * (push * 0.65 + away * (0.55 * length(push)));
    }
    return offset * (frBend * inversesqrt(1.0 + dot(offset, offset)));
}

vec3 frWind(vec3 pos, vec2 uv, float sky) {
    float dist2 = dot(pos, pos);
    bool breeze = frWeather.w > 0.0 && sky >= 8.0 && dist2 < frDistance * frDistance;
    bool contact = frCount > 0 && dist2 < 1600.0;
    if (!breeze && !contact) return vec3(0.0);
    float flex = frFlex(uv);
    if (flex == 0.0) return vec3(0.0);
    vec2 world = pos.xz + frEye;
    vec3 motion = breeze ? frBreeze(pos, world, sky) : vec3(0.0);
    if (contact) motion += frContact(pos);
    vec2 wall = abs(fract(world + 0.5) - 0.5);
    motion.xz *= smoothstep(vec2(0.012), vec2(0.14), wall);
    return flex * motion;
}
