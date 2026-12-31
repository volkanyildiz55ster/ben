#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif
uniform vec2 uRes;
uniform float uTime;
uniform float uLevel;
uniform float uSpeed;
uniform vec3 uColor;
uniform vec2 uLook;

float hash(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.1, 0.2, 0.3));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}
float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1,0,0)), f.x), mix(hash(i + vec3(0,1,0)), hash(i + vec3(1,1,0)), f.x), f.y),
               mix(mix(hash(i + vec3(0,0,1)), hash(i + vec3(1,0,1)), f.x), mix(hash(i + vec3(0,1,1)), hash(i + vec3(1,1,1)), f.x), f.y), f.z);
}
float fbm(vec3 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 3; i++) { v += a * noise(p); p = p * 2.03 + vec3(1.7); a *= 0.5; }
    return v * 1.07;
}
mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }

/* Yivli, bölmeli metal halka */
float ring(vec3 p, float R, float w, float h, float slots) {
    float a = atan(p.z, p.x);
    vec2 q = vec2(length(p.xz) - R, p.y);
    float notch = smoothstep(0.86, 0.96, cos(a * slots));
    vec2 d = abs(q) - vec2(w - notch * w * 0.35, h - notch * h * 0.45);
    float box = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - 0.012;
    float groove = max(abs(q.x) - 0.009, -(abs(q.y) - h + 0.008));
    return max(box, -groove);
}
vec3 spin(vec3 p, float i) {
    float t = uTime * uSpeed;
    if (i < 0.5) { p.yz *= rot(1.15 + 0.25 * sin(uTime * 0.31)); p.xy *= rot(0.35); p.xz *= rot(t * 0.35); }
    else if (i < 1.5) { p.xz *= rot(t * 0.27 + 1.0); p.xy *= rot(1.0 + t * 0.19); p.xz *= rot(-t * 0.5); }
    else { p.yz *= rot(0.5 - t * 0.14); p.xy *= rot(-0.75); p.xz *= rot(t * 0.22); }
    return p;
}
float rings(vec3 p) {
    float a = ring(spin(p, 0.0), 1.16, 0.075, 0.035, 12.0);
    float b = ring(spin(p, 1.0), 0.89, 0.050, 0.040, 8.0);
    float c = ring(spin(p, 2.0), 0.66, 0.030, 0.030, 16.0);
    return min(a, min(b, c));
}
float coreRadius() { return 0.40 + 0.012 * sin(uTime * 2.4 * uSpeed) + 0.05 * uLevel; }

vec3 plasma(vec3 n) {
    vec3 p = n * 2.6;
    p.xz *= rot(uTime * 0.25 * uSpeed);
    vec3 warp = vec3(fbm(p + uTime * 0.35), fbm(p + 4.1 - uTime * 0.3), fbm(p + 8.3));
    float f = fbm(p + warp * 2.2 + uTime * 0.2 * uSpeed);
    float veins = pow(1.0 - abs(2.0 * f - 1.0), 7.0);
    vec3 col = uColor * (0.10 + 1.5 * f * f);
    col += mix(uColor, vec3(1.0, 0.92, 0.82), 0.7) * veins * (1.3 + 1.5 * uLevel);
    return col;
}

void main() {
    float R = min(uRes.x * 0.40, uRes.y * 0.21);
    vec2 uv = (gl_FragCoord.xy - vec2(uRes.x * 0.5, uRes.y * 0.62)) / R;
    vec3 ro = vec3(0.0, 0.0, 4.2);
    vec3 rd = normalize(vec3(uv * 1.3, 0.0) - ro);
    float d2 = length(uv);
    /* kamera çekirdeğin etrafında döner: eğim ve sürükleme */
    mat2 pitch = rot(uLook.y), yaw = rot(uLook.x);
    ro.yz *= pitch; rd.yz *= pitch;
    ro.xz *= yaw; rd.xz *= yaw;

    vec3 col = vec3(0.016, 0.019, 0.030) * (1.4 - 0.25 * d2);
    col += uColor * (0.20 * exp(-d2 * 2.1) + 0.035 * exp(-d2 * 0.7)) * (1.0 + 0.8 * uLevel);
    /* yatay mercek parlaması */
    col += mix(uColor, vec3(1.0), 0.3) * 0.10 * exp(-abs(uv.y) * 34.0) * exp(-abs(uv.x) * 1.6);

    /* holografik zemin: perspektif ızgara ve yayılan halkalar */
    if (rd.y < -0.02) {
        float tf = (-1.55 - ro.y) / rd.y;
        if (tf > 0.0) {
            vec3 f = ro + rd * tf;
            float dist = length(f.xz);
            vec2 cell = abs(fract(f.xz * 2.2) - 0.5);
            float grid = smoothstep(0.44, 0.5, max(cell.x, cell.y));
            float ph = fract(dist * 0.75 - uTime * 0.45 * uSpeed);
            float wave = pow(ph, 10.0) * (1.0 - smoothstep(0.9, 1.0, ph)) * 2.0;
            float circle = 1.0 - smoothstep(0.012, 0.05, abs(dist - 1.45));
            col += uColor * (grid * 0.16 + wave * 0.45 * (1.0 + uLevel) + circle * 0.7 + 0.10 * exp(-dist)) * exp(-dist * 0.55);
        }
    }

    float b = dot(ro, rd), disc = b * b - dot(ro, ro) + 1.35 * 1.35;
    float tHit = 100.0;
    if (disc > 0.0) {
        float rc = coreRadius();
        float bc = dot(ro, rd), dc = bc * bc - dot(ro, ro) + rc * rc;
        float tCore = dc > 0.0 ? -bc - sqrt(dc) : 100.0;
        float t = -b - sqrt(disc), end = -b + sqrt(disc);
        bool metal = false;
        for (int i = 0; i < 52; i++) {
            float d = rings(ro + rd * t);
            if (d < 0.0015) { metal = true; break; }
            t += d * 0.92;
            if (t > end || t > tCore) break;
        }
        if (metal && t < tCore) {
            tHit = t;
            vec3 p = ro + rd * t;
            vec2 e = vec2(0.002, -0.002);
            vec3 n = normalize(e.xyy * rings(p + e.xyy) + e.yyx * rings(p + e.yyx) + e.yxy * rings(p + e.yxy) + e.xxx * rings(p + e.xxx));
            vec3 r = reflect(rd, n);
            /* fırçalanmış koyu çelik: stüdyo yansıması, ana ışık ve çekirdek ışığı */
            float grain = 0.85 + 0.3 * noise(p * 38.0);
            float soft = smoothstep(0.35, 0.95, r.y) + 0.6 * smoothstep(0.75, 1.0, dot(r, normalize(vec3(-0.8, 0.1, 0.5))));
            vec3 env = vec3(0.035, 0.045, 0.065) + vec3(0.55, 0.62, 0.72) * soft + vec3(0.04, 0.16, 0.24) * smoothstep(0.2, 1.0, r.x);
            float fres = pow(1.0 - max(dot(n, -rd), 0.0), 4.0);
            vec3 m = env * (0.55 + 0.6 * fres) * grain;
            vec3 key = normalize(vec3(-0.5, 0.7, 0.6));
            m += vec3(0.95, 0.97, 1.0) * (pow(max(dot(r, key), 0.0), 40.0) * 0.9 + max(dot(n, key), 0.0) * 0.07);
            vec3 l = -normalize(p);
            float fall = 1.0 / (0.35 + dot(p, p));
            m += uColor * (max(dot(n, l), 0.0) * 0.9 + pow(max(dot(r, l), 0.0), 18.0) * 1.8) * fall * (1.0 + uLevel);
            /* dış halkadaki ışıklı şerit */
            vec3 q = spin(p, 0.0);
            float lamp = step(abs(length(q.xz) - 1.16), 0.014) * step(0.03, abs(q.y)) * step(0.2, fract(atan(q.z, q.x) * 7.6394));
            m += vec3(0.25, 0.80, 1.0) * lamp * 1.6;
            col = m;
        } else if (tCore < 99.0) {
            tHit = tCore;
            vec3 n = normalize(ro + rd * tCore);
            float facing = max(dot(n, -rd), 0.0);
            col = plasma(n) * (0.22 + 0.55 * facing);
            col += uColor * pow(1.0 - facing, 2.5) * 1.7;
            col += vec3(1.0, 0.9, 0.8) * pow(facing, 8.0) * (0.18 + 0.5 * uLevel);
            col += vec3(0.8) * pow(max(dot(reflect(rd, n), normalize(vec3(-0.5, 0.7, 0.6))), 0.0), 60.0);
        }
    }
    /* çekirdekten taşan ışıma; öndeki metal onu keser */
    float closest = length(ro + rd * max(-dot(ro, rd), 0.0));
    if (tHit > -dot(ro, rd)) {
        float out2 = max(closest - coreRadius(), 0.0);
        float flare = noise(vec3(atan(uv.y, uv.x) * 5.0, uTime * 1.4 * uSpeed, 0.0));
        if (out2 > 0.0) col += uColor * (exp(-out2 * 11.0) * 0.9 + exp(-out2 * 4.0) * 0.22 * flare) * (1.0 + uLevel);
    }
    /* çekirdeğin çevresinde 3B dolanan ışık tanecikleri, kuyruklarıyla */
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        for (int k = 0; k < 3; k++) {
            float a = uTime * uSpeed * (0.55 + 0.09 * fi) + fi * 2.4 - float(k) * 0.07;
            vec3 q = vec3(cos(a), sin(a * 0.7 + fi) * 0.45, sin(a)) * (1.32 + 0.05 * fi);
            q.xy *= rot(fi * 0.7);
            float along = dot(q - ro, rd);
            if (along < tHit) {
                vec3 away = ro + rd * along - q;
                col += mix(uColor, vec3(1.0), 0.45) * exp(-dot(away, away) * 1500.0) * (1.0 - 0.33 * float(k));
            }
        }
    }
    /* havada asılı toz */
    for (int i = 0; i < 2; i++) {
        float fi = float(i);
        vec2 g = uv * (7.0 + fi * 5.0) - vec2(0.0, uTime * (0.25 + fi * 0.2));
        vec2 id = floor(g);
        float h = hash(vec3(id, fi));
        vec2 off = vec2(h, hash(vec3(id, fi + 3.0))) * 0.6 + 0.2;
        float spark = step(0.88, h) * exp(-dot(fract(g) - off, fract(g) - off) * 260.0);
        col += mix(uColor, vec3(1.0), 0.4) * spark * (0.5 + 0.5 * sin(uTime * 3.0 + h * 40.0)) * exp(-d2 * 0.5);
    }
    col = 1.0 - exp(-col * 1.35);
    col += (hash(vec3(gl_FragCoord.xy, uTime)) - 0.5) / 128.0;
    gl_FragColor = vec4(col, 1.0);
}
