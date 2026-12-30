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

    vec3 col = mix(lowCol, highCol, pow(max(h, 0.0001), 0.42));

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
    float slit = exp(-pow(max(abs(dir.x - sunDir.x) * 88.0, 0.0001), 2.0)) * smoothstep(eclipseEdge + 0.002, eclipseEdge + 0.007, d);
    col += mix(vec3(1.5, 0.65, 0.15), vec3(2.4, 0.28, 0.12), uArc) * slit * (0.12 + uArc * 0.68);

    // Distant deep-crimson lightning flicker during intense waves
    float flash = pow(max(0.0001, sin(uTime * 1.7 + sin(uTime * 3.9))), 30.0) * (0.2 + uArc * 0.8);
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
uniform vec4 uDynLightPos[3];  // xyz = pos, w = radius
uniform vec4 uDynLightCol[3];  // rgb = HDR color, w = intensity factor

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
    float ndv = clamp(dot(N, V), 0.02, 0.9999);
    float ndh = max(dot(N, H), 0.0001);
    float specPow = mix(112.0, 14.0, roughness * roughness);
    float spec = pow(ndh, specPow) * mix(1.65, 0.14, roughness);
    float fresnel = pow(max(1.0 - ndv, 0.0001), 4.2);
    float shadow = sampleShadow(vShadowCoord, ndl);

    // Dark obsidian hemisphere + crisp wet puddle glints tinted crimson/gold
    vec3 envSky = mix(vec3(0.052, 0.030, 0.046), vec3(0.16, 0.030, 0.024), uArc);
    vec3 ambient = albedo * (0.20 + envSky * 0.88) * ao;
    vec3 diffuse = albedo * uLightColor * ndl * mix(0.22, 1.0, shadow) * 1.15;
    float puddleWet = smoothstep(0.32, 0.08, roughness);
    vec3 specular = uLightColor * spec * shadow * (1.15 + puddleWet * 0.65)
                  + envSky * fresnel * mix(1.35, 0.12, roughness);
    vec3 col = ambient + diffuse + specular;

    // Real-time dynamic point lights (weapon muzzle flash, impact blasts, shrines/Archon)
    for (int i = 0; i < 3; i++) {
        if (uDynLightCol[i].w > 0.005) {
            vec3 ld = uDynLightPos[i].xyz - vWorldPos;
            float d2 = dot(ld, ld);
            float rad = max(1.0, uDynLightPos[i].w);
            float att = clamp(1.0 - d2 / (rad * rad), 0.0, 1.0);
            att = att * att / (1.0 + d2 * 0.12);
            if (att > 0.001) {
                vec3 L2 = ld * inversesqrt(max(d2, 0.0001));
                float ndl2 = max(dot(N, L2), 0.0);
                vec3 H2 = normalize(L2 + V);
                float ndh2 = max(dot(N, H2), 0.0001);
                float spec2 = pow(ndh2, mix(96.0, 12.0, roughness * roughness)) * mix(1.85, 0.16, roughness);
                vec3 lCol = uDynLightCol[i].rgb * att;
                col += albedo * lCol * ndl2 * 1.45 + lCol * spec2 * (0.85 + puddleWet * 0.95);
            }
        }
    }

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
    float fog = 1.0 - exp(-pow(max(dist * 0.025, 0.0001), 1.65));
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
uniform vec4 uDynLightPos[3];
uniform vec4 uDynLightCol[3];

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
    float ndv = clamp(dot(N, V), 0.02, 0.9999);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0001), mix(24.0, 84.0, uMetallic));
    float fresnel = pow(max(1.0 - ndv, 0.0001), 3.6);

    vec3 baseCol = alb * uTint;
    vec3 rimCol = mix(vec3(0.28, 0.08, 0.09), vec3(0.95, 0.42, 0.14), uMetallic);
    vec3 col = baseCol * (0.14 + uLightColor * ndl * 1.15)
             + uLightColor * spec * (0.18 + uMetallic * 0.92)
             + rimCol * fresnel * 0.28
             + uEmissive;

    // Dynamic muzzle flash & explosion lighting on gothic pillars, arches, and obelisks
    for (int i = 0; i < 3; i++) {
        if (uDynLightCol[i].w > 0.005) {
            vec3 ld = uDynLightPos[i].xyz - vWorldPos;
            float d2 = dot(ld, ld);
            float rad = max(1.0, uDynLightPos[i].w);
            float att = clamp(1.0 - d2 / (rad * rad), 0.0, 1.0);
            att = att * att / (1.0 + d2 * 0.10);
            if (att > 0.001) {
                vec3 L2 = ld * inversesqrt(max(d2, 0.0001));
                float ndl2 = max(dot(N, L2), 0.0);
                vec3 H2 = normalize(L2 + V);
                float spec2 = pow(max(dot(N, H2), 0.0001), mix(24.0, 72.0, uMetallic));
                vec3 lCol = uDynLightCol[i].rgb * att;
                col += baseCol * lCol * ndl2 * 1.15 + lCol * spec2 * (0.28 + uMetallic * 0.72);
            }
        }
    }

    float fog = 1.0 - exp(-pow(max(dist * 0.022, 0.0001), 1.55));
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
uniform vec4 uDynLightPos[3];
uniform vec4 uDynLightCol[3];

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
    float ndv = clamp(dot(N, V), 0.02, 0.9999);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0001), 48.0);
    float rim = pow(max(1.0 - ndv, 0.0001), 2.25);

    vec3 col = uBaseColor * (0.16 + 0.88 * ndl) + vec3(1.05, 0.86, 0.72) * spec * 0.48 + uRimColor * rim * 1.48;

    // Dynamic muzzle flash & impact point lighting on horror carapace
    for (int i = 0; i < 3; i++) {
        if (uDynLightCol[i].w > 0.005) {
            vec3 ld = uDynLightPos[i].xyz - vWorldPos;
            float d2 = dot(ld, ld);
            float rad = max(1.0, uDynLightPos[i].w);
            float att = clamp(1.0 - d2 / (rad * rad), 0.0, 1.0);
            att = att * att / (1.0 + d2 * 0.14);
            if (att > 0.001) {
                vec3 L2 = ld * inversesqrt(max(d2, 0.0001));
                float ndl2 = max(dot(N, L2), 0.0);
                vec3 H2 = normalize(L2 + V);
                float spec2 = pow(max(dot(N, H2), 0.0001), 36.0);
                vec3 lCol = uDynLightCol[i].rgb * att;
                col += uBaseColor * lCol * ndl2 * 1.25 + lCol * spec2 * 0.45 + lCol * rim * 0.25;
            }
        }
    }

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

    float fog = 1.0 - exp(-pow(max(dist * 0.019, 0.0001), 1.7));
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
uniform float uAltCharge;
uniform float uRecoil;
uniform float uOverdrive;
uniform float uTime;
uniform vec3 uClassColor;

void main() {
    vec3 N = normalize(vNormal);
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 L = normalize(vec3(0.42, 0.88, 0.46));
    vec3 Lfill = normalize(vec3(-0.65, 0.25, 0.72));
    vec3 H = normalize(L + V);
    float ndl = max(dot(N, L), 0.0);
    float ndlFill = max(dot(N, Lfill), 0.0);
    float ndv = clamp(dot(N, V), 0.04, 0.9999);
    float rim = pow(max(1.0 - ndv, 0.0001), 2.35);
    float spec = pow(max(dot(N, H), 0.0001), 62.0);

    // Forged blackened obsidian-steel + engraved aged bronze sheen
    vec3 texLin = pow(max(texture(uAlbedo, vUv * 2.2).rgb, vec3(0.0001)), vec3(2.2));
    vec3 steel = texLin * vec3(0.26, 0.20, 0.18) + vec3(0.032, 0.028, 0.036);

    vec3 col = steel * (0.22 + ndl * 1.15 + ndlFill * 0.35)
             + vec3(0.98, 0.74, 0.44) * spec * 0.58
             + vec3(0.68, 0.22, 0.12) * rim * 0.36;

    // Reactive muzzle/bell light bounce strongly illuminating the barrel front
    float flashClamp = min(uFlashStrength, 1.45);
    float muzzleProximity = smoothstep(-0.08, -0.78, vLocalPos.z);
    col += uFlashColor * flashClamp * (0.20 + rim * 0.92 + muzzleProximity * 0.78);

    // Travelling arcane energy pulse along barrel conduits scaled by Overdrive tier & recoil
    float odScale = clamp((uOverdrive - 1.0) / 3.0, 0.0, 1.0);
    float barrelMask = smoothstep(-0.04, -0.68, vLocalPos.z);
    float railMask = smoothstep(0.055, 0.13, abs(vLocalPos.x));
    float conduitWave = 0.5 + 0.5 * sin(vLocalPos.z * 20.0 - uTime * (4.5 + odScale * 5.0));
    float heatGlow = (0.18 + uBloodEmber * 1.10 + uRecoil * 0.65 + odScale * 0.55);
    col += vec3(1.55, 0.38, 0.08) * rim * heatGlow * (0.35 + 0.65 * barrelMask);
    col += uClassColor * conduitWave * barrelMask * (0.14 + odScale * 0.52 + uRecoil * 0.36);

    // Alt-Fire readiness shimmer along side armor rails
    float altReady = uAltCharge >= 0.99 ? (0.82 + 0.26 * sin(uTime * 6.5)) : uAltCharge * 0.28;
    col += mix(uClassColor, vec3(0.32, 0.92, 1.15), 0.42) * railMask * altReady * (0.24 + 0.46 * rim);

    // Etched ULT rune glow pulsing along top spine & barrel tip
    float runeReady = uUltCharge >= 0.99 ? (1.45 + 0.35 * sin(uTime * 8.0)) : uUltCharge * 0.68;
    float spineMask = smoothstep(0.035, 0.115, vLocalPos.y) * smoothstep(0.10, -0.52, vLocalPos.z);
    col += uClassColor * runeReady * (spineMask * 0.85 + rim * barrelMask * 0.52);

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
    float ndv = clamp(dot(N, V), 0.04, 0.9999);
    float core = pow(ndv, 1.75);
    float rim = pow(max(1.0 - ndv, 0.0001), 2.1);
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
    float edge = pow(max(abs(dot(normalize(vNormal), V)), 0.0001), 2.2);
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

    // Dual-Kawase Downsample with 9-tap Karis-weighted soft HDR prefilter on pass 0
    const val BLOOM_DOWNSAMPLE_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uTex;
uniform vec2 uTexelSize;
uniform float uIsFirstPass;
uniform float uThreshold;
uniform float uKnee;
uniform float uFireBoost;

vec3 safeHdr(vec3 c) {
    c = mix(c, vec3(0.0), bvec3(isnan(c.r) || isinf(c.r), isnan(c.g) || isinf(c.g), isnan(c.b) || isinf(c.b)));
    return clamp(c, vec3(0.0), vec3(28.0));
}

vec3 prefilter(vec3 c) {
    float br = max(c.r, max(c.g, c.b));
    float thr = max(0.45, uThreshold - uFireBoost * 0.22);
    float knee = max(0.05, thr * uKnee);
    float soft = clamp(br - thr + knee, 0.0, 2.0 * knee);
    soft = (soft * soft) / max(0.0001, 4.0 * knee);
    float contrib = max(soft, br - thr) / max(br, 0.0001);
    // Slight eldritch highlight boost on intense shots without blowing out midtones
    return c * clamp(contrib, 0.0, 1.0) * (1.0 + uFireBoost * 0.20);
}

float karisWeight(vec3 c) {
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    return 1.0 / (1.0 + l * 0.28);
}

void main() {
    vec2 h = uTexelSize;
    vec3 c  = safeHdr(texture(uTex, vUv).rgb);
    vec3 tl = safeHdr(texture(uTex, vUv + vec2(-h.x,  h.y)).rgb);
    vec3 tr = safeHdr(texture(uTex, vUv + vec2( h.x,  h.y)).rgb);
    vec3 bl = safeHdr(texture(uTex, vUv + vec2(-h.x, -h.y)).rgb);
    vec3 br = safeHdr(texture(uTex, vUv + vec2( h.x, -h.y)).rgb);

    if (uIsFirstPass > 0.5) {
        // 9-tap Karis-averaged Dual-Kawase prefilter to suppress fireflies on intense cosmic flashes
        vec3 n = safeHdr(texture(uTex, vUv + vec2( 0.0,  h.y * 1.5)).rgb);
        vec3 s = safeHdr(texture(uTex, vUv + vec2( 0.0, -h.y * 1.5)).rgb);
        vec3 e = safeHdr(texture(uTex, vUv + vec2( h.x * 1.5, 0.0)).rgb);
        vec3 w = safeHdr(texture(uTex, vUv + vec2(-h.x * 1.5, 0.0)).rgb);

        c  = prefilter(c);
        tl = prefilter(tl); tr = prefilter(tr); bl = prefilter(bl); br = prefilter(br);
        n  = prefilter(n);  s  = prefilter(s);  e  = prefilter(e);  w  = prefilter(w);

        float wc  = karisWeight(c) * 4.0;
        float wd  = (karisWeight(tl) + karisWeight(tr) + karisWeight(bl) + karisWeight(br)) * 0.25;
        vec3 diag = (tl * karisWeight(tl) + tr * karisWeight(tr) + bl * karisWeight(bl) + br * karisWeight(br)) / max(0.0001, wd * 4.0);
        float wo  = (karisWeight(n) + karisWeight(s) + karisWeight(e) + karisWeight(w)) * 0.25;
        vec3 orth = (n * karisWeight(n) + s * karisWeight(s) + e * karisWeight(e) + w * karisWeight(w)) / max(0.0001, wo * 4.0);

        vec3 res = (c * wc + diag * 2.5 + orth * 1.5) / max(0.0001, wc + 4.0);
        fragColor = vec4(safeHdr(res), 1.0);
    } else {
        // Pure Dual-Kawase 5-tap downsample across pyramid mips
        vec3 res = (c * 4.0 + tl + tr + bl + br) * 0.125;
        fragColor = vec4(safeHdr(res), 1.0);
    }
}
"""

    // Dual-Kawase 8-tap Tent Upsample with Anamorphic Cosmic Flare & Spectral Mip Drift
    const val BLOOM_UPSAMPLE_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uLowTex;
uniform sampler2D uHighTex;
uniform vec2 uHalfPixel;
uniform float uScatter;
uniform float uHighWeight;
uniform float uAnamorphic;
uniform float uChromaDrift;

vec3 safeHdr(vec3 c) {
    c = mix(c, vec3(0.0), bvec3(isnan(c.r) || isinf(c.r), isnan(c.g) || isinf(c.g), isnan(c.b) || isinf(c.b)));
    return clamp(c, vec3(0.0), vec3(28.0));
}

void main() {
    // Anamorphic horizontal stretch gently widens cosmic blasts into eerie cathedral lens flares
    vec2 hp = vec2(uHalfPixel.x * (1.0 + clamp(uAnamorphic, 0.0, 1.25) * 0.72), uHalfPixel.y);

    vec3 up = vec3(0.0);
    up += safeHdr(texture(uLowTex, vUv + vec2(-hp.x * 2.0, 0.0)).rgb);
    up += safeHdr(texture(uLowTex, vUv + vec2( hp.x * 2.0, 0.0)).rgb);
    up += safeHdr(texture(uLowTex, vUv + vec2(0.0, -hp.y * 2.0)).rgb);
    up += safeHdr(texture(uLowTex, vUv + vec2(0.0,  hp.y * 2.0)).rgb);
    up += safeHdr(texture(uLowTex, vUv + vec2(-hp.x, -hp.y)).rgb) * 2.0;
    up += safeHdr(texture(uLowTex, vUv + vec2( hp.x, -hp.y)).rgb) * 2.0;
    up += safeHdr(texture(uLowTex, vUv + vec2(-hp.x,  hp.y)).rgb) * 2.0;
    up += safeHdr(texture(uLowTex, vUv + vec2( hp.x,  hp.y)).rgb) * 2.0;
    up *= (1.0 / 12.0);

    // Subtle cosmic-horror spectral halo split inside outer Kawase pyramid levels
    if (uChromaDrift > 0.001) {
        vec2 cShift = vec2(hp.x * (0.9 + uChromaDrift * 2.2), 0.0);
        float rEdge = safeHdr(texture(uLowTex, vUv + cShift).rgb).r;
        float bEdge = safeHdr(texture(uLowTex, vUv - cShift).rgb).b;
        up.r = mix(up.r, rEdge, clamp(uChromaDrift * 0.45, 0.0, 0.45));
        up.b = mix(up.b, bEdge, clamp(uChromaDrift * 0.48, 0.0, 0.48));
    }

    vec3 high = safeHdr(texture(uHighTex, vUv).rgb);
    vec3 combined = high * clamp(uHighWeight, 0.25, 0.72) + up * clamp(uScatter, 0.25, 0.98);
    fragColor = vec4(safeHdr(combined), 1.0);
}
"""

    // Dedicated Linear HDR Pass: Dual-Origin Cosmic-Horror Weapon Fire/Impact Shockwaves & 9-Tap Spectral Prism
    const val CHROMATIC_IMPACT_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uScene;
uniform vec2 uTexelSize;
uniform vec2 uImpactOrigin;
uniform vec2 uMuzzleOrigin;
uniform vec3 uImpactColor;
uniform vec3 uFireColor;
uniform float uWeaponImpact;
uniform float uImpactAge;
uniform float uWeaponFire;
uniform float uFireAberration;
uniform float uTime;
uniform float uShockwave;
uniform float uAberration;
uniform float uCriticalHealth;
uniform float uDamageDistort;
uniform float uSpeedPulse;
uniform float uPerfectDash;
uniform float uChromaticEnabled;
uniform float uChromaticIntensity;

float hash1(float n) {
    return fract(sin(n) * 43758.5453123);
}

vec3 safeHdr(vec3 c) {
    c = mix(c, vec3(0.0), bvec3(isnan(c.r) || isinf(c.r), isnan(c.g) || isinf(c.g), isnan(c.b) || isinf(c.b)));
    return clamp(c, vec3(0.0), vec3(32.0));
}

void main() {
    vec2 center = vUv - 0.5;
    float dist = length(center);
    vec2 dir = dist > 0.0001 ? center / dist : vec2(0.0);
    float outerMask = smoothstep(0.14, 0.78, dist);
    float crosshairGuard = smoothstep(0.055, 0.22, dist);

    // Double-beat systolic/diastolic heartbeat waveform (~1.15 Hz) during critical health
    float beatPhase = fract(uTime * 1.15);
    float b1 = max(0.0, 1.0 - abs(beatPhase - 0.14) * 9.0);
    float b2 = max(0.0, 1.0 - abs(beatPhase - 0.34) * 11.0);
    float hb = b1 * b1 + 0.65 * b2 * b2;
    float critPulse = uCriticalHealth * (0.28 + 0.72 * hb);

    // 1. Projected 3D Weapon Impact Double-Harmonic Shockwave & Reality-Tear Swirl
    float impStr = clamp(uWeaponImpact, 0.0, 1.40);
    float impProg = clamp(uImpactAge * 2.35, 0.0, 1.0);
    vec2 impDelta = vUv - uImpactOrigin;
    float impDist = length(impDelta);
    vec2 impDir = impDist > 0.0001 ? impDelta / impDist : dir;
    float impAngle = atan(impDelta.y, impDelta.x);
    float voidSerrate = 1.0 + 0.16 * sin(impAngle * 7.0 + uTime * 13.0) * smoothstep(0.25, 0.9, impStr);

    float shockRadius = mix(0.04, 0.78, impProg) * voidSerrate;
    float shockBand = exp(-pow((impDist - shockRadius) * 10.5, 2.0)) * impStr;
    float echoRadius = mix(0.02, 0.56, max(0.0, impProg - 0.10)) * (2.0 - voidSerrate * 0.98);
    float echoBand = exp(-pow((impDist - echoRadius) * 14.0, 2.0)) * impStr * 0.55;
    float totalRing = shockBand + echoBand;
    float shockRipple = (shockBand * 0.021 * sin((impDist - shockRadius) * 32.0)
                       - echoBand * 0.011 * sin((impDist - echoRadius) * 42.0))
                       * smoothstep(0.015, 0.12, impDist);

    // 2. Cosmic-Horror Weapon Fire Muzzle Blast Pulse (emanates from bottom-right barrel)
    float fireStr = clamp(uWeaponFire, 0.0, 1.50);
    vec2 muzDelta = vUv - uMuzzleOrigin;
    float muzDist = length(muzDelta);
    vec2 muzDir = muzDist > 0.0001 ? muzDelta / muzDist : dir;
    float muzBlast = exp(-muzDist * 3.1) * fireStr;
    float muzRipple = muzBlast * 0.0075 * sin(muzDist * 28.0 - uTime * 36.0) * crosshairGuard;

    // 3. Global shockwave + critical heartbeat barrel warp + subtle eldritch edge swirl
    float waveOffset = uShockwave * 0.016 * sin(dist * 26.0 - (1.0 - uShockwave) * 14.0) * (1.0 - dist);
    float barrelWarp = (critPulse * 0.030 + uDamageDistort * 0.046 + fireStr * 0.007) * dist * dist;
    float critRipple = critPulse * 0.005 * sin(dist * 18.0 - uTime * 9.0) * outerMask;

    // Edge-weighted horizontal void-tear distortion during heavy damage, detonations, or heavy gun blasts
    float sliceId = floor(vUv.y * 34.0 + uTime * 3.2);
    float sliceNoise = hash1(sliceId + floor(uTime * 24.0) * 17.3) - 0.5;
    float sliceMask = step(0.62, hash1(sliceId * 3.17 + floor(uTime * 19.0) * 9.1));
    float tearAmt = uDamageDistort * uDamageDistort * 0.030 + shockBand * 0.013 + fireStr * 0.0042;
    float tearX = sliceNoise * sliceMask * tearAmt * outerMask;

    vec2 uv = clamp(
        vUv + dir * (waveOffset + barrelWarp + critRipple)
            + impDir * shockRipple
            + muzDir * muzRipple
            + vec2(tearX, 0.0),
        0.001,
        0.999
    );

    // 4. Dual-Origin Spectral Chromatic Aberration (center reticle stays sharp when not firing/hit)
    float caLens = (uAberration * 0.0072 + uDamageDistort * 0.0145 + critPulse * 0.0094
                  + uSpeedPulse * 0.0030 + uPerfectDash * 0.0032 + uFireAberration * 0.0056)
                 * (0.28 + 1.22 * dist) * dist;
    float caImpact = impStr * (0.0045 * dist + 0.0185 * totalRing);
    float caMuzzle = uFireAberration * (0.0038 * crosshairGuard + 0.0115 * muzBlast);
    vec2 caVec = dir * caLens + impDir * caImpact + muzDir * caMuzzle + vec2(tearX * 4.5, 0.0);
    if (uChromaticEnabled < 0.5) {
        caVec = vec2(0.0);
    } else {
        caVec *= clamp(uChromaticIntensity, 0.0, 3.0);
    }
    float caMag = length(caVec);

    vec3 col;
    if (caMag > 0.0022) {
        // 9-tap cosmic spectral prism (Crimson -> Amber -> Gold -> Emerald -> Cyan -> Violet)
        vec3 s0 = safeHdr(texture(uScene, clamp(uv + caVec * 1.65, 0.001, 0.999)).rgb);
        vec3 s1 = safeHdr(texture(uScene, clamp(uv + caVec * 1.24, 0.001, 0.999)).rgb);
        vec3 s2 = safeHdr(texture(uScene, clamp(uv + caVec * 0.82, 0.001, 0.999)).rgb);
        vec3 s3 = safeHdr(texture(uScene, clamp(uv + caVec * 0.41, 0.001, 0.999)).rgb);
        vec3 s4 = safeHdr(texture(uScene, uv).rgb);
        vec3 s5 = safeHdr(texture(uScene, clamp(uv - caVec * 0.41, 0.001, 0.999)).rgb);
        vec3 s6 = safeHdr(texture(uScene, clamp(uv - caVec * 0.82, 0.001, 0.999)).rgb);
        vec3 s7 = safeHdr(texture(uScene, clamp(uv - caVec * 1.24, 0.001, 0.999)).rgb);
        vec3 s8 = safeHdr(texture(uScene, clamp(uv - caVec * 1.65, 0.001, 0.999)).rgb);

        col.r = s0.r * 0.30 + s1.r * 0.30 + s2.r * 0.22 + s3.r * 0.10 + s8.r * 0.08;
        col.g = s2.g * 0.10 + s3.g * 0.22 + s4.g * 0.36 + s5.g * 0.22 + s6.g * 0.10;
        col.b = s8.b * 0.30 + s7.b * 0.30 + s6.b * 0.22 + s5.b * 0.10 + s0.b * 0.08;
    } else if (caMag > 0.00022) {
        // 3-tap crisp RGB lens fringe for subtle rapid fire / motion
        col.r = safeHdr(texture(uScene, clamp(uv + caVec, 0.001, 0.999)).rgb).r;
        col.g = safeHdr(texture(uScene, uv).rgb).g;
        col.b = safeHdr(texture(uScene, clamp(uv - caVec, 0.001, 0.999)).rgb).b;
    } else {
        col = safeHdr(texture(uScene, uv).rgb);
    }

    // 5. Eldritch prismatic rim sheen along impact shockwaves & muzzle flash halo
    if (totalRing > 0.02) {
        float lum = dot(col, vec3(0.2126, 0.7152, 0.0722));
        vec3 eldritchTint = mix(uImpactColor, vec3(0.88, 0.18, 1.22), 0.36);
        col += eldritchTint * totalRing * (0.14 + 0.18 * clamp(lum, 0.0, 1.0));
    }
    if (muzBlast > 0.03) {
        vec3 fireTint = mix(uFireColor, vec3(1.1, 0.24, 0.85), 0.22);
        col += fireTint * muzBlast * 0.085;
    }

    fragColor = vec4(safeHdr(col), 1.0);
}
"""

    // Final Pass: Dual-Kawase Bloom + Anamorphic Halo Composite + FXAA + ACES Filmic Tone Mapping + Vignette + Gamma
    const val COMPOSITE_ACES_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uScene;
uniform sampler2D uBloom;
uniform vec2 uTexelSize;
uniform vec2 uImpactOrigin;
uniform vec2 uMuzzleOrigin;
uniform vec3 uImpactColor;
uniform vec3 uFireColor;
uniform float uBloomStrength;
uniform float uWeaponImpact;
uniform float uWeaponFire;
uniform float uHdrEnabled;
uniform float uTime;
uniform float uCriticalHealth;
uniform float uDamageDistort;
uniform float uSpeedPulse;
uniform float uDamageFlash;
uniform float uPerfectDash;
uniform float uParryFlash;
uniform float uFxaa;
uniform float uGrayscale;
uniform float uFilmGrainEnabled;
uniform float uFilmGrainIntensity;
uniform float uMotionBlurEnabled;
uniform float uMotionBlurIntensity;
uniform vec2 uMotionVector;
uniform float uAcesExposure;
uniform float uAcesContrast;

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

vec3 sampleSceneFxaa(vec2 uv) {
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
    float edgeMask = smoothstep(0.24, 0.85, dist);
    float outerMask = smoothstep(0.14, 0.78, dist);

    float beatPhase = fract(uTime * 1.15);
    float b1 = max(0.0, 1.0 - abs(beatPhase - 0.14) * 9.0);
    float b2 = max(0.0, 1.0 - abs(beatPhase - 0.34) * 11.0);
    float hb = b1 * b1 + 0.65 * b2 * b2;
    float critPulse = uCriticalHealth * (0.28 + 0.72 * hb);

    vec3 col = sampleSceneFxaa(vUv);

    // Dynamic camera and velocity motion blur
    if (uMotionBlurEnabled > 0.5) {
        vec2 mVec = clamp(uMotionVector * uMotionBlurIntensity, vec2(-0.035), vec2(0.035));
        if (length(mVec) > 0.0006) {
            vec3 mb = col * 0.40;
            mb += texture(uScene, clamp(vUv - mVec * 0.75, 0.001, 0.999)).rgb * 0.20;
            mb += texture(uScene, clamp(vUv - mVec * 0.35, 0.001, 0.999)).rgb * 0.20;
            mb += texture(uScene, clamp(vUv + mVec * 0.35, 0.001, 0.999)).rgb * 0.10;
            mb += texture(uScene, clamp(vUv + mVec * 0.75, 0.001, 0.999)).rgb * 0.10;
            col = mb;
        }
    }

    // Dual-Kawase bloom with spectral weapon-fire/impact halo shift & horizontal anamorphic streak
    float impStr = clamp(uWeaponImpact, 0.0, 1.40);
    float fireStr = clamp(uWeaponFire, 0.0, 1.50);
    if (uBloomStrength > 0.001) {
        vec2 impDelta = vUv - uImpactOrigin;
        float impDist = length(impDelta);
        vec2 impDir = impDist > 0.0001 ? impDelta / impDist : (dist > 0.0001 ? center / dist : vec2(0.0));
        vec2 muzDelta = vUv - uMuzzleOrigin;
        float muzDist = length(muzDelta);
        vec2 muzDir = muzDist > 0.0001 ? muzDelta / muzDist : impDir;

        float bloomShift = impStr * 0.0072 * (0.35 + impDist) + fireStr * 0.0038 * (0.25 + exp(-muzDist * 2.5));
        vec2 shiftVec = impDir * (bloomShift * 0.72) + muzDir * (fireStr * 0.0028);

        vec3 bloom;
        if (length(shiftVec) > 0.00035) {
            bloom.r = texture(uBloom, clamp(vUv + shiftVec, 0.001, 0.999)).r;
            bloom.g = texture(uBloom, vUv).g;
            bloom.b = texture(uBloom, clamp(vUv - shiftVec, 0.001, 0.999)).b;
        } else {
            bloom = texture(uBloom, vUv).rgb;
        }

        // Subtle horizontal cosmic anamorphic flare across high-intensity strikes & shots
        float streakImp = impStr * exp(-abs(impDelta.y) * 19.0) * exp(-abs(impDelta.x) * 2.4);
        float streakMuz = fireStr * exp(-abs(muzDelta.y) * 24.0) * exp(-abs(muzDelta.x) * 3.1);
        bloom += uImpactColor * (impStr * 0.065 * exp(-impDist * 4.2) + streakImp * 0.14);
        bloom += uFireColor * (fireStr * 0.045 * exp(-muzDist * 4.8) + streakMuz * 0.09);

        col += bloom * uBloomStrength;
    }

    // Moody dark-fantasy exposure before single ACES + sRGB encode
    col *= clamp(uAcesExposure, 0.4, 2.5);
    if (uHdrEnabled > 0.5) {
        col = acesFilm(col * 0.95);
    } else {
        col = clamp((col * 0.93) / (col * 0.93 + vec3(1.0)), 0.0, 1.0);
    }
    if (abs(uAcesContrast - 1.0) > 0.02) {
        col = clamp(pow(col, vec3(clamp(uAcesContrast, 0.5, 2.0))), 0.0, 1.0);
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
    col += uFireColor * fireStr * edgeMask * 0.035;
    col += vec3(0.14, 0.07, 0.05) * uSpeedPulse * smoothstep(0.38, 0.85, dist);
    col += vec3(0.08, 0.45, 0.52) * uPerfectDash * edgeMask * 0.65;
    col += vec3(0.42, 0.14, 0.28) * uParryFlash * edgeMask * 0.60;

    // Single linear -> sRGB gamma + subtle film grain against banding
    col = pow(clamp(col, 0.0, 1.0), vec3(1.0 / 2.2));
    if (uFilmGrainEnabled > 0.5) {
        float gAmount = (0.011 + uDamageDistort * 0.018 + impStr * 0.008) * clamp(uFilmGrainIntensity, 0.0, 2.5);
        col = clamp(col + grain(vUv + fract(uTime * 13.7)) * gAmount, 0.0, 1.0);
    }

    if (uGrayscale > 0.5) {
        float g = dot(col, vec3(0.2126, 0.7152, 0.0722));
        col = vec3(g);
    }

    fragColor = vec4(col, 1.0);
}
"""
}
