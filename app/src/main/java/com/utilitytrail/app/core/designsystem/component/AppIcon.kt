package com.utilitytrail.app.core.designsystem.component

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Another app's launcher icon. Decorative: always show the app's name next to it. */
@Composable
fun AppIcon(
    packageName: String,
    modifier: Modifier = Modifier,
) {
    val packageManager = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value =
            withContext(Dispatchers.IO) {
                try {
                    packageManager.getApplicationIcon(packageName).toBitmap(ICON_PIXELS, ICON_PIXELS).asImageBitmap()
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            }
    }
    Box(modifier = modifier) {
        icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.matchParentSize()) }
    }
}

private const val ICON_PIXELS = 144
