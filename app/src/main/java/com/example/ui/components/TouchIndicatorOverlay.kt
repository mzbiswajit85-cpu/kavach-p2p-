
package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun TouchIndicatorOverlay(
    x: Float,
    y: Float,
    visible: Boolean,
    modifier: Modifier = Modifier,
    dotSize: Dp = 18.dp
) {
    Box(modifier = modifier) {

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x.roundToInt(),
                            y.roundToInt()
                        )
                    }
                    .size(dotSize)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape
                    )
                    .background(
                        color = Color(0xFFFFD600),
                        shape = CircleShape
                    )
            )
        }
    }
}
