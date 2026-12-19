uniform vec4 frWeather;
uniform vec2 frEye;
uniform vec2 frTiles;
uniform vec4 frSprays[128];

// Atlas coordinates are identical on both windings and on the shared fold.
float frFlex(vec2 uv) {
    ivec2 tile = ivec2(floor(uv * frTiles));
    int start = (tile.x + 31 * tile.y) & 127;
    for (int i = 0; i < 128; ++i) {
        vec4 r = frSprays[(start + i) & 127];
        if (r.z == 0.0) break;
        if (all(greaterThan(uv, r.xy)) && all(lessThan(uv, r.zw))) {
            vec2 local = (uv - r.xy) / (r.zw - r.xy);
            return (1.0 - smoothstep(0.02, 0.9, local.y)) * (0.72 + 0.56 * abs(local.x - 0.5));
        }
    }
    return 0.0;
}

vec3 frWind(vec3 pos, vec2 uv, float sky) {
    if (frWeather.w == 0.0 || sky < 8.0 || dot(pos, pos) > 9216.0) return vec3(0.0);
    float flex = frFlex(uv);
    if (flex == 0.0) return vec3(0.0);

    vec2 world = pos.xz + frEye;
    vec2 p = world * (6.2831853 / 256.0);
    float t = frWeather.x;
    float gust = 0.76 + 0.24 * sin(dot(p, vec2(5, 3)) - 7.0 * t);
    float sway = sin(dot(p, vec2(13, 7)) - 17.0 * t);
    float flutter = sin(dot(p, vec2(43, -31)) - 61.0 * t);
    float light = smoothstep(8.0, 224.0, sky);
    float storm = frWeather.y + frWeather.z;
    float amplitude = (0.036 + 0.039 * storm) * flex * gust * light;
    amplitude *= 1.0 - smoothstep(48.0, 96.0, length(pos));
    vec2 drift = vec2(0.89, 0.46) * (sway + 0.18 * storm)
               + vec2(-0.46, 0.89) * (0.22 + 0.09 * storm) * flutter;
    // Keep vertices fitted to adjacent solid faces from crossing those faces.
    vec2 wall = abs(fract(world + 0.5) - 0.5);
    drift *= smoothstep(vec2(0.012), vec2(0.14), wall);
    return amplitude * vec3(drift.x, 0.16 * flutter, drift.y);
}
