package com.xiuxian.npcglass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 干净极简浅灰银雾背景（无任何擅自添加的猫/雪屋/雨窗图）
 * 仅用于给液态玻璃提供干净底色与轻微冷雾层次
 */
fun createCleanMistBackground(w: Int, h: Int): Bitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    // 银灰冷雾主渐变
    p.shader = LinearGradient(
        0f, 0f, w.toFloat(), h.toFloat(),
        intArrayOf(
            Color.rgb(232, 235, 239),
            Color.rgb(214, 219, 226),
            Color.rgb(198, 204, 212)
        ),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

    // 左上柔光雾
    p.shader = RadialGradient(
        w * 0.25f, h * 0.22f, w * 0.75f,
        intArrayOf(Color.argb(90, 255, 255, 255), Color.TRANSPARENT),
        null, Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

    // 右下冷灰暗雾
    p.shader = RadialGradient(
        w * 0.82f, h * 0.78f, w * 0.70f,
        intArrayOf(Color.argb(65, 150, 168, 190), Color.TRANSPARENT),
        null, Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

    return bmp
}

/**
 * Android 13+ AGSL 实时液态玻璃着色器
 * SDF 圆角 -> 梯度法线 -> 折射偏移 -> RGB 色散 -> 双光源高光 -> 菲涅尔边缘
 */
private const val AGSL_LIQUID_GLASS = """
uniform shader uBg;
uniform float2 uSize;
uniform float2 uScreenOffset;
uniform float uRadius;
uniform float uPress;
uniform float uTheme;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float2 b = halfSize * float2(1.0 + 0.03 * uPress, 1.0 - 0.02 * uPress);
    float2 p = fragCoord - halfSize;
    float r = min(uRadius, min(b.x, b.y));
    float2 innerB = b - float2(1.0);

    float d = sdRoundBox(p, innerB, r);
    float mask = smoothstep(1.4, -1.4, d);

    float eps = 2.0;
    float dx = sdRoundBox(p + float2(eps, 0.0), innerB, r) - sdRoundBox(p - float2(eps, 0.0), innerB, r);
    float dy = sdRoundBox(p + float2(0.0, eps), innerB, r) - sdRoundBox(p - float2(0.0, eps), innerB, r);
    float2 n = normalize(float2(dx, dy) + float2(1e-5));

    float edge = smoothstep(-34.0, 0.0, d);
    float2 refr = n * edge * (20.0 + 12.0 * uPress);
    float2 screenPos = fragCoord + uScreenOffset + refr;

    float disp = edge * 6.0;
    half4 cR = uBg.eval(screenPos + n * disp);
    half4 cG = uBg.eval(screenPos);
    half4 cB = uBg.eval(screenPos - n * disp);
    float3 refracted = float3(cR.r, cG.g, cB.b);

    float3 tintLight = float3(0.95, 0.98, 1.0);
    float3 tintDark = float3(0.10, 0.13, 0.18);
    float3 tint = mix(tintLight, tintDark, uTheme);
    float3 col = mix(refracted, tint, mix(0.10, 0.22, uTheme));

    float3 n3 = normalize(float3(n.x, n.y, 0.38));
    float3 L1 = normalize(float3(-0.55, 0.72, 0.64));
    float3 L2 = normalize(float3(0.50, -0.52, 0.68));
    float spec1 = pow(max(dot(n3, L1), 0.0), 32.0);
    float spec2 = pow(max(dot(n3, L2), 0.0), 48.0);
    float fres = pow(1.0 - max(n3.z, 0.0), 3.0);

    col += spec1 * float3(1.0, 0.99, 0.96) * mix(0.90, 0.50, uTheme);
    col += spec2 * float3(0.85, 0.93, 1.0) * mix(0.40, 0.24, uTheme);
    col += fres * float3(1.0) * mix(0.36, 0.22, uTheme);

    float ca = (cR.r - cB.b) * fres * 0.52;
    col += float3(ca, 0.0, -ca * 0.8);

    float rim = smoothstep(2.2, 0.0, abs(d + 1.6)) * mix(0.55, 0.35, uTheme);
    col += rim;

    float shadow = smoothstep(16.0, 0.0, d) * smoothstep(-2.0, 5.0, d) * 0.15;
    col -= shadow;

    return half4(half3(col), half(mask));
}
"""

object GlassBackground {
    private var bgBitmap: Bitmap? = null
    private var bgShader: BitmapShader? = null
    private var screenW = 1
    private var screenH = 1

    fun ensure(w: Int, h: Int) {
        if (bgBitmap == null || screenW != w || screenH != h) {
            screenW = w
            screenH = h
            bgBitmap = createCleanMistBackground(w, h)
            bgShader = BitmapShader(
                bgBitmap!!,
                Shader.TileMode.CLAMP,
                Shader.TileMode.CLAMP
            )
        }
    }

    fun getShader(): BitmapShader? = bgShader
    fun getBitmap(): Bitmap? = bgBitmap
}

@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    radius: Dp = 26.dp,
    darkTheme: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    var pos by remember { mutableStateOf(Offset.Zero) }
    var pressed by remember { mutableStateOf(false) }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "press"
    )

    val clickModifier = if (onClick != null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onTap = { onClick() }
            )
        }
    } else Modifier

    Box(
        modifier = modifier
            .onGloballyPositioned {
                pos = it.positionInRoot()
            }
            .then(clickModifier)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val r = with(density) { radius.toPx() }
            val corner = CornerRadius(r, r)

            if (Build.VERSION.SDK_INT >= 33 && w > 2f && h > 2f) {
                val shader = RuntimeShader(AGSL_LIQUID_GLASS)
                val bgShader = GlassBackground.getShader()
                if (bgShader != null) {
                    shader.setInputShader("uBg", bgShader)
                }
                shader.setFloatUniform("uSize", w, h)
                shader.setFloatUniform("uScreenOffset", pos.x, pos.y)
                shader.setFloatUniform("uRadius", r)
                shader.setFloatUniform("uPress", pressAnim)
                shader.setFloatUniform("uTheme", if (darkTheme) 1f else 0f)

                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                paint.shader = shader
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawRoundRect(
                        0f, 0f, w, h, r, r, paint
                    )
                }
            } else {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(
                            ComposeColor.White.copy(alpha = if (darkTheme) 0.16f else 0.42f),
                            ComposeColor.White.copy(alpha = if (darkTheme) 0.06f else 0.18f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    size = size,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = ComposeColor.White.copy(alpha = 0.70f),
                    size = size,
                    cornerRadius = corner,
                    style = Stroke(width = 1.2f)
                )
            }
        }

        content()
    }
}
