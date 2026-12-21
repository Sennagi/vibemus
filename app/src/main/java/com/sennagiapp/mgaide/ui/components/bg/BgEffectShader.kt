// Copyright 2026 MGAide
// SPDX-License-Identifier: Apache-2.0
//
// 自研 Apple Music 风格流光 shader（MGAide 原创，参考 Apple Music 流光观感
// 与 Apollo/Christian Selig 的逆向拆解：大半径柔和色团 + 重度模糊融合 +
// 慢速色彩迁移 + 细噪点）。相对 miuix BgEffect 的关键差异：
// 1) 高斯衰减色团（exp -d²/r²）替代 smoothstep 圆斑 —— 色团间无限柔和融合，
//    没有可辨认的圆形边界；
// 2) 低频噪声域扭曲 —— 色团轮廓互相“熔化”，杜绝机械圆形感；
// 3) 宽高比校正坐标 —— 横屏大屏上色团保持近圆形铺满全屏（取代 miuix 的
//    uBound 取景重映射，从根上避免取景边缘）；
// 4) 覆盖度透明度 —— 色团交汇处更实、边缘微透底色渐变；
// 5) 噪声场缓慢调制饱和/亮度（uSaturateOffset/uLightOffset 语义沿用取色预设），
//    末尾抖动去色带。输出为预乘 alpha。

package com.sennagiapp.mgaide.ui.components.bg

internal const val AM_BG_FRAG = """
    uniform vec2 uResolution;
    uniform float uAnimTime;
    uniform vec4 uColors[4];
    uniform float uSaturateOffset;
    uniform float uLightOffset;

    vec3 rgb2hsv(vec3 c) {
        vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
        vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
        vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
        float d = q.x - min(q.w, q.y);
        float e = 1.0e-10;
        return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
    }

    vec3 hsv2rgb(vec3 c) {
        vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
        vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
        return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
    }

    float hash(vec2 p) {
        vec3 p3 = fract(vec3(p.xyx) * 0.13);
        p3 += dot(p3, p3.yzx + 3.333);
        return fract((p3.x + p3.y) * p3.z);
    }

    float perlin(vec2 x) {
        vec2 i = floor(x);
        vec2 f = fract(x);

        float a = hash(i);
        float b = hash(i + vec2(1.0, 0.0));
        float c = hash(i + vec2(0.0, 1.0));
        float d = hash(i + vec2(1.0, 1.0));

        vec2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
    }

    float gradientNoise(in vec2 uv) {
        return fract(52.9829189 * fract(dot(uv, vec2(0.06711056, 0.00583715))));
    }

    // 色团基准点：绕中心近似四角错落铺开（π/2 步进 + 相位偏移去相关）
    vec2 blobBase(int i) {
        float fi = float(i);
        return vec2(0.5) + vec2(0.27 * cos(fi * 1.5707964 + 0.65), 0.31 * sin(fi * 1.5707964 + 0.35));
    }

    // 有机游走：三个不可通约频率的正弦叠加，长时间无可见循环周期
    vec2 blobPos(int i, float t) {
        float fi = float(i);
        float a1 = t * 0.16 + fi * 1.9;
        float a2 = t * 0.09 + fi * 4.1;
        float a3 = t * 0.055 + fi * 2.7;
        return blobBase(i) + vec2(
            sin(a1) * 0.17 + sin(a2) * 0.10,
            cos(a1 * 0.83 + fi) * 0.14 + cos(a3) * 0.10
        );
    }

    // 色团半径缓慢呼吸
    float blobRadius(int i, float t) {
        float fi = float(i);
        return 0.56 + 0.12 * sin(t * (0.07 + fi * 0.011) + fi * 2.3);
    }

    vec4 main(vec2 fragCoord) {
        vec2 vUv = fragCoord / uResolution;
        vUv.y = 1.0 - vUv.y;
        float aspect = uResolution.x / uResolution.y;
        // 宽高比校正后的坐标：色团在任何屏幕方向都保持近圆形铺满
        vec2 uv = vec2(vUv.x * aspect, vUv.y);
        float t = uAnimTime;

        // 低频噪声域扭曲：色团边界互相熔化，避免“圆形色斑”感
        vec2 warp = vec2(
            perlin(vUv * 2.3 + vec2(t * 0.05, -t * 0.04)) - 0.5,
            perlin(vUv * 2.3 + vec2(7.3 - t * 0.045, 3.1 + t * 0.05)) - 0.5
        );
        uv += warp * 0.12;

        vec3 color = vec3(0.0);
        float wsum = 0.0;
        for (int i = 0; i < 4; i++) {
            vec4 c = uColors[i];
            vec2 bp = blobPos(i, t);
            vec2 pos = vec2(bp.x * aspect, bp.y);
            vec2 diff = uv - pos;
            float r = blobRadius(i, t);
            float w = exp(-dot(diff, diff) / (r * r));
            color += c.rgb * w;
            wsum += w;
        }

        color /= max(wsum, 1e-4);

        // 覆盖度透明度：色团交汇处更实，边缘微透底色渐变
        float coverage = 1.0 - exp(-wsum * 0.9);
        float alpha = clamp(uColors[0].a + (1.0 - uColors[0].a) * coverage, 0.0, 1.0);

        // 缓慢游走的噪声场调制饱和/亮度（参数沿用取色预设，深浅模式各自调校）
        float fieldNoise = smoothstep(0.0, 1.0, perlin(vUv * 1.6 + vec2(-t * 0.06, -t * 0.05)));
        vec3 hsv = rgb2hsv(color);
        hsv.y = mix(hsv.y, 0.0, fieldNoise * uSaturateOffset);
        color = hsv2rgb(hsv);
        color += fieldNoise * uLightOffset;

        color += (10.0 / 255.0) * gradientNoise(fragCoord.xy) - (5.0 / 255.0);
        return vec4(color * alpha, alpha);
    }
"""
