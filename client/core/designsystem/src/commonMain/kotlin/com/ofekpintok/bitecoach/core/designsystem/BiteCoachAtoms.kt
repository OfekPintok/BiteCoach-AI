package com.ofekpintok.bitecoach.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_open_drawer_menu
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_kcal_format
import org.jetbrains.compose.resources.stringResource

@Composable
public fun Modifier.pressScale(
    pressedScale: Float = 0.93f
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    return this
        .graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    val startTime = kotlin.time.Clock.System.now().toEpochMilliseconds()
                    val animJob = coroutineScope.launch {
                        scaleAnim.animateTo(
                            targetValue = pressedScale,
                            animationSpec = tween(durationMillis = 60, easing = FastOutSlowInEasing)
                        )
                    }
                    tryAwaitRelease()
                    val elapsedTime = kotlin.time.Clock.System.now().toEpochMilliseconds() - startTime
                    val remainingHold = (100L - elapsedTime).coerceAtLeast(0L)
                    if (remainingHold > 0L) {
                        delay(remainingHold.milliseconds)
                    }
                    animJob.cancel()
                    coroutineScope.launch {
                        scaleAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                dampingRatio = Spring.DampingRatioMediumBouncy
                            )
                        )
                    }
                }
            )
        }
}

@Composable
public fun Modifier.bounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.93f,
    onClick: () -> Unit
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }

    return this
        .graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onPress = {
                    val startTime = kotlin.time.Clock.System.now().toEpochMilliseconds()
                    val animJob = coroutineScope.launch {
                        scaleAnim.animateTo(
                            targetValue = pressedScale,
                            animationSpec = tween(durationMillis = 60, easing = FastOutSlowInEasing)
                        )
                    }
                    val released = tryAwaitRelease()
                    val elapsedTime = kotlin.time.Clock.System.now().toEpochMilliseconds() - startTime
                    val remainingHold = (100L - elapsedTime).coerceAtLeast(0L)
                    if (remainingHold > 0L) {
                        delay(remainingHold.milliseconds)
                    }
                    animJob.cancel()
                    coroutineScope.launch {
                        scaleAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                dampingRatio = Spring.DampingRatioMediumBouncy
                            )
                        )
                    }
                    if (released) {
                        onClick()
                    }
                }
            )
        }
}

/**
 * Provides the current height of the top bar including status bar insets.
 * Used by edge-to-edge scrollable screens to offset their initial content below the bar.
 */
public val LocalTopBarHeight: ProvidableCompositionLocal<Dp> = compositionLocalOf { 56.dp }

@Composable
public fun BiteCoachTopBar(
    title: String,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: androidx.compose.ui.graphics.vector.ImageVector = BiteCoachIcons.Menu,
    navigationContentDescription: String? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = BiteCoachColors.SurfaceWhite,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMenuClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = navigationIcon,
                    contentDescription = navigationContentDescription
                        ?: stringResource(Res.string.cd_open_drawer_menu),
                    tint = BiteCoachColors.TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                color = BiteCoachColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
public fun BcCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = BiteCoachColors.SurfaceWhite,
    borderColor: Color = BiteCoachColors.BorderSlate,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * BiteCoach "B" Cookie + Emerald Sparkle Brand Logo from Stitch `auth.html`.
 */
@Composable
public fun BiteCoachCookieLogo(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
) {
    val cookieSilhouette = androidx.compose.ui.graphics.Path().apply {
        // B-cookie silhouette with bite marks on top-right
        moveTo(392f, 280f)
        lineTo(554f, 280f)
        cubicTo(548f, 316f, 566f, 342f, 598f, 344f)
        cubicTo(594f, 382f, 622f, 412f, 661f, 408f)
        cubicTo(662f, 438f, 646f, 462f, 625f, 480f)
        cubicTo(666f, 504f, 684f, 546f, 684f, 592f)
        cubicTo(684f, 672f, 622f, 724f, 520f, 724f)
        lineTo(392f, 724f)
        cubicTo(336f, 724f, 312f, 696f, 312f, 640f)
        lineTo(312f, 360f)
        cubicTo(312f, 304f, 336f, 280f, 392f, 280f)
        close()
    }
    val topCutout = androidx.compose.ui.graphics.Path().apply {
        moveTo(440f, 381f)
        lineTo(488f, 381f)
        cubicTo(518f, 381f, 535f, 395f, 535f, 414f)
        cubicTo(535f, 433f, 518f, 447f, 488f, 447f)
        lineTo(440f, 447f)
        close()
    }
    val bottomCutout = androidx.compose.ui.graphics.Path().apply {
        moveTo(440f, 546f)
        lineTo(502f, 546f)
        cubicTo(538f, 546f, 559f, 562f, 559f, 582.5f)
        cubicTo(559f, 603f, 538f, 619f, 502f, 619f)
        lineTo(440f, 619f)
        close()
    }
    val sparklePath = androidx.compose.ui.graphics.Path().apply {
        moveTo(651f, 253f)
        quadraticTo(661f, 293f, 701f, 303f)
        quadraticTo(661f, 313f, 651f, 353f)
        quadraticTo(641f, 313f, 601f, 303f)
        quadraticTo(641f, 293f, 651f, 253f)
        close()
    }

    Canvas(modifier = modifier.size(size)) {
        val scaleX = this.size.width / 520f
        val scaleY = this.size.height / 550f
        val scale = minOf(scaleX, scaleY)
        val offsetX = -260f * scale + (this.size.width - 520f * scale) / 2f
        val offsetY = -220f * scale + (this.size.height - 550f * scale) / 2f

        val transformMatrix = androidx.compose.ui.graphics.Matrix().apply {
            translate(offsetX, offsetY)
            scale(scale, scale)
        }

        val scaledCookie = androidx.compose.ui.graphics.Path().apply {
            addPath(cookieSilhouette)
            transform(transformMatrix)
        }
        val scaledTopCutout = androidx.compose.ui.graphics.Path().apply {
            addPath(topCutout)
            transform(transformMatrix)
        }
        val scaledBottomCutout = androidx.compose.ui.graphics.Path().apply {
            addPath(bottomCutout)
            transform(transformMatrix)
        }
        val bBodyPath = androidx.compose.ui.graphics.Path().apply {
            op(scaledCookie, scaledTopCutout, androidx.compose.ui.graphics.PathOperation.Difference)
            op(this, scaledBottomCutout, androidx.compose.ui.graphics.PathOperation.Difference)
        }
        val scaledSparkle = androidx.compose.ui.graphics.Path().apply {
            addPath(sparklePath)
            transform(transformMatrix)
        }

        // Cookie body fill
        drawPath(path = bBodyPath, color = Color(0xFFF7C578))

        // Chocolate chips inside cookie
        val chips = listOf(
            Triple(368f, 344f, 18f),
            Triple(490f, 322f, 15f),
            Triple(584f, 434f, 16f),
            Triple(396f, 446f, 12f),
            Triple(486f, 492f, 17f),
            Triple(356f, 520f, 15f),
            Triple(401f, 581f, 10f),
            Triple(376f, 652f, 18f),
            Triple(520f, 662f, 16f),
            Triple(600f, 646f, 9f),
            Triple(623f, 570f, 17f),
        )
        chips.forEach { (cx, cy, r) ->
            drawCircle(
                color = Color(0xFF4A2B1D),
                radius = r * scale,
                center = androidx.compose.ui.geometry.Offset(offsetX + cx * scale, offsetY + cy * scale)
            )
        }

        // Cookie outline + B cutouts outline
        val outlineStroke = Stroke(
            width = 15f * scale,
            cap = StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        drawPath(path = scaledCookie, color = Color(0xFF4A2B1D), style = outlineStroke)
        drawPath(path = scaledTopCutout, color = Color(0xFF4A2B1D), style = outlineStroke)
        drawPath(path = scaledBottomCutout, color = Color(0xFF4A2B1D), style = outlineStroke)

        // Floating crumbs on right
        drawCircle(
            color = Color(0xFFF6C574),
            radius = 18f * scale,
            center = androidx.compose.ui.geometry.Offset(offsetX + 718f * scale, offsetY + 392f * scale)
        )
        drawCircle(
            color = Color(0xFFC8873A),
            radius = 18f * scale,
            center = androidx.compose.ui.geometry.Offset(offsetX + 718f * scale, offsetY + 392f * scale),
            style = Stroke(width = 6f * scale)
        )
        drawCircle(
            color = Color(0xFFE5A552),
            radius = 16f * scale,
            center = androidx.compose.ui.geometry.Offset(offsetX + 710f * scale, offsetY + 472f * scale)
        )
        drawCircle(
            color = Color(0xFFC8873A),
            radius = 16f * scale,
            center = androidx.compose.ui.geometry.Offset(offsetX + 710f * scale, offsetY + 472f * scale),
            style = Stroke(width = 6f * scale)
        )

        // Emerald sparkle star
        drawPath(path = scaledSparkle, color = Color(0xFF26B966))
        drawPath(
            path = scaledSparkle,
            color = Color(0xFF26B966),
            style = Stroke(
                width = 10f * scale,
                cap = StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
    }
}

@Composable
public fun LinearMeter(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = BiteCoachColors.SurfaceSubtle,
    height: Dp = 6.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

@Composable
public fun SegmentedHydrationBar(
    totalSegments: Int,
    consumedGlasses: Double,
    modifier: Modifier = Modifier,
    activeColor: Color = BiteCoachColors.HydrationCyan,
    trackColor: Color = BiteCoachColors.SurfaceSubtle
) {
    val safeSegments = totalSegments.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (index in 0 until safeSegments) {
            val fillFraction = (consumedGlasses - index).coerceIn(0.0, 1.0).toFloat()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(trackColor)
            ) {
                if (fillFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .background(activeColor)
                    )
                }
            }
        }
    }
}

@Composable
public fun CalorieRing(
    progress: Float,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    strokeWidth: Dp = 10.dp,
    progressColor: Color = BiteCoachColors.PrimaryEmerald,
    trackColor: Color = BiteCoachColors.SurfaceSubtle
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * clamped,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                color = BiteCoachColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = centerSubtitle,
                color = BiteCoachColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
public fun KcalBadge(
    caloriesText: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(BiteCoachColors.PrimaryEmeraldSurface)
            .border(1.dp, BiteCoachColors.PrimaryEmeraldLight, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(Res.string.unit_kcal_format, caloriesText),
            color = BiteCoachColors.PrimaryEmeraldDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
public fun SuggestionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(BiteCoachColors.SurfaceWhite)
            .border(1.dp, BiteCoachColors.BorderSlate, RoundedCornerShape(999.dp))
            .bounceClick(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = BiteCoachColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
public fun EmojiAvatar(
    emoji: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BiteCoachColors.SurfaceSubtle),
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = 18.sp)
    }
}

@Composable
public fun ChatBubble(
    text: String,
    isUser: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isUser) BiteCoachColors.PrimaryEmerald else BiteCoachColors.SurfaceWhite
    val textColor = if (isUser) Color.White else BiteCoachColors.TextPrimary
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (!isUser) Modifier.border(1.dp, BiteCoachColors.BorderSlate, shape) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 14.sp
        )
    }
}

@Preview
@Composable
private fun BcCardPreview() {
    BiteCoachTheme {
        BcCard {
            Text("Sample Card Content", color = BiteCoachColors.TextPrimary)
        }
    }
}

@Preview
@Composable
private fun LinearMeterPreview() {
    BiteCoachTheme {
        LinearMeter(progress = 0.65f, color = BiteCoachColors.PrimaryEmerald)
    }
}

@Preview
@Composable
private fun SegmentedHydrationBarPreview() {
    BiteCoachTheme {
        SegmentedHydrationBar(totalSegments = 8, consumedGlasses = 4.5)
    }
}

@Preview
@Composable
private fun CalorieRingPreview() {
    BiteCoachTheme {
        CalorieRing(
            progress = 0.75f,
            centerTitle = "1,850",
            centerSubtitle = "kcal remaining"
        )
    }
}

@Preview
@Composable
private fun KcalBadgePreview() {
    BiteCoachTheme {
        KcalBadge(caloriesText = "450")
    }
}

@Preview
@Composable
private fun SuggestionChipPreview() {
    BiteCoachTheme {
        SuggestionChip(label = "Log Breakfast", onClick = {})
    }
}

@Preview
@Composable
private fun EmojiAvatarPreview() {
    BiteCoachTheme {
        EmojiAvatar(emoji = "🥗")
    }
}

@Preview
@Composable
private fun ChatBubbleUserPreview() {
    BiteCoachTheme {
        ChatBubble(text = "I ate a bowl of oats with blueberries.", isUser = true)
    }
}

@Preview
@Composable
private fun ChatBubbleCoachPreview() {
    BiteCoachTheme {
        ChatBubble(text = "Great choice! That's around 320 kcal with good fiber.", isUser = false)
    }
}

@Preview
@Composable
private fun BiteCoachTopBarPreview() {
    BiteCoachTheme {
        BiteCoachTopBar(
            title = "Dashboard",
            onMenuClick = {}
        )
    }
}
