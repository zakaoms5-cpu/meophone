package com.neondialer.app.ui.main

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Safe public entry point for the Liquid Glass dock lens distortion effect.
 * On Android 13+ (API 33+) delegates to [AgslLensHelper]; on Android 7–12 falls back
 * gracefully to a subtle scaled-lens visual without ever loading RuntimeShader.
 */
@Composable
fun Modifier.dockLensEffect(
    enabled: Boolean,
    isDark: Boolean
): Modifier {
    if (!enabled) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val effect = remember(isDark) {
            runCatching { AgslLensHelper.createLensRenderEffect(isDark) }.getOrNull()
        }
        if (effect != null) {
            this.graphicsLayer {
                renderEffect = effect
                scaleX = 1.03f
                scaleY = 1.03f
            }
        } else {
            this.graphicsLayer {
                scaleX = 1.02f
                scaleY = 1.02f
            }
        }
    } else {
        this.graphicsLayer {
            scaleX = 1.02f
            scaleY = 1.02f
        }
    }
}

/**
 * Strictly isolated API 33+ class so older Android ART/Dalvik verifiers never
 * touch RuntimeShader or RenderEffect.createRuntimeShaderEffect.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object AgslLensHelper {
    private const val SHADER_SRC = """
        uniform shader content;
        uniform float2 size;
        uniform float rimStrength;
        half4 main(float2 coord) {
            float2 uv = (coord / max(size, float2(1.0))) - 0.5;
            float dist = length(uv);
            float warp = 1.0 - (0.045 * dist * dist);
            float2 sampleCoord = (uv * warp + 0.5) * size;
            half4 base = content.eval(sampleCoord);
            float rim = smoothstep(0.30, 0.50, dist) * rimStrength;
            return half4(base.rgb + half3(rim), base.a);
        }
    """

    fun createLensRenderEffect(isDark: Boolean): androidx.compose.ui.graphics.RenderEffect {
        val shader = RuntimeShader(SHADER_SRC)
        shader.setFloatUniform("size", 240f, 120f)
        shader.setFloatUniform("rimStrength", if (isDark) 0.14f else 0.22f)
        return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}
