precision mediump float;

uniform sampler2D u_texture;  // Screen content texture
uniform float u_time;         // Current time in seconds
uniform float u_frequency;    // Alternation frequency in Hz (e.g., 60.0)
uniform float u_intensity;    // Mask intensity on patterned frames
varying vec2 v_texCoord;

/**
 * Temporal Scramble Mode Shader
 *
 * Alternates between a clear frame (Frame A) and a high-pattern masking frame
 * (Frame B) at the display refresh rate. The human visual system at on-axis
 * viewing naturally integrates the two frames via persistence of vision.
 * From an off-axis angle, lower contrast sensitivity causes the pattern frames
 * to dominate the perception.
 *
 * Frame selection: determined by floor(u_time * u_frequency) % 2
 *   - Even frames → clear
 *   - Odd frames  → patterned mask
 *
 * Pattern: high-contrast grid to simulate static noise.
 */
float patternMask(vec2 uv) {
    // Checkerboard at sub-pixel frequency
    float freq = 40.0;
    float cx = step(0.5, fract(uv.x * freq));
    float cy = step(0.5, fract(uv.y * freq));
    return abs(cx - cy); // XOR checkerboard
}

void main() {
    vec4 color = texture2D(u_texture, v_texCoord);

    // Determine current frame parity (0 = clear, 1 = masked)
    float frameIndex = floor(u_time * u_frequency);
    float isMasked = mod(frameIndex, 2.0);

    // On masked frame, blend in the pattern
    float mask = patternMask(v_texCoord);
    vec3 masked = mix(color.rgb, vec3(mask), u_intensity);

    // Select clear or masked output
    vec3 result = mix(color.rgb, masked, isMasked);

    gl_FragColor = vec4(result, color.a);
}
