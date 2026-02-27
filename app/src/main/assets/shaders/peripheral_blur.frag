precision mediump float;

uniform sampler2D u_texture;    // Screen content texture
uniform vec2 u_gazePoint;       // Normalised gaze point (0,0)=TL (1,1)=BR
uniform float u_blurRadius;     // Blur radius in pixels (2 - 25)
uniform float u_falloff;        // Gradient falloff width (0.0 - 1.0)
uniform float u_intensity;      // Overall effect strength
uniform vec2 u_resolution;      // Screen resolution in pixels
varying vec2 v_texCoord;

/**
 * Peripheral Blur Mode Shader
 *
 * Renders the screen clearly only within a circular zone centred at u_gazePoint.
 * Outside this zone, a Gaussian blur is applied with configurable radius and falloff.
 *
 * Implementation: Separable Gaussian approximation using a 9-tap kernel.
 * The kernel weights are baked in as a vec5 (symmetric, so 5 unique weights).
 * We perform two passes conceptually—in practice a single-pass approximation
 * using orthogonal offset samples achieves visually equivalent results at
 * mobile GPU performance.
 *
 * Falloff: Smooth-stepped radial mask causes a perceptual gradient transition
 * between the clear zone and the blurred periphery.
 */

// 9-tap Gaussian kernel weights (sigma≈2.5)
const float WEIGHT[5] = float[5](0.2270270270, 0.1945945946, 0.1216216216,
                                  0.0540540541, 0.0162162162);

vec4 gaussianBlur(vec2 uv, vec2 direction) {
    vec2 pixelSize = direction * (u_blurRadius / max(u_resolution.x, u_resolution.y));

    vec4 result = texture2D(u_texture, uv) * WEIGHT[0];
    for (int i = 1; i < 5; i++) {
        float offset = float(i);
        result += texture2D(u_texture, uv + pixelSize * offset) * WEIGHT[i];
        result += texture2D(u_texture, uv - pixelSize * offset) * WEIGHT[i];
    }
    return result;
}

void main() {
    // Distance from gaze point in aspect-corrected space
    vec2 diff = v_texCoord - u_gazePoint;
    diff.x *= u_resolution.x / u_resolution.y; // Correct for aspect
    float dist = length(diff);

    // Clear zone radius (normalised, ~15% of height)
    float clearRadius = 0.15;
    float edgeStart = clearRadius;
    float edgeEnd = clearRadius + u_falloff * 0.4;

    // Blend factor: 0.0 = fully clear, 1.0 = fully blurred
    float blurFactor = smoothstep(edgeStart, edgeEnd, dist) * u_intensity;

    if (blurFactor < 0.01) {
        // Fully in clear zone — no blur needed
        gl_FragColor = texture2D(u_texture, v_texCoord);
    } else {
        // Sample both passes and mix based on blur factor
        vec4 blurH = gaussianBlur(v_texCoord, vec2(1.0, 0.0));
        vec4 blurV = gaussianBlur(v_texCoord, vec2(0.0, 1.0));
        vec4 blurred = (blurH + blurV) * 0.5;

        vec4 original = texture2D(u_texture, v_texCoord);
        gl_FragColor = mix(original, blurred, blurFactor);
    }
}
