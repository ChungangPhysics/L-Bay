package com.cau.lift.ui.home

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// 화면 전환 후에도 작은 미리보기만 보관한다. 원본은 확대 화면이 닫히면 해제할 수 있다.
private val previews = object : LruCache<Int, Bitmap>(12 * 1024 * 1024) {
    override fun sizeOf(key: Int, value: Bitmap) = value.allocationByteCount
}

// 연속으로 층을 바꿔도 큰 비트맵 여러 장을 동시에 디코딩하지 않는다.
private val decoder = Dispatchers.Default.limitedParallelism(1)

internal fun previewSampleSize(width: Int): Int {
    var sample = 1
    while (width / sample >= 1024) sample *= 2
    return sample
}

private fun loadPlan(resources: Resources, @DrawableRes id: Int, fullSize: Boolean): Bitmap {
    if (!fullSize) previews.get(id)?.let { return it }
    val options = BitmapFactory.Options().apply { inScaled = false }
    if (!fullSize) {
        options.inJustDecodeBounds = true
        BitmapFactory.decodeResource(resources, id, options)
        options.inSampleSize = previewSampleSize(options.outWidth)
        options.inJustDecodeBounds = false
    }
    return checkNotNull(BitmapFactory.decodeResource(resources, id, options)).also {
        it.prepareToDraw()
        if (!fullSize) previews.put(id, it)
    }
}

@Composable
internal fun rememberFloorPlanPainter(@DrawableRes id: Int, fullSize: Boolean): BitmapPainter? {
    val resources = LocalContext.current.resources
    // 새 층의 마커 위에 직전 층의 그림이 한 프레임이라도 남지 않도록 상태 자체를 분리한다.
    return key(id, fullSize) {
        val preview = remember { previews.get(id)?.let { BitmapPainter(it.asImageBitmap()) } }
        produceState(preview) {
            if (fullSize || value == null) {
                val bitmap = withContext(decoder) { loadPlan(resources, id, fullSize) }
                value = BitmapPainter(bitmap.asImageBitmap())
            }
        }.value
    }
}
