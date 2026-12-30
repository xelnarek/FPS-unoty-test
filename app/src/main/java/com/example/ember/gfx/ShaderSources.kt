package com.example.ember.gfx

object ShaderSources {

    const val SHADOW_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
uniform mat4 uLightMVP;
void main() {
    gl_Position = uLightMVP * vec4(aPos, 1.0);
}
"""

    const val SHADOW_FS = """#version 300 es
precision highp float;
void main() { }
"""

    const val SKY_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
out vec2 vUv;
void main() {
    vUv = aPos.xy * 0.5 + 0.5;
    gl_Position = vec4(aPos.xy, 0.9999, 1.0);
}
"""

    const val SKY_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform mat4 uInvViewProj;
uniform float uTime;
uniform float uArc; // 0 obsidian -> 0.5 ember -> 1 blood eclipse
uniform float uIsCathedral;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

void main() {
    vec4 ndc = vec4(vUv * 2.0 - 1.0, 1.0, 1.0);
    vec4 world = uInvViewProj * ndc;
    vec3 dir = normalize(world.xyz / max(0.0001, world.w));

    float h = clamp(dir.y * 0.5 + 0.5, 0.0, 1.0);
    // True pitch-black obsidian void sky with subtle crimson-ember horizon only
    vec3 coldLow = vec3(0.018, 0.010, 0.014);
    vec3 coldHigh = vec3(0.002, 0.002, 0.005);
    vec3 emberLow = vec3(0.055, 0.014, 0.009);
    vec3 emberHigh = vec3(0.004, 0.003, 0.007);
    vec3 bloodLow = vec3(0.092, 0.009, 0.012);
    vec3 bloodHigh = vec3(0.006, 0.002, 0.004);

    vec3 lowCol = uArc < 0.5
        ? mix(coldLow, emberLow, uArc * 2.0)
        : mix(emberLow, bloodLow, (uArc - 0.5) * 2.0);
    vec3 highCol = uArc < 0.5
        ? mix(coldHigh, emberHigh, uArc * 2.0)
        : mix(emberHigh, bloodHigh, (uArc - 0.5) * 2.0);

    vec3 col = mix(lowCol, highCol, pow(h, 0.42));

    // Subtle gothic cathedral shadow tint (kept very dark so sky never washes out)
    col += vec3(0.014, 0.004, 0.010) * uIsCathedral * smoothstep(0.45, 0.92, h);

    // Razor-sharp stars across the obsidian void
    float starGrid1 = hash(floor(dir.xz * 260.0 + dir.y * 140.0));
    float star1 = step(0.9968, starGrid1) * (0.45 + 0.55 * sin(uTime * 1.4 + starGrid1 * 90.0));
    float starGrid2 = hash(floor(dir.xy * 185.0 - dir.z * 95.0));
    float star2 = step(0.9982, starGrid2);
    float starMask = smoothstep(0.50, 0.72, h);
    col += vec3(0.85, 0.78, 0.68) * star1 * starMask * 0.65;
    col += vec3(1.10, 0.42, 0.25) * star2 * starMask * 0.55;

    // Subtle drifting cosmic abyssal nebula ribbons in deep void
    float nebWave = sin(dir.x * 5.2 + dir.z * 3.8 + uTime * 0.06) * cos(dir.y * 7.5 - dir.x * 4.1 - uTime * 0.04);
    float nebMask = smoothstep(0.15, 0.85, nebWave * 0.5 + 0.5) * smoothstep(0.28, 0.78, h);
    col += mix(vec3(0.032, 0.008, 0.022), vec3(0.065, 0.010, 0.012), uArc) * nebMask * 0.55;

    // Razor-sharp thin dark eclipse ring high behind the horizon
    vec3 sunDir = normalize(vec3(0.22, 0.36, -0.91));
    float d = dot(dir, sunDir);
    float eclipseEdge = 0.9865;
    float distEdge = d - eclipseEdge;

    // Occlude stars inside the obsidian eclipse moon core
    float discMask = smoothstep(eclipseEdge - 0.0012, eclipseEdge + 0.0015, d);
    col *= (1.0 - discMask * 0.97);

    // Razor-thin molten gold & blood-crimson corona line + subtle rotating outer rune halo
    float angle = atan(dir.y - sunDir.y, dir.x - sunDir.x);
    float flareMod = 0.78 + 0.22 * sin(angle * 11.0 + uTime * 0.7) * sin(angle * 5.0 - uTime * 0.35);
    float thinRing = exp(-abs(distEdge) * 950.0) * flareMod;
    float runeBand = exp(-abs(distEdge + 0.016) * 420.0) * (0.45 + 0.55 * sin(angle * 18.0 - uTime * 0.45));
    float outerHalo = exp(-max(0.0, -distEdge) * 85.0) * (1.0 - discMask) * flareMod;
    vec3 ringCore = mix(vec3(2.40, 1.45, 0.42), vec3(2.85, 0.38, 0.16), uArc);
    vec3 haloCol = mix(vec3(0.58, 0.14, 0.06), vec3(0.85, 0.09, 0.08), uArc);
    col += ringCore * thinRing * (0.95 + 0.12 * sin(uTime * 1.1));
    col += ringCore * runeBand * (0.16 + 0.18 * uArc);
    col += haloCol * outerHalo * 0.19;

    // Thin vertical burning ember slit inside eclipse core as abyss intensifies
    float slit = exp(-pow((dir.x - sunDir.x) * 88.0, 2.0)) * smoothstep(eclipseEdge + 0.002, eclipseEdge + 0.007, d);
    col += mix(vec3(1.5, 0.65, 0.15), vec3(2.4, 0.28, 0.12), uArc) * slit * (0.12 + uArc * 0.68);

    // Distant deep-crimson lightning flicker during intense waves
    float flash = pow(max(0.0, sin(uTime * 1.7 + sin(uTime * 3.9))), 30.0) * (0.2 + uArc * 0.8);
    col += vec3(0.36, 0.06, 0.07) * flash * smoothstep(0.22, 0.78, h) * 0.42;

    // Grounded dark crimson mist band right at horizon line
    float band = exp(-abs(dir.y) * 10.5);
    col += lowCol * band * 0.72;

    fragColor = vec4(col, 1.0);
}
"""

    const val FLOOR_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform mat4 uLightMVP;

out vec3 vWorldPos;
out vec3 vNormal;
out vec2 vUv;
out vec4 vShadowCoord;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    vShadowCoord = uLightMVP * wp;
    gl_Position = uViewProj * wp;
}
"""

    const val FLOOR_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec3 vNormal;
in vec2 vUv;
in vec4 vShadowCoord;
out vec4 fragColor;

uniform sampler2D uAlbedo;
uniform sampler2D uNormalHeight;
uniform sampler2D uRoughness;
uniform sampler2D uDetailNormal;
uniform sampler2D uShadowMap;

uniform vec3 uCamPos;
uniform vec3 uLightDir;
uniform vec3 uLightColor;
uniform vec3 uFogColor;
uniform float uTime;
uniform float uArc;
uniform float uArenaRadius;
uniform int uParallaxSteps;
uniform int uUseShadow;
uniform float uShadowSize;

uniform vec4 uRipples[4];      // xy = pos, z = radius, w = strength
uniform vec3 uRippleColors[4];
uniform vec4 uDecals[16];      // xy = pos, z = radius, w = alpha
uniform float uDecalKinds[16]; // 0 scorch, 1 elite ring, 2 ult seal

float sampleShadow(vec4 sc, float ndl) {
    if (uUseShadow == 0) return 1.0;
    vec3 proj = sc.xyz / max(0.0001, sc.w);
    proj = proj * 0.5 + 0.5;
    if (proj.z > 1.0 || proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0) return 1.0;
    float bias = max(0.003 * (1.0 - ndl), 0.0012);
    float texel = 1.0 / max(1.0, uShadowSize);
    float s = 0.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-texel, -texel)).r) ? 0.0 : 1.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( texel, -texel)).r) ? 0.0 : 1.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-texel,  texel)).r) ? 0.0 : 1.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( texel,  texel)).r) ? 0.0 : 1.0;
    return s * 0.25;
}

void main() {
    vec3 toCam = uCamPos - vWorldPos;
    float dist = length(toCam);
    vec3 V = toCam / max(0.0001, dist);
    vec3 N0 = normalize(vNormal);

    // Distance-culled Steep Parallax Occlusion Mapping (huge FPS win on distant tiles!)
    vec2 uv = vWorldPos.xz * 0.16;
    if (N0.y > 0.6 && uParallaxSteps > 1 && dist < 17.0) {
        int steps = dist < 9.0 ? uParallaxSteps : max(2, uParallaxSteps / 2);
        vec2 pDir = V.xz / max(0.32, V.y);
        float layerDepth = 1.0 / float(steps);
        float curDepth = 0.0;
        vec2 dUv = pDir * 0.042 * layerDepth;
        vec2 curUv = uv;
        float h = 1.0 - texture(uNormalHeight, curUv).a;
        for (int i = 0; i < 6; i++) {
            if (i >= steps || curDepth >= h) break;
            curUv -= dUv;
            h = 1.0 - texture(uNormalHeight, curUv).a;
            curDepth += layerDepth;
        }
        uv = curUv;
    }

    // Linearize sRGB albedo -> kills washed-out pale grey-blue floor completely!
    vec3 albedo = pow(max(texture(uAlbedo, uv).rgb, vec3(0.0001)), vec3(2.2));
    vec3 nSample = texture(uNormalHeight, uv).rgb * 2.0 - 1.0;
    vec3 dSample = texture(uDetailNormal, vWorldPos.xz * 1.15).rgb * 2.0 - 1.0;
    vec3 roughData = texture(uRoughness, uv).rgb;
    float roughness = clamp(roughData.r, 0.08, 0.95);
    float crackMask = roughData.g;
    float ao = mix(0.28, 1.0, roughData.b);

    vec3 N = normalize(vec3(
        nSample.x * 0.92 + dSample.x * 0.36,
        1.0,
        nSample.y * 0.92 + dSample.y * 0.36
    ));
    if (N0.y < 0.6) N = N0;

    // Sharp wet-obsidian PBR GGX-inspired lighting
    vec3 L = normalize(uLightDir);
    vec3 H = normalize(L + V);
    float ndl = max(dot(N, L), 0.0);
    float ndv = max(dot(N, V), 0.02);
    float ndh = max(dot(N, H), 0.0);
    float specPow = mix(112.0, 14.0, roughness * roughness);
    float spec = pow(ndh, specPow) * mix(1.65, 0.14, roughness);
    float fresnel = pow(1.0 - ndv, 4.2);
    float shadow = sampleShadow(vShadowCoord, ndl);

    // Dark obsidian hemisphere + crisp wet puddle glints tinted crimson/gold
    vec3 envSky = mix(vec3(0.052, 0.030, 0.046), vec3(0.16, 0.030, 0.024), uArc);
    vec3 ambient = albedo * (0.20 + envSky * 0.88) * ao;
    vec3 diffuse = albedo * uLightColor * ndl * mix(0.22, 1.0, shadow) * 1.15;
    float puddleWet = smoothstep(0.32, 0.08, roughness);
    vec3 specular = uLightColor * spec * shadow * (1.15 + puddleWet * 0.65)
                  + envSky * fresnel * mix(1.35, 0.12, roughness);
    vec3 col = ambient + diffuse + specular;

    // Deep simmering molten-ember magma veins inside basalt cracks
    float emberPulse = 0.52 + 0.48 * sin(uTime * 1.9 + vWorldPos.x * 0.32 + vWorldPos.z * 0.28);
    col += mix(vec3(1.15, 0.28, 0.04), vec3(1.65, 0.16, 0.05), uArc) * crackMask * emberPulse * (0.22 + uArc * 0.32);

    // Diegetic 24-unit ritual boundary ring + engraved crimson-gold compass
    float rDist = length(vWorldPos.xz);
    float edgeGlow = smoothstep(uArenaRadius - 1.05, uArenaRadius - 0.12, rDist) *
                     (1.0 - smoothstep(uArenaRadius + 0.18, uArenaRadius + 0.72, rDist));
    float innerRing = exp(-abs(rDist - 12.0) * 11.0);
    float runes = 0.62 + 0.38 * sin(atan(vWorldPos.z, vWorldPos.x) * 16.0 + uTime * 0.55);
    col += mix(vec3(1.45, 0.52, 0.10), vec3(1.85, 0.18, 0.12), uArc) * edgeGlow * (0.85 + 0.45 * runes);
    col += vec3(0.75, 0.18, 0.08) * innerRing * 0.32 * runes;

    // Living Abyss Floor reactive ripples (Bell / ULT)
    for (int i = 0; i < 4; i++) {
        float str = uRipples[i].w;
        if (str > 0.01) {
            float rd = length(vWorldPos.xz - uRipples[i].xy) - uRipples[i].z;
            float waveBand = exp(-rd * rd * 0.72);
            col += uRippleColors[i] * waveBand * str * 1.85;
        }
    }

    // Ring-buffered scorch / elite death / ULT decals with fast box reject
    for (int i = 0; i < 16; i++) {
        float a = uDecals[i].w;
        if (a > 0.01) {
            vec2 dv = vWorldPos.xz - uDecals[i].xy;
            float maxR = uDecals[i].z * 1.2;
            if (abs(dv.x) < maxR && abs(dv.y) < maxR) {
                float dd = length(dv) / max(0.1, uDecals[i].z);
                if (dd < 1.2) {
                    float kind = uDecalKinds[i];
                    if (kind < 0.5) {
                        col *= mix(1.0, 0.32, smoothstep(1.0, 0.15, dd) * a * 0.85);
                    } else if (kind < 1.5) {
                        float t = (dd - 0.78) * 7.0;
                        col += vec3(1.45, 0.24, 0.14) * exp(-t * t) * a * 1.25;
                    } else {
                        float t = (dd - 0.85) * 6.0;
                        col += vec3(1.35, 0.68, 0.18) * exp(-t * t) * a * 1.1;
                    }
                }
            }
        }
    }

    // Deep obsidian exponential fog
    float fog = 1.0 - exp(-pow(dist * 0.025, 1.65));
    col = mix(col, uFogColor, clamp(fog, 0.0, 0.94));

    fragColor = vec4(col, 1.0);
}
"""

    const val ARENA_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform float uTime;
uniform float uSwayAmount;

out vec3 vWorldPos;
out vec3 vNormal;
out vec2 vUv;

void main() {
    vec3 p = aPos;
    if (uSwayAmount > 0.001) {
        float w = aUv.y * aUv.y;
        p.z += sin(uTime * 1.9 + aPos.y * 0.65 + uModel[3][0]) * uSwayAmount * w;
        p.x += cos(uTime * 1.3 + aPos.y * 0.45) * uSwayAmount * 0.35 * w;
    }
    vec4 wp = uModel * vec4(p, 1.0);
    vWorldPos = wp.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    gl_Position = uViewProj * wp;
}
"""

    const val ARENA_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec3 vNormal;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uAlbedo;
uniform sampler2D uNormalHeight;
uniform sampler2D uDetailNormal;
uniform vec3 uCamPos;
uniform vec3 uLightDir;
uniform vec3 uLightColor;
uniform vec3 uFogColor;
uniform vec3 uTint;
uniform vec3 uEmissive;
uniform float uMetallic;

void main() {
    vec3 N0 = normalize(vNormal);
    vec3 toCam = uCamPos - vWorldPos;
    float dist = length(toCam);
    vec3 V = toCam / max(0.0001, dist);
    vec3 L = normalize(uLightDir);

    // Linearize sRGB albedo for true forged blackened iron & dark bronze!
    vec3 alb = pow(max(texture(uAlbedo, vUv * 2.0).rgb, vec3(0.0001)), vec3(2.2));
    vec3 det = texture(uDetailNormal, vUv * 6.0).rgb * 2.0 - 1.0;
    vec3 N = normalize(N0 + det * 0.22);

    float ndl = max(dot(N, L), 0.0);
    float ndv = max(dot(N, V), 0.02);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), mix(24.0, 84.0, uMetallic));
    float fresnel = pow(1.0 - ndv, 3.6);

    vec3 baseCol = alb * uTint;
    vec3 rimCol = mix(vec3(0.28, 0.08, 0.09), vec3(0.95, 0.42, 0.14), uMetallic);
    vec3 col = baseCol * (0.14 + uLightColor * ndl * 1.15)
             + uLightColor * spec * (0.18 + uMetallic * 0.92)
             + rimCol * fresnel * 0.28
             + uEmissive;

    float fog = 1.0 - exp(-pow(dist * 0.022, 1.55));
    col = mix(col, uFogColor, clamp(fog, 0.0, 0.93));

    fragColor = vec4(col, 1.0);
}
"""

    const val FLAME_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform float uTime;
uniform float uPhase;

out vec2 vUv;
out float vHeight;

void main() {
    vec3 p = aPos;
    float h = clamp(aUv.y, 0.0, 1.0);
    float w = h * h;
    p.x += sin(uTime * 8.5 + uPhase + p.y * 2.8) * 0.18 * w;
    p.z += cos(uTime * 7.2 + uPhase * 1.3 + p.y * 2.4) * 0.16 * w;
    p.y *= 0.90 + 0.18 * sin(uTime * 11.0 + uPhase * 2.1);
    vec4 wp = uModel * vec4(p, 1.0);
    vUv = aUv;
    vHeight = h;
    gl_Position = uViewProj * wp;
}
"""

    const val FLAME_FS = """#version 300 es
precision highp float;
in vec2 vUv;
in float vHeight;
out vec4 fragColor;

uniform float uTime;
uniform float uPhase;

void main() {
    float flicker = 0.72 + 0.28 * sin(uTime * 13.0 + uPhase + vUv.x * 12.56 + vHeight * 5.0);
    vec3 core = vec3(2.8, 1.95, 0.55);
    vec3 mid = vec3(2.15, 0.58, 0.08);
    vec3 tip = vec3(0.85, 0.08, 0.04);
    vec3 col = vHeight < 0.42
        ? mix(core, mid, vHeight / 0.42)
        : mix(mid, tip, (vHeight - 0.42) / 0.58);
    float alpha = smoothstep(0.0, 0.14, vHeight) * smoothstep(1.0, 0.18, vHeight) * flicker;
    fragColor = vec4(col * alpha * 1.35, 1.0);
}
"""

    const val ENEMY_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform float uTime;
uniform float uPulsePhase;
uniform float uTelegraph;

out vec3 vWorldPos;
out vec3 vLocalPos;
out vec3 vNormal;
out vec2 vUv;

void main() {
    float breathe = 1.0 + sin(uTime * 3.8 + uPulsePhase + aPos.y * 2.2) * 0.045;
    float charge = 1.0 + uTelegraph * 0.14;
    vec3 p = aPos * breathe * charge;
    vec4 wp = uModel * vec4(p, 1.0);
    vWorldPos = wp.xyz;
    vLocalPos = aPos;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    gl_Position = uViewProj * wp;
}
"""

    const val ENEMY_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec3 vLocalPos;
in vec3 vNormal;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uDetailNormal;
uniform vec3 uCamPos;
uniform vec3 uLightDir;
uniform vec3 uFogColor;
uniform vec3 uBaseColor;
uniform vec3 uRimColor;
uniform float uHpRatio;
uniform float uHitFlash;
uniform float uDissolve;
uniform float uTelegraph;
uniform int uStatusFlags;

float hash3(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(hash3(i + vec3(0,0,0)), hash3(i + vec3(1,0,0)), f.x),
            mix(hash3(i + vec3(0,1,0)), hash3(i + vec3(1,1,0)), f.x), f.y),
        mix(mix(hash3(i + vec3(0,0,1)), hash3(i + vec3(1,0,1)), f.x),
            mix(hash3(i + vec3(0,1,1)), hash3(i + vec3(1,1,1)), f.x), f.y),
        f.z
    );
}

void main() {
    float dn = noise3(vLocalPos * 4.5);
    if (uDissolve > 0.001 && dn < uDissolve) discard;

    vec3 det = texture(uDetailNormal, vUv * 4.0).rgb * 2.0 - 1.0;
    vec3 N = normalize(vNormal + det * 0.24);
    vec3 toCam = uCamPos - vWorldPos;
    float dist = length(toCam);
    vec3 V = toCam / max(0.0001, dist);
    vec3 L = normalize(uLightDir);
    float ndl = max(dot(N, L), 0.0);
    float ndv = max(dot(N, V), 0.02);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), 48.0);
    float rim = pow(1.0 - ndv, 2.25);

    vec3 col = uBaseColor * (0.16 + 0.88 * ndl) + vec3(1.05, 0.86, 0.72) * spec * 0.48 + uRimColor * rim * 1.48;

    // Glowing weakspot eye / core embers on upper torso/head facing forward
    float coreSpot = smoothstep(0.18, 0.78, vLocalPos.y) * smoothstep(0.08, 0.62, vLocalPos.z + 0.28);
    float innerCore = smoothstep(0.28, 0.72, vLocalPos.y) * smoothstep(0.22, 0.68, vLocalPos.z + 0.20);
    float tg = clamp(uTelegraph, 0.0, 1.0);
    float tgRamp = tg * tg;
    col += uRimColor * coreSpot * (0.46 + 1.15 * tg);
    col += vec3(2.85, 1.45, 0.35) * innerCore * tgRamp * 1.35;

    // Glowing molten magma cracks as HP drops
    float dmg = 1.0 - clamp(uHpRatio, 0.0, 1.0);
    float crackLine = smoothstep(0.62 - dmg * 0.32, 0.66 - dmg * 0.32, abs(dn - 0.5) * 2.0);
    col += vec3(2.1, 0.36, 0.08) * (1.0 - crackLine) * dmg * 1.65;

    // Escalating attack telegraph rim + core ignition
    vec3 tgTint = mix(vec3(2.4, 0.95, 0.18), vec3(2.8, 0.16, 0.18), tg);
    col += tgTint * tg * (0.48 + 0.85 * rim + 0.55 * coreSpot);

    // Status sigil rims
    if ((uStatusFlags & 2) != 0) col = mix(col, vec3(0.22, 0.72, 1.25), 0.36 * rim);
    if ((uStatusFlags & 4) != 0) col += vec3(1.65, 1.12, 0.22) * rim * 0.72;
    if ((uStatusFlags & 8) != 0) col += vec3(1.15, 0.42, 1.65) * rim * 0.85;

    col += vec3(2.4, 2.1, 1.75) * uHitFlash;

    if (uDissolve > 0.001) {
        float edge = 1.0 - smoothstep(uDissolve, uDissolve + 0.16, dn);
        col += vec3(2.6, 0.62, 0.12) * edge * 2.4;
    }

    float fog = 1.0 - exp(-pow(dist * 0.019, 1.7));
    col = mix(col, uFogColor, clamp(fog, 0.0, 0.72));

    fragColor = vec4(col, 1.0);
}
"""

    const val WEAPON_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uViewProj;

out vec3 vWorldPos;
out vec3 vLocalPos;
out vec3 vNormal;
out vec2 vUv;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vLocalPos = aPos;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    gl_Position = uViewProj * wp;
}
"""

    const val WEAPON_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec3 vLocalPos;
in vec3 vNormal;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uAlbedo;
uniform vec3 uCamPos;
uniform vec3 uFlashColor;
uniform float uFlashStrength;
uniform float uBloodEmber;
uniform float uUltCharge;
uniform vec3 uClassColor;

void main() {
    vec3 N = normalize(vNormal);
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 L = normalize(vec3(0.45, 0.85, 0.52));
    vec3 H = normalize(L + V);
    float ndl = max(dot(N, L), 0.0);
    float ndv = max(dot(N, V), 0.04);
    float rim = pow(1.0 - ndv, 2.5);
    float spec = pow(max(dot(N, H), 0.0), 56.0);

    // Dark forged obsidian-steel + engraved aged bronze sheen (never blown-out yellow)
    vec3 texLin = pow(max(texture(uAlbedo, vUv * 2.2).rgb, vec3(0.0001)), vec3(2.2));
    vec3 steel = texLin * vec3(0.28, 0.22, 0.19) + vec3(0.035, 0.030, 0.038);

    vec3 col = steel * (0.24 + ndl * 1.10)
             + vec3(0.95, 0.70, 0.42) * spec * 0.52
             + vec3(0.75, 0.24, 0.12) * rim * 0.34;

    // Reactive muzzle/bell light bounce (subtle metallic reflection, keeps silhouette crisp)
    float flashClamp = min(uFlashStrength, 1.0);
    col += uFlashColor * flashClamp * (0.18 + rim * 0.78);

    // Glowing Blood Ember veins along barrel edges
    float barrelMask = smoothstep(-0.08, -0.55, vLocalPos.z);
    col += vec3(1.55, 0.38, 0.08) * rim * (0.22 + uBloodEmber * 1.15) * (0.45 + 0.55 * barrelMask);

    // Etched ULT rune glow pulsing along top spine & barrel tip
    float runeReady = uUltCharge >= 0.99 ? 1.55 : uUltCharge * 0.72;
    float spineMask = smoothstep(0.03, 0.11, vLocalPos.y) * smoothstep(0.08, -0.45, vLocalPos.z);
    col += uClassColor * runeReady * (spineMask * 0.78 + rim * barrelMask * 0.48);

    fragColor = vec4(col, 1.0);
}
"""

    const val EMISSIVE_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
uniform mat4 uModel;
uniform mat4 uViewProj;
out vec3 vWorldPos;
out vec3 vNormal;
void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    gl_Position = uViewProj * wp;
}
"""

    const val EMISSIVE_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec3 vNormal;
out vec4 fragColor;
uniform vec3 uCamPos;
uniform vec4 uColor;
void main() {
    vec3 N = normalize(vNormal);
    vec3 V = normalize(uCamPos - vWorldPos);
    float ndv = max(dot(N, V), 0.04);
    float core = pow(ndv, 1.75);
    float rim = pow(1.0 - ndv, 2.1);
    vec3 innerCol = uColor.rgb * (0.68 + core * 0.78) + vec3(0.26, 0.22, 0.18) * core * core;
    vec3 rimCol = uColor.rgb * rim * 0.85;
    fragColor = vec4(innerCol + rimCol, uColor.a);
}
"""

    const val SHAFT_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;
uniform mat4 uModel;
uniform mat4 uViewProj;
out vec3 vNormal;
out vec2 vUv;
out vec3 vWorldPos;
void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    gl_Position = uViewProj * wp;
}
"""

    const val SHAFT_FS = """#version 300 es
precision highp float;
in vec3 vNormal;
in vec2 vUv;
in vec3 vWorldPos;
out vec4 fragColor;
uniform vec3 uCamPos;
uniform vec3 uColor;
uniform float uAlpha;
void main() {
    vec3 V = normalize(uCamPos - vWorldPos);
    float edge = pow(abs(dot(normalize(vNormal), V)), 2.2);
    float fadeY = smoothstep(0.0, 0.25, vUv.y) * smoothstep(1.0, 0.12, vUv.y);
    fragColor = vec4(uColor * edge * fadeY * uAlpha, 1.0);
}
"""

    const val QUAD_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 2) in vec2 aUv;
out vec2 vUv;
void main() {
    vUv = aUv;
    gl_Position = vec4(aPos.xy, 0.0, 1.0);
}
"""

    // Tight high threshold so ONLY flames, eclipse ring, projectiles & molten cracks bloom!
    const val BLOOM_EXTRACT_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uTex;
void main() {
    vec3 c = texture(uTex, vUv).rgb;
    float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float soft = smoothstep(1.15, 2.25, lum);
    fragColor = vec4(c * soft, 1.0);
}
"""

    const val BLOOM_BLUR_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uTex;
uniform vec2 uDir;
void main() {
    vec3 sum = texture(uTex, vUv).rgb * 0.227027;
    sum += texture(uTex, vUv + uDir * 1.55).rgb * 0.316216;
    sum += texture(uTex, vUv - uDir * 1.55).rgb * 0.316216;
    sum += texture(uTex, vUv + uDir * 3.65).rgb * 0.070270;
    sum += texture(uTex, vUv - uDir * 3.65).rgb * 0.070270;
    fragColor = vec4(sum, 1.0);
}
"""

    const val COMPOSITE_ACES_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uScene;
uniform sampler2D uBloom;
uniform vec2 uTexelSize;
uniform float uBloomStrength;
uniform float uHdrEnabled;
uniform float uTime;
uniform float uShockwave;
uniform float uAberration;
uniform float uCriticalHealth;
uniform float uDamageDistort;
uniform float uSpeedPulse;
uniform float uDamageFlash;
uniform float uPerfectDash;
uniform float uParryFlash;
uniform float uFxaa;
uniform float uGrayscale;

vec3 acesFilm(vec3 x) {
    const float a = 2.51;
    const float b = 0.03;
    const float c = 2.43;
    const float d = 0.59;
    const float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

float grain(vec2 uv) {
    return fract(sin(dot(uv * 1024.0, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
}

float hash1(float n) {
    return fract(sin(n) * 43758.5453123);
}

vec3 sampleFxaa(vec2 uv) {
    vec3 cM = texture(uScene, uv).rgb;
    if (uFxaa < 0.5) return cM;
    vec3 cN = texture(uScene, uv + vec2(0.0, uTexelSize.y)).rgb;
    vec3 cS = texture(uScene, uv - vec2(0.0, uTexelSize.y)).rgb;
    vec3 cE = texture(uScene, uv + vec2(uTexelSize.x, 0.0)).rgb;
    vec3 cW = texture(uScene, uv - vec2(uTexelSize.x, 0.0)).rgb;
    float lM = dot(cM, vec3(0.299, 0.587, 0.114));
    float lMax = max(lM, max(max(dot(cN, vec3(0.3)), dot(cS, vec3(0.3))), max(dot(cE, vec3(0.3)), dot(cW, vec3(0.3)))));
    float lMin = min(lM, min(min(dot(cN, vec3(0.3)), dot(cS, vec3(0.3))), min(dot(cE, vec3(0.3)), dot(cW, vec3(0.3)))));
    if (lMax - lMin < 0.09) return cM;
    return (cM * 0.48 + (cN + cS + cE + cW) * 0.13);
}

void main() {
    vec2 center = vUv - 0.5;
    float dist = length(center);
    vec2 dir = dist > 0.0001 ? center / dist : vec2(0.0);
    float edgeMask = smoothstep(0.24, 0.85, dist);
    float outerMask = smoothstep(0.14, 0.78, dist);

    // Double-beat systolic/diastolic heartbeat waveform (~1.15 Hz) during critical health
    float beatPhase = fract(uTime * 1.15);
    float b1 = max(0.0, 1.0 - abs(beatPhase - 0.14) * 9.0);
    float b2 = max(0.0, 1.0 - abs(beatPhase - 0.34) * 11.0);
    float hb = b1 * b1 + 0.65 * b2 * b2;
    float critPulse = uCriticalHealth * (0.28 + 0.72 * hb);

    // Radial shockwave + critical heartbeat barrel warp + peripheral wobble
    float waveOffset = uShockwave * 0.018 * sin(dist * 26.0 - (1.0 - uShockwave) * 14.0) * (1.0 - dist);
    float barrelWarp = (critPulse * 0.032 + uDamageDistort * 0.048) * dist * dist;
    float critRipple = critPulse * 0.0055 * sin(dist * 18.0 - uTime * 9.0) * outerMask;

    // Edge-weighted horizontal signal-tear distortion during heavy damage hits
    float sliceId = floor(vUv.y * 28.0 + uTime * 3.0);
    float sliceNoise = hash1(sliceId + floor(uTime * 22.0) * 17.3) - 0.5;
    float sliceMask = step(0.62, hash1(sliceId * 3.17 + floor(uTime * 18.0) * 9.1));
    float tearX = sliceNoise * sliceMask * uDamageDistort * uDamageDistort * 0.032 * outerMask;

    vec2 uv = clamp(vUv + dir * (waveOffset + barrelWarp + critRipple) + vec2(tearX, 0.0), 0.001, 0.999);

    // Dynamic spectral chromatic aberration (clean center crosshair, strong edges)
    float caBase = uAberration * 0.0075
                 + uDamageDistort * 0.0145
                 + critPulse * 0.0095
                 + uSpeedPulse * 0.003
                 + uPerfectDash * 0.0035;
    float ca = caBase * (0.35 + 1.15 * dist) * dist;
    vec2 caDir = dir + vec2(tearX * 4.5, 0.0);

    vec3 col;
    if (ca > 0.0022) {
        // 5-tap spectral dispersion during heavy hits / critical health for rich prism fringing
        vec3 cR  = sampleFxaa(clamp(uv + caDir * (ca * 1.35), 0.001, 0.999));
        vec3 cRO = sampleFxaa(clamp(uv + caDir * (ca * 0.65), 0.001, 0.999));
        vec3 cG  = sampleFxaa(uv);
        vec3 cCB = sampleFxaa(clamp(uv - caDir * (ca * 0.65), 0.001, 0.999));
        vec3 cB  = sampleFxaa(clamp(uv - caDir * (ca * 1.35), 0.001, 0.999));
        col.r = cR.r * 0.68 + cRO.r * 0.32;
        col.g = cG.g * 0.60 + (cRO.g + cCB.g) * 0.20;
        col.b = cB.b * 0.68 + cCB.b * 0.32;
    } else if (ca > 0.0003) {
        col.r = sampleFxaa(clamp(uv + caDir * ca, 0.001, 0.999)).r;
        col.g = sampleFxaa(uv).g;
        col.b = sampleFxaa(clamp(uv - caDir * ca, 0.001, 0.999)).b;
    } else {
        col = sampleFxaa(uv);
    }

    vec3 bloom = texture(uBloom, uv).rgb * uBloomStrength;
    col += bloom;

    // Moody dark-fantasy exposure before single ACES + sRGB encode
    if (uHdrEnabled > 0.5) {
        col = acesFilm(col * 0.94);
    } else {
        col = clamp((col * 0.92) / (col * 0.92 + vec3(1.0)), 0.0, 1.0);
    }

    // Brief peripheral desaturation on heavy damage / critical health to amplify crimson contrast
    float desatAmt = clamp((uDamageDistort * 0.45 + critPulse * 0.28) * edgeMask, 0.0, 0.55);
    float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(col, vec3(luma), desatAmt);

    // Deep obsidian vignette framing the arena action (tightens subtly on critical heartbeat)
    float vig = smoothstep(0.92 - critPulse * 0.14, 0.22 - critPulse * 0.04, dist);
    col *= mix(0.46 - critPulse * 0.10, 1.0, vig);
    float flashStrength = max(uDamageFlash, critPulse * 0.62);
    col = mix(col, col + vec3(0.58, 0.035, 0.045), flashStrength * edgeMask);
    col += vec3(0.18, 0.015, 0.025) * uDamageDistort * outerMask;
    col += vec3(0.14, 0.07, 0.05) * uSpeedPulse * smoothstep(0.38, 0.85, dist);
    col += vec3(0.08, 0.45, 0.52) * uPerfectDash * edgeMask * 0.65;
    col += vec3(0.42, 0.14, 0.28) * uParryFlash * edgeMask * 0.60;

    // Single linear -> sRGB gamma + subtle film grain against banding
    col = pow(clamp(col, 0.0, 1.0), vec3(1.0 / 2.2));
    col = clamp(col + grain(vUv) * (0.011 + uDamageDistort * 0.018), 0.0, 1.0);

    if (uGrayscale > 0.5) {
        float g = dot(col, vec3(0.2126, 0.7152, 0.0722));
        col = vec3(g);
    }

    fragColor = vec4(col, 1.0);
}
"""
}
