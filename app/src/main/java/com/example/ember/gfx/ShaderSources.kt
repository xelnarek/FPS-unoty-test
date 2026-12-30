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
uniform float uArc; // 0 basalt -> 0.5 copper -> 1 blood eclipse
uniform float uIsCathedral;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

void main() {
    vec4 ndc = vec4(vUv * 2.0 - 1.0, 1.0, 1.0);
    vec4 world = uInvViewProj * ndc;
    vec3 dir = normalize(world.xyz / max(0.0001, world.w));

    float h = clamp(dir.y * 0.5 + 0.5, 0.0, 1.0);
    vec3 coldLow = vec3(0.035, 0.045, 0.085);
    vec3 coldHigh = vec3(0.012, 0.018, 0.038);
    vec3 copperLow = vec3(0.14, 0.068, 0.032);
    vec3 copperHigh = vec3(0.025, 0.020, 0.042);
    vec3 bloodLow = vec3(0.22, 0.032, 0.045);
    vec3 bloodHigh = vec3(0.028, 0.010, 0.022);

    vec3 lowCol = uArc < 0.5
        ? mix(coldLow, copperLow, uArc * 2.0)
        : mix(copperLow, bloodLow, (uArc - 0.5) * 2.0);
    vec3 highCol = uArc < 0.5
        ? mix(coldHigh, copperHigh, uArc * 2.0)
        : mix(copperHigh, bloodHigh, (uArc - 0.5) * 2.0);

    vec3 col = mix(lowCol, highCol, pow(h, 0.65));

    // Distant cosmic eclipse ring + swirling nebula behind the horizon
    vec3 sunDir = normalize(vec3(0.18, 0.34, -0.92));
    float d = dot(dir, sunDir);
    float angle = atan(dir.y - 0.34, dir.x - 0.18);
    float nebula = 0.5 + 0.5 * sin(angle * 7.0 + uTime * 0.45 + dir.z * 4.0) * sin(angle * 3.0 - uTime * 0.25);
    float corona = smoothstep(0.84, 0.985, d) * (1.0 - smoothstep(0.988, 0.996, d));
    float ring = smoothstep(0.955, 0.985, d) * (1.0 - smoothstep(0.987, 0.996, d));
    vec3 eclipseCol = mix(vec3(0.62, 0.32, 0.98), vec3(1.65, 0.28, 0.18), uArc);
    col += eclipseCol * ring * (0.95 + 0.22 * sin(uTime * 0.9));
    col += mix(vec3(0.28, 0.10, 0.48), vec3(0.65, 0.14, 0.10), uArc) * corona * nebula * 0.65;

    // Subtle cosmic iris slit inside the eclipse core when the abyss intensifies
    float slit = exp(-pow((dir.x - 0.18) * 34.0, 2.0)) * smoothstep(0.986, 0.995, d);
    col += mix(vec3(0.9, 0.55, 1.4), vec3(2.2, 0.85, 0.18), uArc) * slit * (0.25 + uArc * 0.75);

    // Subtle amethyst cathedral haze & flickering distant lightning vein
    col += vec3(0.12, 0.045, 0.22) * uIsCathedral * smoothstep(0.30, 0.95, h);
    float flash = pow(max(0.0, sin(uTime * 1.7 + sin(uTime * 3.9))), 28.0) * uArc;
    col += vec3(0.45, 0.22, 0.78) * flash * smoothstep(0.2, 0.8, h) * 0.45;

    // Subtle ash stars high above
    float star = step(0.9962, hash(floor(dir.xz * 240.0 + dir.y * 120.0)));
    col += vec3(0.55, 0.48, 0.68) * star * smoothstep(0.45, 0.8, h) * 0.62;

    // Gentle horizon mist band
    float band = exp(-abs(dir.y) * 6.0);
    col += lowCol * band * 0.92;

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
    float bias = max(0.0032 * (1.0 - ndl), 0.0014);
    float texel = 1.0 / max(1.0, uShadowSize);
    float s = 0.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-texel, -texel)).r) ? 0.0 : 1.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( texel, -texel)).r) ? 0.0 : 1.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-texel,  texel)).r) ? 0.0 : 1.0;
    s += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( texel,  texel)).r) ? 0.0 : 1.0;
    return s * 0.25;
}

void main() {
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 N0 = normalize(vNormal);

    // Steep Parallax Occlusion Mapping on fractured basalt cracks
    vec2 uv = vWorldPos.xz * 0.16;
    if (N0.y > 0.6 && uParallaxSteps > 1) {
        vec2 pDir = V.xz / max(0.28, V.y);
        float layerDepth = 1.0 / float(uParallaxSteps);
        float curDepth = 0.0;
        vec2 dUv = pDir * 0.045 * layerDepth;
        vec2 curUv = uv;
        float h = 1.0 - texture(uNormalHeight, curUv).a;
        for (int i = 0; i < 6; i++) {
            if (i >= uParallaxSteps || curDepth >= h) break;
            curUv -= dUv;
            h = 1.0 - texture(uNormalHeight, curUv).a;
            curDepth += layerDepth;
        }
        uv = curUv;
    }

    vec3 albedo = texture(uAlbedo, uv).rgb;
    vec3 nSample = texture(uNormalHeight, uv).rgb * 2.0 - 1.0;
    vec3 dSample = texture(uDetailNormal, vWorldPos.xz * 1.15).rgb * 2.0 - 1.0;
    vec3 roughData = texture(uRoughness, uv).rgb;
    float roughness = clamp(roughData.r, 0.12, 0.95);
    float crackMask = roughData.g;
    float ao = mix(0.45, 1.0, roughData.b);

    // Combine base tangent normal + close-up micro-detail normal
    vec3 N = normalize(vec3(
        nSample.x * 0.85 + dSample.x * 0.35,
        1.0,
        nSample.y * 0.85 + dSample.y * 0.35
    ));
    if (N0.y < 0.6) N = N0;

    // PBR GGX-inspired lighting (wet basalt specular + Fresnel)
    vec3 L = normalize(uLightDir);
    vec3 H = normalize(L + V);
    float ndl = max(dot(N, L), 0.0);
    float ndv = max(dot(N, V), 0.02);
    float ndh = max(dot(N, H), 0.0);
    float specPow = mix(96.0, 12.0, roughness * roughness);
    float spec = pow(ndh, specPow) * mix(1.45, 0.15, roughness);
    float fresnel = pow(1.0 - ndv, 4.0);
    float shadow = sampleShadow(vShadowCoord, ndl);

    // Ambient hemisphere reflection tinted by atmosphere arc
    vec3 envSky = mix(vec3(0.08, 0.11, 0.18), vec3(0.24, 0.07, 0.06), uArc);
    vec3 ambient = albedo * (0.28 + envSky * 1.45) * ao;
    vec3 diffuse = albedo * uLightColor * ndl * shadow * 1.35;
    vec3 specular = uLightColor * spec * shadow + envSky * fresnel * mix(0.85, 0.18, roughness);
    vec3 col = ambient + diffuse + specular;

    // Subtle molten ember veins deep inside parallax cracks
    float emberPulse = 0.55 + 0.45 * sin(uTime * 1.8 + vWorldPos.x * 0.28 + vWorldPos.z * 0.24);
    col += vec3(1.1, 0.42, 0.12) * crackMask * emberPulse * (0.12 + uArc * 0.24);

    // Diegetic 24-unit ritual platform threshold ring + inner compass runes
    float rDist = length(vWorldPos.xz);
    float edgeGlow = smoothstep(uArenaRadius - 1.35, uArenaRadius - 0.15, rDist) *
                     (1.0 - smoothstep(uArenaRadius + 0.25, uArenaRadius + 1.0, rDist));
    float innerRing = exp(-pow((rDist - 12.0) * 3.8, 2.0));
    float runes = 0.65 + 0.35 * sin(atan(vWorldPos.z, vWorldPos.x) * 16.0 + uTime * 0.6);
    col += mix(vec3(1.25, 0.62, 0.16), vec3(1.6, 0.24, 0.20), uArc) * edgeGlow * (0.95 + 0.4 * runes);
    col += vec3(0.45, 0.25, 0.72) * innerRing * 0.28 * runes;

    // Living Abyss Floor reactive ripples (Bell / ULT)
    for (int i = 0; i < 4; i++) {
        float str = uRipples[i].w;
        if (str > 0.01) {
            float rd = length(vWorldPos.xz - uRipples[i].xy);
            float waveBand = exp(-pow((rd - uRipples[i].z) * 0.85, 2.0));
            col += uRippleColors[i] * waveBand * str * 1.85;
        }
    }

    // Ring-buffered scorch / elite death / ULT seal decals (zero GC)
    for (int i = 0; i < 16; i++) {
        float a = uDecals[i].w;
        if (a > 0.01) {
            float dd = length(vWorldPos.xz - uDecals[i].xy) / max(0.1, uDecals[i].z);
            if (dd < 1.2) {
                float kind = uDecalKinds[i];
                if (kind < 0.5) {
                    col *= mix(1.0, 0.45, smoothstep(1.0, 0.15, dd) * a * 0.75);
                } else if (kind < 1.5) {
                    float ring = exp(-pow((dd - 0.78) * 7.0, 2.0));
                    col += vec3(1.25, 0.32, 0.26) * ring * a * 1.2;
                } else {
                    float ring = exp(-pow((dd - 0.85) * 6.0, 2.0));
                    col += vec3(0.65, 0.32, 1.35) * ring * a * 1.1;
                }
            }
        }
    }

    // Organic exponential fog of war
    float dist = length(uCamPos - vWorldPos);
    float fog = 1.0 - exp(-pow(dist * 0.024, 1.7));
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
    // Vertex shader secondary motion for cathedral banners & reliquaries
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
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 L = normalize(uLightDir);

    vec4 alb = texture(uAlbedo, vUv * 2.0);
    vec3 det = texture(uDetailNormal, vUv * 6.0).rgb * 2.0 - 1.0;
    vec3 N = normalize(N0 + det * 0.14);

    float ndl = max(dot(N, L), 0.0);
    float ndv = max(dot(N, V), 0.02);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), mix(18.0, 64.0, uMetallic));
    float fresnel = pow(1.0 - ndv, 3.2);

    vec3 baseCol = alb.rgb * uTint;
    vec3 rimCol = mix(vec3(0.28, 0.34, 0.52), vec3(0.95, 0.52, 0.25), uMetallic);
    vec3 col = baseCol * (0.28 + uLightColor * ndl * 1.15)
             + uLightColor * spec * (0.25 + uMetallic * 0.85)
             + rimCol * fresnel * 0.36
             + uEmissive;

    float dist = length(uCamPos - vWorldPos);
    float fog = 1.0 - exp(-pow(dist * 0.021, 1.55));
    col = mix(col, uFogColor, clamp(fog, 0.0, 0.92));

    fragColor = vec4(col, 1.0);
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
uniform float uHpRatio;      // 1 full -> 0 dead (drives cracks!)
uniform float uHitFlash;     // 0..1
uniform float uDissolve;     // 0..1 death ash dissolve
uniform float uTelegraph;    // 0..1 attack charge warning
uniform int uStatusFlags;    // 1 pierced, 2 slowed, 4 marked, 8 stunned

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
    if (uDissolve > 0.001) {
        if (dn < uDissolve) discard;
    }

    vec3 det = texture(uDetailNormal, vUv * 4.0).rgb * 2.0 - 1.0;
    vec3 N = normalize(vNormal + det * 0.22);
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 L = normalize(uLightDir);
    float ndl = max(dot(N, L), 0.0);
    float ndv = max(dot(N, V), 0.02);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), 42.0);
    // Strong rim light guarantees silhouette readability even in grayscale!
    float rim = pow(1.0 - ndv, 2.35);

    vec3 col = uBaseColor * (0.28 + 0.95 * ndl) + vec3(0.95) * spec * 0.48 + uRimColor * rim * 1.45;

    // Progressive HP cracks glowing hotter near death (diegetic health!)
    float dmg = 1.0 - clamp(uHpRatio, 0.0, 1.0);
    float crackLine = smoothstep(0.62 - dmg * 0.32, 0.66 - dmg * 0.32, abs(dn - 0.5) * 2.0);
    col += vec3(1.9, 0.45, 0.14) * (1.0 - crackLine) * dmg * 1.5;

    // Telegraph crimson charge pulse
    col += vec3(2.1, 0.18, 0.24) * uTelegraph * (0.65 + 0.35 * rim);

    // Status sigil overlays
    if ((uStatusFlags & 2) != 0) col = mix(col, vec3(0.28, 0.72, 1.25), 0.32 * rim);
    if ((uStatusFlags & 4) != 0) col += vec3(1.4, 1.0, 0.25) * rim * 0.65;
    if ((uStatusFlags & 8) != 0) col += vec3(0.95, 0.45, 1.65) * rim * 0.85;

    // Hit flash
    col += vec3(2.2, 2.0, 1.85) * uHitFlash;

    // Molten dissolve edge
    if (uDissolve > 0.001) {
        float edge = 1.0 - smoothstep(uDissolve, uDissolve + 0.16, dn);
        col += vec3(2.4, 0.78, 0.16) * edge * 2.2;
    }

    float dist = length(uCamPos - vWorldPos);
    float fog = 1.0 - exp(-pow(dist * 0.017, 1.7));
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
out vec3 vNormal;
out vec2 vUv;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    gl_Position = uViewProj * wp;
}
"""

    const val WEAPON_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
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
    float ndv = max(dot(N, V), 0.05);
    float rim = pow(1.0 - ndv, 2.8);
    vec3 base = texture(uAlbedo, vUv * 2.0).rgb * vec3(0.55, 0.52, 0.62);

    // Light bounce from muzzle flash, Bell, and picked-up gold gems
    vec3 col = base * (0.52 + max(dot(N, normalize(vec3(0.3, 0.8, 0.4))), 0.0) * 0.9);
    col += uFlashColor * uFlashStrength * (0.55 + rim * 1.4);

    // Blood Ember streak edge glow
    col += vec3(1.85, 0.58, 0.14) * rim * (0.2 + uBloodEmber * 1.35);

    // Diegetic ULT charge rune glow right on weapon
    float runeReady = uUltCharge >= 0.99 ? 1.8 : uUltCharge * 0.85;
    col += uClassColor * runeReady * smoothstep(0.65, 0.98, 1.0 - vUv.y) * rim;

    fragColor = vec4(col, 1.0);
}
"""

    const val EMISSIVE_VS = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
uniform mat4 uMVP;
void main() {
    gl_Position = uMVP * vec4(aPos, 1.0);
}
"""

    const val EMISSIVE_FS = """#version 300 es
precision highp float;
out vec4 fragColor;
uniform vec4 uColor;
void main() {
    fragColor = uColor;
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
    float edge = pow(abs(dot(normalize(vNormal), V)), 1.6);
    float fadeY = smoothstep(0.0, 0.25, vUv.y) * smoothstep(1.0, 0.15, vUv.y);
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

    const val BLOOM_EXTRACT_FS = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uTex;
void main() {
    vec3 c = texture(uTex, vUv).rgb;
    float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float soft = smoothstep(0.75, 1.35, lum);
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
    sum += texture(uTex, vUv + uDir * 1.384615).rgb * 0.316216;
    sum += texture(uTex, vUv - uDir * 1.384615).rgb * 0.316216;
    sum += texture(uTex, vUv + uDir * 3.230769).rgb * 0.070270;
    sum += texture(uTex, vUv - uDir * 3.230769).rgb * 0.070270;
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
uniform float uShockwave;
uniform float uAberration;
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
    if (lMax - lMin < 0.08) return cM;
    return (cM * 0.48 + (cN + cS + cE + cW) * 0.13);
}

void main() {
    vec2 center = vUv - 0.5;
    float dist = length(center);
    vec2 dir = dist > 0.0001 ? center / dist : vec2(0.0);

    // Subtle radial shockwave refraction on Bell / ULT
    float waveOffset = uShockwave * 0.018 * sin(dist * 26.0 - (1.0 - uShockwave) * 14.0) * (1.0 - dist);
    vec2 uv = clamp(vUv + dir * waveOffset, 0.001, 0.999);

    // Subtle chromatic aberration on Bell / hit / ULT / Perfect Dash
    float ca = (uAberration * 0.007 + uSpeedPulse * 0.0035 + uPerfectDash * 0.004) * dist;
    vec3 col;
    if (ca > 0.0003) {
        col.r = sampleFxaa(clamp(uv + dir * ca, 0.001, 0.999)).r;
        col.g = sampleFxaa(uv).g;
        col.b = sampleFxaa(clamp(uv - dir * ca, 0.001, 0.999)).b;
    } else {
        col = sampleFxaa(uv);
    }

    vec3 bloom = texture(uBloom, uv).rgb * uBloomStrength;
    col += bloom;

    if (uHdrEnabled > 0.5) {
        col = acesFilm(col * 1.15);
    } else {
        col = clamp(col / (col + vec3(1.0)), 0.0, 1.0);
    }

    // Cinematic vignette + damage crimson + Perfect Dash cyan + Bell Parry amethyst
    float vig = smoothstep(0.95, 0.24, dist);
    col *= mix(0.60, 1.0, vig);
    float edgeMask = smoothstep(0.22, 0.85, dist);
    col = mix(col, col + vec3(0.58, 0.05, 0.07), uDamageFlash * edgeMask);
    col += vec3(0.18, 0.14, 0.25) * uSpeedPulse * smoothstep(0.36, 0.85, dist);
    col += vec3(0.10, 0.52, 0.58) * uPerfectDash * edgeMask * 0.72;
    col += vec3(0.46, 0.18, 0.72) * uParryFlash * edgeMask * 0.65;

    // Linear to sRGB gamma + delicate anti-banding grain
    col = pow(clamp(col, 0.0, 1.0), vec3(1.0 / 2.2));
    col = clamp(col + grain(vUv) * 0.012, 0.0, 1.0);

    // Readability audit grayscale toggle
    if (uGrayscale > 0.5) {
        float g = dot(col, vec3(0.2126, 0.7152, 0.0722));
        col = vec3(g);
    }

    fragColor = vec4(col, 1.0);
}
"""
}
