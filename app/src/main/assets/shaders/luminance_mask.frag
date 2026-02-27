precision mediump float;

uniform sampler2D u_texture;       // Screen content texture
uniform sampler2D u_noise_texture; // Tileable blue-noise texture (256x256)
uniform float u_density;           // Pattern density (0.0 - 1.0)
uniform float u_intensity;         // Blend strength (0.0 - 1.0)
uniform float u_time;              // Time in seconds for animation
uniform int u_blend_mode;          // 0=MULTIPLY, 1=OVERLAY, 2=SCREEN
uniform vec2 u_resolution;         // Screen resolution in pixels
varying vec2 v_texCoord;

// --- Blend modes ---
vec3 blendMultiply(vec3 base, vec3 blend) {
    return base * blend;
}

vec3 blendOverlay(vec3 base, vec3 blend) {
    return mix(
        2.0 * base * blend,
        1.0 - 2.0 * (1.0 - base) * (1.0 - blend),
        step(0.5, base)
    );
}

vec3 blendScreen(vec3 base, vec3 blend) {
    return 1.0 - (1.0 - base) * (1.0 - blend);
}

// --- Blue-noise sampling ---
vec3 sampleBlueNoise(vec2 uv) {
    vec2 noiseUV = uv * u_resolution / 256.0;
    noiseUV.x += u_time * 0.03; // Slow drift for animation
    return texture2D(u_noise_texture, noiseUV).rgb;
}

// --- Micro vertical lines ---
float microLines(vec2 uv) {
    float lineFreq = mix(4.0, 40.0, u_density);
    float line = step(0.5, fract(uv.x * lineFreq));
    return line * 0.5;
}

// --- Sub-pixel dot mesh ---
float dotMesh(vec2 uv) {
    float dotFreq = mix(8.0, 80.0, u_density);
    vec2 dotUV = fract(uv * dotFreq);
    float dot = 1.0 - smoothstep(0.2, 0.5, length(dotUV - 0.5));
    return dot * 0.4;
}

/**
 * Luminance Masking Mode Shader
 *
 * Injects high-frequency patterns that disrupt pattern recognition when
 * viewed off-axis. Combines:
 *  1. Blue-noise dithering (perceptually uniform noise from a pre-computed texture)
 *  2. Micro vertical lines (frequency adjustable via u_density)
 *  3. Sub-pixel dot mesh
 *
 * All three are composited together and blended with the source content
 * using the selected blend mode (Multiply/Overlay/Screen).
 */
void main() {
    vec4 color = texture2D(u_texture, v_texCoord);

    // Build composite mask
    vec3 noise = sampleBlueNoise(v_texCoord);
    float lines = microLines(v_texCoord);
    float dots = dotMesh(v_texCoord);

    vec3 mask = noise * 0.5 + vec3(lines) * 0.3 + vec3(dots) * 0.2;

    // Apply blend mode
    vec3 blended;
    if (u_blend_mode == 0) {
        blended = blendMultiply(color.rgb, mask);
    } else if (u_blend_mode == 1) {
        blended = blendOverlay(color.rgb, mask);
    } else {
        blended = blendScreen(color.rgb, mask);
    }

    vec3 result = mix(color.rgb, blended, u_intensity);
    gl_FragColor = vec4(result, color.a);
}
