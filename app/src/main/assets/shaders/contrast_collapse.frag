precision mediump float;

uniform sampler2D u_texture;   // Screen content texture
uniform float u_gamma;          // Gamma value (0.2 - 3.0), default 1.8
uniform float u_intensity;      // Effect strength (0.0 - 1.0)
varying vec2 v_texCoord;

/**
 * Contrast Collapse Mode — Gamma Correction Shader
 *
 * Reduces local contrast by applying a power-law transformation:
 *   L' = L^gamma
 *
 * At gamma < 1.0 → brightens shadows, collapses contrast upward
 * At gamma > 1.0 → darkens highlights, collapses contrast downward
 * Blended with the original via u_intensity for fine-grained control.
 *
 * From an off-axis angle, reduced contrast makes text unreadable while
 * the on-axis viewer still perceives sufficient luminance difference.
 */
void main() {
    vec4 color = texture2D(u_texture, v_texCoord);

    // Convert to linear light if needed (simplified sRGB approximation)
    vec3 linear = pow(color.rgb, vec3(2.2));

    // Apply gamma compression
    vec3 compressed = pow(linear, vec3(u_gamma));

    // Convert back to gamma space
    vec3 output_color = pow(compressed, vec3(1.0 / 2.2));

    // Blend with original based on intensity
    vec3 result = mix(color.rgb, output_color, u_intensity);

    gl_FragColor = vec4(result, color.a);
}
