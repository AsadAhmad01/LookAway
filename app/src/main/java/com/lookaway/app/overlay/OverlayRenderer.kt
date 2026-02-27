package com.lookaway.app.overlay

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.util.Log
import com.lookaway.app.core.domain.BlendMode
import com.lookaway.app.core.domain.PrivacyMode
import com.lookaway.app.core.domain.PrivacySettings
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.min

private const val TAG = "OverlayRenderer"

/**
 * OpenGL ES 3.0 renderer for the privacy overlay.
 *
 * Manages the shader pipeline for all four [PrivacyMode]s. On each frame:
 *  1. The current [PrivacySettings] uniforms are uploaded to the active shader.
 *  2. A full-screen quad is rendered over the framebuffer content.
 *  3. The elapsed time uniform drives time-dependent effects (temporal scramble, noise drift).
 *
 * Thread safety: all GL calls happen on the GLThread. Settings updates are posted
 * via [updateSettings] and read atomically at the start of each [onDrawFrame].
 *
 * @param context Application context used to load GLSL asset files.
 */
class OverlayRenderer(private val context: Context) : GLSurfaceView.Renderer {

    // ── Volatile settings consumed on GL thread ──────────────────────────────
    @Volatile private var currentSettings: PrivacySettings = PrivacySettings()
    @Volatile private var gazeX: Float = 0.5f
    @Volatile private var gazeY: Float = 0.5f

    // ── GL state ─────────────────────────────────────────────────────────────
    private var programContrast = 0
    private var programLuminance = 0
    private var programBlur = 0
    private var programTemporal = 0

    private var noiseTextureId = 0
    private var fullscreenQuad: FloatBuffer? = null

    private var screenWidth = 1
    private var screenHeight = 1
    private val startTimeMs = System.currentTimeMillis()

    // ── Public API ────────────────────────────────────────────────────────────

    /** Called from the main thread to push a new settings snapshot. */
    fun updateSettings(settings: PrivacySettings) {
        currentSettings = settings
    }

    /** Called from the AI pipeline to push the latest gaze estimate. */
    fun updateGaze(normX: Float, normY: Float) {
        gazeX = normX
        gazeY = normY
    }

    // ── GLSurfaceView.Renderer ────────────────────────────────────────────────

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        programContrast = buildProgram("shaders/common.vert", "shaders/contrast_collapse.frag")
        programLuminance = buildProgram("shaders/common.vert", "shaders/luminance_mask.frag")
        programBlur = buildProgram("shaders/common.vert", "shaders/peripheral_blur.frag")
        programTemporal = buildProgram("shaders/common.vert", "shaders/temporal_scramble.frag")

        fullscreenQuad = createFullscreenQuad()
        noiseTextureId = createCheckerNoiseTexture()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        screenWidth = width
        screenHeight = height
    }

    override fun onDrawFrame(gl: GL10?) {
        val settings = currentSettings
        if (!settings.isEnabled) {
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            return
        }

        val elapsedSec = (System.currentTimeMillis() - startTimeMs) / 1000f

        val program = when (settings.mode) {
            PrivacyMode.CONTRAST_COLLAPSE -> programContrast
            PrivacyMode.LUMINANCE_MASK -> programLuminance
            PrivacyMode.PERIPHERAL_BLUR -> programBlur
            PrivacyMode.TEMPORAL_SCRAMBLE -> programTemporal
        }

        GLES30.glUseProgram(program)
        bindFullscreenQuad(program)

        // Upload common uniforms
        uploadUniformFloat(program, "u_intensity", settings.intensity)
        uploadUniformFloat(program, "u_time", elapsedSec)

        // Upload mode-specific uniforms
        when (settings.mode) {
            PrivacyMode.CONTRAST_COLLAPSE -> {
                uploadUniformFloat(program, "u_gamma", settings.gamma)
            }
            PrivacyMode.LUMINANCE_MASK -> {
                uploadUniformFloat(program, "u_density", settings.maskDensity)
                uploadUniformFloat(program, "u_time", elapsedSec)
                uploadUniformInt(program, "u_blend_mode", settings.maskBlendMode.ordinal)
                uploadUniformVec2(program, "u_resolution", screenWidth.toFloat(), screenHeight.toFloat())
                bindNoiseTexture(program)
            }
            PrivacyMode.PERIPHERAL_BLUR -> {
                uploadUniformVec2(program, "u_gazePoint", gazeX, gazeY)
                uploadUniformFloat(program, "u_blurRadius", settings.blurRadius)
                uploadUniformFloat(program, "u_falloff", settings.blurFalloff)
                uploadUniformVec2(program, "u_resolution", screenWidth.toFloat(), screenHeight.toFloat())
            }
            PrivacyMode.TEMPORAL_SCRAMBLE -> {
                uploadUniformFloat(program, "u_frequency", settings.temporalScrambleHz.toFloat())
            }
        }

        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        checkGLError("onDrawFrame")
    }

    // ── GL helpers ────────────────────────────────────────────────────────────

    private fun buildProgram(vertPath: String, fragPath: String): Int {
        val vertSrc = loadAsset(vertPath)
        val fragSrc = loadAsset(fragPath)
        val vert = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
        val frag = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vert)
        GLES30.glAttachShader(program, frag)
        GLES30.glLinkProgram(program)
        GLES30.glDeleteShader(vert)
        GLES30.glDeleteShader(frag)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    private fun createFullscreenQuad(): FloatBuffer {
        // positions (x,y) + texCoords (s,t) for a full-screen triangle strip
        val vertices = floatArrayOf(
            -1f, -1f, 0f, 1f,
             1f, -1f, 1f, 1f,
            -1f,  1f, 0f, 0f,
             1f,  1f, 1f, 0f
        )
        return ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(vertices); position(0) }
    }

    private fun bindFullscreenQuad(program: Int) {
        val quad = fullscreenQuad ?: return
        val stride = 4 * 4 // 4 floats × 4 bytes

        val posLoc = GLES30.glGetAttribLocation(program, "a_position")
        val texLoc = GLES30.glGetAttribLocation(program, "a_texCoord")

        quad.position(0)
        GLES30.glVertexAttribPointer(posLoc, 2, GLES30.GL_FLOAT, false, stride, quad)
        GLES30.glEnableVertexAttribArray(posLoc)

        quad.position(2)
        GLES30.glVertexAttribPointer(texLoc, 2, GLES30.GL_FLOAT, false, stride, quad)
        GLES30.glEnableVertexAttribArray(texLoc)
    }

    /** Creates a simple 64×64 pseudo-blue-noise texture. In production, load from assets. */
    private fun createCheckerNoiseTexture(): Int {
        val size = 64
        val pixels = IntArray(size * size)
        val rng = java.util.Random(42L)
        for (i in pixels.indices) {
            val v = (rng.nextInt(256))
            pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val buf = ByteBuffer.allocateDirect(size * size * 4).order(ByteOrder.nativeOrder())
        for (p in pixels) buf.putInt(p)
        buf.position(0)

        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, size, size, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        return texIds[0]
    }

    private fun bindNoiseTexture(program: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, noiseTextureId)
        val loc = GLES30.glGetUniformLocation(program, "u_noise_texture")
        GLES30.glUniform1i(loc, 1)
    }

    private fun uploadUniformFloat(program: Int, name: String, value: Float) {
        val loc = GLES30.glGetUniformLocation(program, name)
        if (loc >= 0) GLES30.glUniform1f(loc, value)
    }

    private fun uploadUniformInt(program: Int, name: String, value: Int) {
        val loc = GLES30.glGetUniformLocation(program, name)
        if (loc >= 0) GLES30.glUniform1i(loc, value)
    }

    private fun uploadUniformVec2(program: Int, name: String, x: Float, y: Float) {
        val loc = GLES30.glGetUniformLocation(program, name)
        if (loc >= 0) GLES30.glUniform2f(loc, x, y)
    }

    private fun loadAsset(path: String): String = try {
        context.assets.open(path).bufferedReader().use { it.readText() }
    } catch (e: IOException) {
        Log.e(TAG, "Failed to load shader: $path", e)
        ""
    }

    private fun checkGLError(tag: String) {
        val error = GLES30.glGetError()
        if (error != GLES30.GL_NO_ERROR) {
            Log.e(TAG, "$tag: GL error 0x${error.toString(16)}")
        }
    }
}
