package com.xiuxian.npcglass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring

/**
 * 生成雪夜窗景 + 黑猫氛围背景 Bitmap，供整页背景和玻璃折射共同采样
 */
fun createSnowNightBackground(w: Int, h: Int): Bitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    // 夜空冷蓝渐变
    p.shader = LinearGradient(
        0f, 0f, 0f, h.toFloat(),
        intArrayOf(Color.rgb(27, 42, 64), Color.rgb(49, 71, 102), Color.rgb(15, 23, 34)),
        floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

    // 雪地
    p.shader = LinearGradient(
        0f, h * 0.58f, 0f, h.toFloat(),
        intArrayOf(Color.rgb(156, 179, 209), Color.rgb(81, 103, 132)),
        null, Shader.TileMode.CLAMP
    )
    c.drawRect(0f, h * 0.58f, w.toFloat(), h.toFloat(), p)

    // 远处雪屋
    p.shader = null
    p.color = Color.rgb(38, 52, 72)
    val roof = Path().apply {
        moveTo(w * 0.48f, h * 0.40f)
        lineTo(w * 0.78f, h * 0.52f)
        lineTo(w * 0.18f, h * 0.52f)
        close()
    }
    c.drawPath(roof, p)
    p.color = Color.rgb(46, 61, 82)
    c.drawRect(w * 0.22f, h * 0.52f, w * 0.74f, h * 0.64f, p)

    // 暖窗灯
    p.color = Color.rgb(255, 217, 138)
    c.drawRect(w * 0.34f, h * 0.56f, w * 0.44f, h * 0.60f, p)
    c.drawRect(w * 0.54f, h * 0.56f, w * 0.64f, h * 0.60f, p)

    // 窗框
    p.color = Color.argb(200, 22, 32, 46)
    c.drawRect(w * 0.46f, 0f, w * 0.505f, h * 0.80f, p)
    c.drawRect(0f, h * 0.43f, w.toFloat(), h * 0.45f, p)

    // 黑猫剪影（右下）
    p.color = Color.rgb(7, 10, 15)
    val cat = Path().apply {
        moveTo(w * 0.56f, h * 0.86f)
        cubicTo(w * 0.55f, h * 0.70f, w * 0.63f, h * 0.65f, w * 0.72f, h * 0.65f)
        cubicTo(w * 0.81f, h * 0.65f, w * 0.89f, h * 0.70f, w * 0.88f, h * 0.86f)
        close()
    }
    c.drawPath(cat, p)
    // 猫耳
    val earL = Path().apply {
        moveTo(w * 0.66f, h * 0.67f); lineTo(w * 0.63f, h * 0.62f); lineTo(w * 0.69f, h * 0.65f); close()
    }
    val earR = Path().apply {
        moveTo(w * 0.78f, h * 0.67f); lineTo(w * 0.82f, h * 0.62f); lineTo(w * 0.75f, h * 0.65f); close()
    }
    c.drawPath(earL, p); c.drawPath(earR, p)

    // 雪点
    p.color = Color.argb(190, 255, 255, 255)
    val rnd = java.util.Random(42)
    repeat(90) {
        val x = rnd.nextFloat() * w
        val y = rnd.nextFloat() * h
        val r = 1.5f + rnd.nextFloat() * 3f
        c.drawCircle(x, y, r, p)
    }

    return bmp
}

/**
 * AGSL 实时液态玻璃着色器（Android 13+）
 * SDF 圆角矩形 -> 梯度法线 -> 斯涅尔近似折射 -> RGB 色散 -> 双光源高光 -> 菲涅尔边缘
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
    float2 refr = n * edge * (22.0 + 14.0 * uPress);
    float2 screenPos = fragCoord + uScreenOffset + refr;

    float disp = edge * 6.5;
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

    col += spec1 * float3(1.0, 0.99, 0.96) * mix(0.92, 0.52, uTheme);
    col += spec2 * float3(0.85, 0.93, 1.0) * mix(0.42, 0.26, uTheme);
    col += fres * float3(1.0) * mix(0.38, 0.24, uTheme);

    float ca = (cR.r - cB.b) * fres * 0.55;
    col += float3(ca, 0.0, -ca * 0.8);

    float rim = smoothstep(2.2, 0.0, abs(d + 1.6)) * mix(0.55, 0.35, uTheme);
    col += rim;

    float shadow = smoothstep(16.0, 0.0, d) * smoothstep(-2.0, 5.0, d) * 0.16;
    col -= shadow;

    return half4(half3(col), half(mask));
}
"""

/**
 * 全局背景 Bitmap + BitmapShader 提供者
 */
object GlassBackground {
    private var bgBitmap: Bitmap? = null
    private var bgShader: BitmapShader? = null
    private var screenW = 1
    private var screenH = 1

    fun ensure(w: Int, h: Int) {
        if (bgBitmap == null || screenW != w || screenH != h) {
            screenW = w
            screenH = h
            bgBitmap = createSnowNightBackground(w, h)
            bgShader = BitmapShader(bgBitmap!!, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
    }

    fun getShader(): BitmapShader? = bgShader
    fun getBitmap(): Bitmap? = bgBitmap
}

/**
 * 原生液态玻璃容器
 * Android 13+ 走 AGSL RuntimeShader 实时折射
 * 低版本自动退回半透明渐变玻璃
 */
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
    var boxSize by remember { mutableStateOf(Size.Zero) }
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
                boxSize = Size(it.size.width.toFloat(), it.size.height.toFloat())
            }
            .then(clickModifier)
    ) {
        // 玻璃层
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val r = with(density) { radius.toPx() }
            val corner = CornerRadius(r, r)

            if (Build.VERSION.SDK_INT >= 33 && w > 2f && h > 2f) {
                val shader = RuntimeShader(AGSL_LIQUID_GLASS)
                val bgShader = GlassBackground.getShader()
                if (bgShader != null) shader.setInputShader("uBg", bgShader)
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
                // 降级：半透明冷玻璃渐变 + 高光边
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
                    color = ComposeColor.White.copy(alpha = 0.7f),
                    size = size,
                    cornerRadius = corner,
                    style = Stroke(width = 1.2f)
                )
            }
        }

        // 内容层
        content()
    }
}
