package com.xiuxian.npcglass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.RuntimeShader
import android.graphics.RenderEffect
import android.os.Build

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 生成雪夜窗景+黑猫背景，供背景显示与玻璃折射共同采样
        val dm = resources.displayMetrics
        GlassBackground.ensure(dm.widthPixels, dm.heightPixels)

        setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                // 全屏雪夜黑猫背景
                val bmp = GlassBackground.getBitmap()
                if (bmp != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())
                        )
                    }
                }
                // 全部 UI + 原生 AGSL 液态玻璃
                XiuxianApp()
            }
        }
    }
}
