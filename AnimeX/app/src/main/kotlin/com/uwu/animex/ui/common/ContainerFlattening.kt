package com.uwu.animex.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uwu.animex.data.local.Appearance

@Composable
internal fun isContainerFlattened(id: String): Boolean =
    Appearance.settings.collectAsStateWithLifecycle().value.flattenedContainers.contains(id)

@Composable
internal fun ContainerSurface(
    id: String,
    shape: Shape,
    color: Color,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    removeWhenFlattened: Boolean = false,
    content: @Composable () -> Unit,
) {
    val flattened = isContainerFlattened(id)
    if (flattened && removeWhenFlattened) {
        content()
    } else {
        Surface(
            shape = if (flattened) RectangleShape else shape,
            color = if (flattened) Color.Transparent else color,
            contentColor = contentColor,
            modifier = modifier,
            content = content,
        )
    }
}

@Composable
internal fun Modifier.containerContentPadding(
    id: String,
    horizontal: Dp,
    vertical: Dp,
): Modifier =
    if (isContainerFlattened(id)) this else padding(horizontal = horizontal, vertical = vertical)
