package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real-time holographic foil card overlay inspired by open-source Android AGSL shader patterns
 * (`mejdi14/Android-AGSL-Shader-Playground` and `JumpingKeyCaps/DynamicVisualEffectsAGSL`).
 *
 * Uses a hardware-accelerated AGSL [RuntimeShader] on Android 13 (API 33)+ for true iridescent
 * rainbow interference, diamond micro-glitter sparkles, and sweeping metallic foil sheen, with
 * a crisp multi-pass gradient fallback on API 24–32.
 */
private const val HOLOGRAPHIC_FOIL_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float uIntensity;
uniform float4 uTintColor;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float3 spectralPalette(float t) {
    float3 a = float3(0.55, 0.55, 0.58);
    float3 b = float3(0.45, 0.45, 0.42);
    float3 c = float3(1.0, 1.0, 1.0);
    float3 d = float3(0.00, 0.33, 0.67);
    return a + b * cos(6.28318 * (c * t + d));
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uResolution, float2(1.0));
    float diag = uv.x * 0.78 + uv.y * 0.62;

    // Sweeping specular foil light band
    float sweepPos = fract(uTime * 0.38) * 1.9 - 0.45;
    float band = smoothstep(0.24, 0.0, abs(diag - sweepPos));
    float narrowGleam = smoothstep(0.075, 0.0, abs(diag - sweepPos));

    // Iridescent thin-film interference rainbow sheen
    float wave = sin(uv.x * 18.0 + uv.y * 11.0 + uTime * 2.2) * 0.06;
    float3 rainbow = spectralPalette(diag * 1.65 + uTime * 0.25 + wave);

    // Subtle diamond prism micro-foil sparkle grid
    float2 cellUv = uv * float2(26.0, 38.0);
    float2 cellId = floor(cellUv);
    float2 cellLocal = fract(cellUv) - 0.5;
    float rnd = hash21(cellId);
    float twinkle = pow(max(0.0, sin(uTime * 3.8 + rnd * 18.0)), 6.0);
    float diamond = smoothstep(0.32, 0.02, abs(cellLocal.x) + abs(cellLocal.y));
    float glint = diamond * twinkle * step(0.68, rnd);

    float3 col = rainbow * (0.28 + band * 0.72) + uTintColor.rgb * (band * 0.22);
    col += float3(1.0, 0.98, 0.95) * (narrowGleam * 0.65 + glint * 0.95);

    float alpha = clamp((0.12 + band * 0.46 + narrowGleam * 0.32 + glint * 0.68) * uIntensity, 0.0, 0.85);
    return half4(col * alpha, alpha);
}
"""

fun Modifier.holographicFoilOverlay(
    phase: Float,
    tintColor: Color,
    intensity: Float = 0.55f,
    isRainbow: Boolean = true,
): Modifier {
    if (intensity <= 0.01f) return this
    return this.drawWithContent {
        drawContent()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val shader = RuntimeShader(HOLOGRAPHIC_FOIL_AGSL).apply {
                setFloatUniform("uResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                setFloatUniform("uTime", phase * 2.5f)
                setFloatUniform("uIntensity", intensity)
                setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue, 1f)
            }
            drawRect(
                brush = ShaderBrush(shader),
                blendMode = BlendMode.Screen,
            )
        } else {
            // Crisp fallback sweep for API 24–32
            val sweepCenter = (phase % 1f) * 1.9f - 0.45f
            val colors = if (isRainbow) {
                listOf(
                    Color.Transparent,
                    Color(0xFF4CF0FF).copy(alpha = 0.36f * intensity),
                    Color.White.copy(alpha = 0.52f * intensity),
                    Color(0xFFFF79C6).copy(alpha = 0.36f * intensity),
                    Color.Transparent,
                )
            } else {
                listOf(
                    Color.Transparent,
                    tintColor.copy(alpha = 0.34f * intensity),
                    Color.White.copy(alpha = 0.48f * intensity),
                    tintColor.copy(alpha = 0.34f * intensity),
                    Color.Transparent,
                )
            }
            val startX = (sweepCenter - 0.28f) * size.width
            val endX = (sweepCenter + 0.28f) * size.width
            drawRect(
                brush = Brush.linearGradient(
                    colors = colors,
                    start = Offset(startX, 0f),
                    end = Offset(endX, size.height),
                ),
                blendMode = BlendMode.Screen,
            )
            // Subtle twinkling micro-glint
            val glintAlpha = (0.5f + 0.5f * sin(phase * 2f * PI.toFloat())) * 0.4f * intensity
            drawCircle(
                color = Color.White.copy(alpha = glintAlpha),
                radius = size.minDimension * 0.04f,
                center = Offset(size.width * 0.78f, size.height * 0.22f),
                blendMode = BlendMode.Screen,
            )
        }
    }
}
