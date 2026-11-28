package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- design colours (sampled from the Kavach reference screenshots)
val KBrandBlue = Color(0xFF015FFC)
val KBrandViolet = Color(0xFF8B22FC)
val KIce = Color(0xFFF1F4FE)
val KNavy = Color(0xFF032C94)
val KSlate = Color(0xFF4B587C)
val KBorder = Color(0xFFDCE6FC)
val KSuccess = Color(0xFF0FA968)

/**
 * Looks a picture up by name at run time. If the picture file was not uploaded to
 * res/drawable yet, it simply returns 0 and the app still builds and runs (just without that picture).
 */
@Composable
fun rememberDrawableId(name: String): Int {
    val ctx = LocalContext.current
    return remember(name) { ctx.resources.getIdentifier(name, "drawable", ctx.packageName) }
}

/** Soft ice-blue page with the blue sweep in the top-left corner and the layered waves at the bottom. */
@Composable
fun KavachAmbientBackground(
    modifier: Modifier = Modifier,
    showBottomWave: Boolean = true
) {
    val fullId = rememberDrawableId("user_full_background")
    val topId = rememberDrawableId("user_pairing_top_corner")
    val waveId = rememberDrawableId("user_main_bottom_wave")
    Box(modifier = modifier.fillMaxSize().background(KIce)) {
        if (fullId != 0) {
            // ONE full-screen picture (waves top + globe/waves bottom) behind every tab
            Image(
                painter = painterResource(id = fullId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            return@Box
        }
        if (topId != 0) {
            Image(
                painter = painterResource(id = topId),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.align(Alignment.TopStart).width(230.dp).height(145.dp)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(180.dp)
                .background(Brush.radialGradient(listOf(Color(0x1C8B22FC), Color.Transparent)))
        )
        if (showBottomWave && waveId != 0) {
            Image(
                painter = painterResource(id = waveId),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            )
        }
    }
}

@Composable
fun KavachShieldBadge(sizeDp: Int = 44) {
    val id = rememberDrawableId("user_topbar_shield")
    if (id != 0) {
        Image(
            painter = painterResource(id = id),
            contentDescription = "Kavach P2P",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(KBrandBlue, KBrandViolet)))
        )
    }
}

/** Top bar: shield logo, "Kavach P2P", status line and the round language button. */
@Composable
fun KavachTopBar(
    subtitle: String,
    isStatusPositive: Boolean,
    onLanguageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KavachShieldBadge(sizeDp = 42)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = KNavy, fontWeight = FontWeight.Bold)) { append("Kavach ") }
                    withStyle(SpanStyle(color = KBrandViolet, fontWeight = FontWeight.Bold)) { append("P2P") }
                },
                fontSize = 21.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isStatusPositive) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(KSuccess))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = if (isStatusPositive) KSuccess else KSlate
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, KBorder),
            shadowElevation = 2.dp
        ) {
            IconButton(
                onClick = onLanguageClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Language, contentDescription = "Language", tint = KBrandBlue)
            }
        }
    }
}

/** Blue -> violet pill button (Start Call etc.). */
@Composable
fun KavachGradientPill(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(50),
        modifier = modifier
            .height(46.dp)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = RoundedCornerShape(50),
                ambientColor = KBrandBlue,
                spotColor = KBrandViolet
            )
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        if (enabled) listOf(KBrandBlue, KBrandViolet)
                        else listOf(Color(0xFFAAB8DA), Color(0xFFBFAEE0))
                    ),
                    RoundedCornerShape(50)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(text = text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** The glowing round picture used on call screens. Falls back to a gradient circle + icon. */
@Composable
fun KavachOrb(
    drawableName: String,
    fallbackIcon: ImageVector,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val id = rememberDrawableId(drawableName)
    if (id != 0) {
        Image(
            painter = painterResource(id = id),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape)   // round, no square corners
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(KBrandBlue, KBrandViolet))),
            contentAlignment = Alignment.Center
        ) {
            Icon(fallbackIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size / 2))
        }
    }
}
