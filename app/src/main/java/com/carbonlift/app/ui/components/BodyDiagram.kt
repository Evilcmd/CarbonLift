package com.carbonlift.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

/**
 * Anatomically proportioned Front & Back muscle figure rendered in a 100x190 vector coordinate space.
 * Unworked muscles render in neutral anatomical gray with subtle muscle-fiber contour lines;
 * worked muscles highlight in CarbonLift blue scaled by intensity (0f..1f).
 */
@Composable
fun MuscleBodyPair(
    muscleIntensities: Map<MuscleGroup, Float>,
    modifier: Modifier = Modifier,
    height: Dp = 155.dp
) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = modifier.height(height),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(100f / 190f)
        ) {
            drawAnatomicalFront(
                intensities = muscleIntensities,
                baseColor = colors.bodyBase,
                outlineColor = colors.bodyOutline,
                highlightColor = colors.primaryBlue
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(100f / 190f)
        ) {
            drawAnatomicalBack(
                intensities = muscleIntensities,
                baseColor = colors.bodyBase,
                outlineColor = colors.bodyOutline,
                highlightColor = colors.primaryBlue
            )
        }
    }
}

private fun resolveColor(
    muscle: MuscleGroup,
    intensities: Map<MuscleGroup, Float>,
    baseColor: Color,
    highlightColor: Color
): Color {
    val fullBody = intensities[MuscleGroup.FULL_BODY] ?: 0f
    val raw = maxOf(intensities[muscle] ?: 0f, fullBody * 0.65f).coerceIn(0f, 1f)
    return if (raw <= 0.01f) baseColor else lerp(baseColor, highlightColor, 0.42f + 0.58f * raw)
}

private class ScaledBodyDrawer(
    private val scope: DrawScope,
    private val scale: Float = minOf(scope.size.width / 100f, scope.size.height / 190f),
    private val originX: Float = (scope.size.width - 100f * scale) / 2f,
    private val originY: Float = (scope.size.height - 190f * scale) / 2f
) {
    private val strokeW = (1.1f * scale).coerceAtLeast(0.75f)

    fun x(v: Float): Float = originX + v * scale
    fun y(v: Float): Float = originY + v * scale

    fun drawPath(
        path: Path,
        fill: Color,
        outline: Color,
        drawOutline: Boolean = true
    ) {
        scope.drawPath(path, fill)
        if (drawOutline) {
            scope.drawPath(
                path,
                outline,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    fun mirroredPath(buildLeft: Path.(mirror: (Float) -> Float) -> Unit): Pair<Path, Path> {
        val left = Path().apply { buildLeft { it } }
        val right = Path().apply { buildLeft { 100f - it } }
        return left to right
    }

    fun drawMirrored(
        fill: Color,
        outline: Color,
        buildLeft: Path.(mx: (Float) -> Float) -> Unit
    ) {
        val (left, right) = mirroredPath(buildLeft)
        drawPath(left, fill, outline)
        drawPath(right, fill, outline)
    }
}

private fun DrawScope.drawAnatomicalFront(
    intensities: Map<MuscleGroup, Float>,
    baseColor: Color,
    outlineColor: Color,
    highlightColor: Color,
    d: ScaledBodyDrawer = ScaledBodyDrawer(this)
) {
    val silhouetteFill = baseColor.copy(alpha = 0.72f)
    val lineColor = outlineColor.copy(alpha = 0.75f)

    // 1. Full anatomical silhouette (Head, Neck, Torso, Arms, Legs, Feet)
    val head = Path().apply {
        moveTo(d.x(50f), d.y(5f))
        cubicTo(d.x(58f), d.y(5f), d.x(60f), d.y(13f), d.x(58f), d.y(20f))
        cubicTo(d.x(56f), d.y(25.5f), d.x(53f), d.y(27.5f), d.x(50f), d.y(27.5f))
        cubicTo(d.x(47f), d.y(27.5f), d.x(44f), d.y(25.5f), d.x(42f), d.y(20f))
        cubicTo(d.x(40f), d.y(13f), d.x(42f), d.y(5f), d.x(50f), d.y(5f))
        close()
    }
    d.drawPath(head, silhouetteFill, lineColor)

    val neckColor = resolveColor(MuscleGroup.NECK, intensities, baseColor, highlightColor)
    val neck = Path().apply {
        moveTo(d.x(44.5f), d.y(25.5f))
        lineTo(d.x(55.5f), d.y(25.5f))
        lineTo(d.x(57.5f), d.y(33.5f))
        lineTo(d.x(50f), d.y(36f))
        lineTo(d.x(42.5f), d.y(33.5f))
        close()
    }
    d.drawPath(neck, neckColor, lineColor)

    // Upper traps visible from front
    val trapsColor = resolveColor(MuscleGroup.TRAPS, intensities, baseColor, highlightColor)
    d.drawMirrored(trapsColor, lineColor) { mx ->
        moveTo(d.x(mx(43f)), d.y(31f))
        lineTo(d.x(mx(29f)), d.y(35.5f))
        lineTo(d.x(mx(34f)), d.y(37.5f))
        lineTo(d.x(mx(44f)), d.y(35f))
        close()
    }

    // Hands & Pelvis base
    d.drawMirrored(silhouetteFill, lineColor) { mx ->
        // Hand
        moveTo(d.x(mx(13f)), d.y(89f))
        cubicTo(d.x(mx(9f)), d.y(94f), d.x(mx(9f)), d.y(101f), d.x(mx(12.5f)), d.y(102f))
        cubicTo(d.x(mx(16f)), d.y(101f), d.x(mx(17.5f)), d.y(94f), d.x(mx(17f)), d.y(89f))
        close()
    }
    // Pelvis / groin bridge & knees & feet
    val pelvis = Path().apply {
        moveTo(d.x(35f), d.y(84f))
        lineTo(d.x(65f), d.y(84f))
        lineTo(d.x(68f), d.y(94f))
        lineTo(d.x(52f), d.y(99f))
        lineTo(d.x(50f), d.y(101f))
        lineTo(d.x(48f), d.y(99f))
        lineTo(d.x(32f), d.y(94f))
        close()
    }
    d.drawPath(pelvis, silhouetteFill, lineColor)

    // Knees & Feet
    d.drawMirrored(silhouetteFill, lineColor) { mx ->
        // Knee cap area
        moveTo(d.x(mx(33f)), d.y(133f))
        lineTo(d.x(mx(45f)), d.y(133f))
        lineTo(d.x(mx(44f)), d.y(141f))
        lineTo(d.x(mx(34f)), d.y(141f))
        close()
    }
    d.drawMirrored(silhouetteFill, lineColor) { mx ->
        // Foot
        moveTo(d.x(mx(35f)), d.y(176f))
        lineTo(d.x(mx(43f)), d.y(176f))
        cubicTo(d.x(mx(45f)), d.y(182f), d.x(mx(42f)), d.y(186f), d.x(mx(35f)), d.y(186f))
        cubicTo(d.x(mx(31f)), d.y(186f), d.x(mx(31f)), d.y(181f), d.x(mx(35f)), d.y(176f))
        close()
    }

    // 2. Chest (Pectoralis Major)
    val chestColor = resolveColor(MuscleGroup.CHEST, intensities, baseColor, highlightColor)
    d.drawMirrored(chestColor, lineColor) { mx ->
        moveTo(d.x(mx(49.2f)), d.y(36.5f))
        cubicTo(d.x(mx(42f)), d.y(35.5f), d.x(mx(32f)), d.y(36.5f), d.x(mx(27.5f)), d.y(41f))
        cubicTo(d.x(mx(26.5f)), d.y(47f), d.x(mx(28f)), d.y(53f), d.x(mx(34f)), d.y(54.5f))
        cubicTo(d.x(mx(41f)), d.y(55.5f), d.x(mx(48f)), d.y(53.5f), d.x(mx(49.2f)), d.y(50f))
        close()
    }

    // 3. Shoulders (Anterior & Lateral Delts)
    val shoulderColor = resolveColor(MuscleGroup.SHOULDERS, intensities, baseColor, highlightColor)
    d.drawMirrored(shoulderColor, lineColor) { mx ->
        moveTo(d.x(mx(28.5f)), d.y(36f))
        cubicTo(d.x(mx(21f)), d.y(36f), d.x(mx(17f)), d.y(42f), d.x(mx(17.5f)), d.y(50f))
        cubicTo(d.x(mx(19f)), d.y(53.5f), d.x(mx(24f)), d.y(54f), d.x(mx(27.5f)), d.y(49f))
        close()
    }

    // 4. Biceps
    val bicepsColor = resolveColor(MuscleGroup.BICEPS, intensities, baseColor, highlightColor)
    d.drawMirrored(bicepsColor, lineColor) { mx ->
        moveTo(d.x(mx(18f)), d.y(51f))
        cubicTo(d.x(mx(15.5f)), d.y(57f), d.x(mx(15.5f)), d.y(66f), d.x(mx(18.5f)), d.y(70f))
        lineTo(d.x(mx(24.5f)), d.y(69.5f))
        cubicTo(d.x(mx(26.5f)), d.y(63f), d.x(mx(27f)), d.y(55f), d.x(mx(26f)), d.y(50.5f))
        close()
    }

    // 5. Forearms
    val forearmColor = resolveColor(MuscleGroup.FOREARMS, intensities, baseColor, highlightColor)
    d.drawMirrored(forearmColor, lineColor) { mx ->
        moveTo(d.x(mx(17.5f)), d.y(70f))
        cubicTo(d.x(mx(13.5f)), d.y(75f), d.x(mx(12.5f)), d.y(83f), d.x(mx(13.5f)), d.y(89f))
        lineTo(d.x(mx(17.5f)), d.y(89f))
        cubicTo(d.x(mx(20.5f)), d.y(82f), d.x(mx(22.5f)), d.y(75f), d.x(mx(24f)), d.y(70f))
        close()
    }

    // 6. Side ribs / Lats peek + Obliques + 6-Pack Abdominals
    val latsColor = resolveColor(MuscleGroup.LATS, intensities, baseColor, highlightColor)
    d.drawMirrored(latsColor, lineColor) { mx ->
        moveTo(d.x(mx(28f)), d.y(51f))
        lineTo(d.x(mx(33f)), d.y(55f))
        lineTo(d.x(mx(35f)), d.y(68f))
        lineTo(d.x(mx(31f)), d.y(66f))
        close()
    }

    val absColor = resolveColor(MuscleGroup.ABDOMINALS, intensities, baseColor, highlightColor)
    // Obliques
    d.drawMirrored(absColor, lineColor) { mx ->
        moveTo(d.x(mx(33f)), d.y(55f))
        lineTo(d.x(mx(39f)), d.y(56f))
        lineTo(d.x(mx(39.5f)), d.y(84f))
        lineTo(d.x(mx(34f)), d.y(82f))
        cubicTo(d.x(mx(33f)), d.y(72f), d.x(mx(32.5f)), d.y(64f), d.x(mx(33f)), d.y(55f))
        close()
    }
    // 6-pack blocks
    for (row in 0..3) {
        val topY = 55.5f + row * 7.2f
        val botY = topY + 6.0f
        d.drawMirrored(absColor, lineColor) { mx ->
            moveTo(d.x(mx(40.2f)), d.y(topY))
            lineTo(d.x(mx(49.2f)), d.y(topY))
            lineTo(d.x(mx(49.2f)), d.y(botY))
            lineTo(d.x(mx(40.5f)), d.y(botY))
            close()
        }
    }

    // 7. Abductors / Adductors / Quadriceps
    val abductorColor = resolveColor(MuscleGroup.ABDUCTORS, intensities, baseColor, highlightColor)
    d.drawMirrored(abductorColor, lineColor) { mx ->
        moveTo(d.x(mx(32f)), d.y(91f))
        cubicTo(d.x(mx(28.5f)), d.y(98f), d.x(mx(29f)), d.y(108f), d.x(mx(31.5f)), d.y(114f))
        lineTo(d.x(mx(34f)), d.y(102f))
        close()
    }

    val adductorColor = resolveColor(MuscleGroup.ADDUCTORS, intensities, baseColor, highlightColor)
    d.drawMirrored(adductorColor, lineColor) { mx ->
        moveTo(d.x(mx(48.5f)), d.y(99f))
        lineTo(d.x(mx(43f)), d.y(97f))
        lineTo(d.x(mx(42.5f)), d.y(124f))
        cubicTo(d.x(mx(46f)), d.y(118f), d.x(mx(48f)), d.y(108f), d.x(mx(48.5f)), d.y(99f))
        close()
    }

    val quadColor = resolveColor(MuscleGroup.QUADRICEPS, intensities, baseColor, highlightColor)
    d.drawMirrored(quadColor, lineColor) { mx ->
        moveTo(d.x(mx(32.5f)), d.y(94f))
        lineTo(d.x(mx(43f)), d.y(97f))
        lineTo(d.x(mx(45f)), d.y(132f))
        cubicTo(d.x(mx(40f)), d.y(134f), d.x(mx(34f)), d.y(133f), d.x(mx(32f)), d.y(128f))
        cubicTo(d.x(mx(30.5f)), d.y(116f), d.x(mx(30.5f)), d.y(104f), d.x(mx(32.5f)), d.y(94f))
        close()
    }

    // 8. Calves / Shins
    val calfColor = resolveColor(MuscleGroup.CALVES, intensities, baseColor, highlightColor)
    d.drawMirrored(calfColor, lineColor) { mx ->
        moveTo(d.x(mx(34f)), d.y(141f))
        lineTo(d.x(mx(44f)), d.y(141f))
        cubicTo(d.x(mx(45.5f)), d.y(152f), d.x(mx(44f)), d.y(165f), d.x(mx(42.5f)), d.y(176f))
        lineTo(d.x(mx(35.5f)), d.y(176f))
        cubicTo(d.x(mx(33f)), d.y(163f), d.x(mx(32f)), d.y(151f), d.x(mx(34f)), d.y(141f))
        close()
    }
}

private fun DrawScope.drawAnatomicalBack(
    intensities: Map<MuscleGroup, Float>,
    baseColor: Color,
    outlineColor: Color,
    highlightColor: Color,
    d: ScaledBodyDrawer = ScaledBodyDrawer(this)
) {
    val silhouetteFill = baseColor.copy(alpha = 0.72f)
    val lineColor = outlineColor.copy(alpha = 0.75f)

    // 1. Head & Neck
    val head = Path().apply {
        moveTo(d.x(50f), d.y(5f))
        cubicTo(d.x(58f), d.y(5f), d.x(60f), d.y(13f), d.x(58f), d.y(20f))
        cubicTo(d.x(56f), d.y(25f), d.x(53f), d.y(27f), d.x(50f), d.y(27f))
        cubicTo(d.x(47f), d.y(27f), d.x(44f), d.y(25f), d.x(42f), d.y(20f))
        cubicTo(d.x(40f), d.y(13f), d.x(42f), d.y(5f), d.x(50f), d.y(5f))
        close()
    }
    d.drawPath(head, silhouetteFill, lineColor)

    val neckColor = resolveColor(MuscleGroup.NECK, intensities, baseColor, highlightColor)
    val neck = Path().apply {
        moveTo(d.x(44f), d.y(25f))
        lineTo(d.x(56f), d.y(25f))
        lineTo(d.x(57f), d.y(32f))
        lineTo(d.x(43f), d.y(32f))
        close()
    }
    d.drawPath(neck, neckColor, lineColor)

    // Hands & Knees & Feet
    d.drawMirrored(silhouetteFill, lineColor) { mx ->
        moveTo(d.x(mx(13f)), d.y(89f))
        cubicTo(d.x(mx(9f)), d.y(94f), d.x(mx(9f)), d.y(101f), d.x(mx(12.5f)), d.y(102f))
        cubicTo(d.x(mx(16f)), d.y(101f), d.x(mx(17.5f)), d.y(94f), d.x(mx(17f)), d.y(89f))
        close()
    }
    d.drawMirrored(silhouetteFill, lineColor) { mx ->
        moveTo(d.x(mx(33f)), d.y(135f))
        lineTo(d.x(mx(45f)), d.y(135f))
        lineTo(d.x(mx(44f)), d.y(141f))
        lineTo(d.x(mx(34f)), d.y(141f))
        close()
    }
    d.drawMirrored(silhouetteFill, lineColor) { mx ->
        moveTo(d.x(mx(35f)), d.y(176f))
        lineTo(d.x(mx(43f)), d.y(176f))
        cubicTo(d.x(mx(44f)), d.y(182f), d.x(mx(42f)), d.y(186f), d.x(mx(35f)), d.y(186f))
        cubicTo(d.x(mx(31f)), d.y(186f), d.x(mx(31f)), d.y(181f), d.x(mx(35f)), d.y(176f))
        close()
    }

    // 2. Traps (Diamond across upper spine)
    val trapsColor = resolveColor(MuscleGroup.TRAPS, intensities, baseColor, highlightColor)
    val traps = Path().apply {
        moveTo(d.x(43.5f), d.y(30f))
        lineTo(d.x(56.5f), d.y(30f))
        lineTo(d.x(68f), d.y(37f))
        lineTo(d.x(50f), d.y(53f))
        lineTo(d.x(32f), d.y(37f))
        close()
    }
    d.drawPath(traps, trapsColor, lineColor)

    // 3. Shoulders (Rear Delts)
    val shoulderColor = resolveColor(MuscleGroup.SHOULDERS, intensities, baseColor, highlightColor)
    d.drawMirrored(shoulderColor, lineColor) { mx ->
        moveTo(d.x(mx(29f)), d.y(36f))
        cubicTo(d.x(mx(21f)), d.y(36f), d.x(mx(17f)), d.y(42f), d.x(mx(17.5f)), d.y(50f))
        cubicTo(d.x(mx(20f)), d.y(53f), d.x(mx(25f)), d.y(53f), d.x(mx(28.5f)), d.y(47f))
        close()
    }

    // 4. Upper Back (Rhomboids / Infraspinatus)
    val upperBackColor = resolveColor(MuscleGroup.UPPER_BACK, intensities, baseColor, highlightColor)
    d.drawMirrored(upperBackColor, lineColor) { mx ->
        moveTo(d.x(mx(29f)), d.y(38f))
        lineTo(d.x(mx(49.2f)), d.y(52f))
        lineTo(d.x(mx(49.2f)), d.y(60f))
        lineTo(d.x(mx(32f)), d.y(53f))
        cubicTo(d.x(mx(28f)), d.y(49f), d.x(mx(27.5f)), d.y(43f), d.x(mx(29f)), d.y(38f))
        close()
    }

    // 5. Lats (V-taper wings)
    val latsColor = resolveColor(MuscleGroup.LATS, intensities, baseColor, highlightColor)
    d.drawMirrored(latsColor, lineColor) { mx ->
        moveTo(d.x(mx(27.5f)), d.y(49f))
        lineTo(d.x(mx(44f)), d.y(57f))
        lineTo(d.x(mx(42f)), d.y(76f))
        lineTo(d.x(mx(34f)), d.y(74f))
        cubicTo(d.x(mx(30f)), d.y(64f), d.x(mx(27f)), d.y(57f), d.x(mx(27.5f)), d.y(49f))
        close()
    }

    // 6. Lower Back (Erector Spinae)
    val lowerBackColor = resolveColor(MuscleGroup.LOWER_BACK, intensities, baseColor, highlightColor)
    d.drawMirrored(lowerBackColor, lineColor) { mx ->
        moveTo(d.x(mx(44f)), d.y(58f))
        lineTo(d.x(mx(49.3f)), d.y(60f))
        lineTo(d.x(mx(49.3f)), d.y(83f))
        lineTo(d.x(mx(38f)), d.y(82f))
        cubicTo(d.x(mx(39f)), d.y(74f), d.x(mx(41f)), d.y(66f), d.x(mx(44f)), d.y(58f))
        close()
    }

    // 7. Triceps & Forearms
    val tricepsColor = resolveColor(MuscleGroup.TRICEPS, intensities, baseColor, highlightColor)
    d.drawMirrored(tricepsColor, lineColor) { mx ->
        moveTo(d.x(mx(18f)), d.y(51f))
        cubicTo(d.x(mx(15.5f)), d.y(57f), d.x(mx(15.5f)), d.y(66f), d.x(mx(18.5f)), d.y(70f))
        lineTo(d.x(mx(24.5f)), d.y(69.5f))
        cubicTo(d.x(mx(26.5f)), d.y(63f), d.x(mx(27f)), d.y(55f), d.x(mx(26f)), d.y(50.5f))
        close()
    }

    val forearmColor = resolveColor(MuscleGroup.FOREARMS, intensities, baseColor, highlightColor)
    d.drawMirrored(forearmColor, lineColor) { mx ->
        moveTo(d.x(mx(17.5f)), d.y(70f))
        cubicTo(d.x(mx(13.5f)), d.y(75f), d.x(mx(12.5f)), d.y(83f), d.x(mx(13.5f)), d.y(89f))
        lineTo(d.x(mx(17.5f)), d.y(89f))
        cubicTo(d.x(mx(20.5f)), d.y(82f), d.x(mx(22.5f)), d.y(75f), d.x(mx(24f)), d.y(70f))
        close()
    }

    // 8. Glutes (Rounded)
    val glutesColor = resolveColor(MuscleGroup.GLUTES, intensities, baseColor, highlightColor)
    d.drawMirrored(glutesColor, lineColor) { mx ->
        moveTo(d.x(mx(35f)), d.y(82f))
        lineTo(d.x(mx(49.2f)), d.y(83f))
        lineTo(d.x(mx(49.2f)), d.y(102f))
        cubicTo(d.x(mx(42f)), d.y(105f), d.x(mx(34f)), d.y(103f), d.x(mx(31.5f)), d.y(96f))
        cubicTo(d.x(mx(31f)), d.y(90f), d.x(mx(32.5f)), d.y(85f), d.x(mx(35f)), d.y(82f))
        close()
    }

    // 9. Hamstrings
    val hamColor = resolveColor(MuscleGroup.HAMSTRINGS, intensities, baseColor, highlightColor)
    d.drawMirrored(hamColor, lineColor) { mx ->
        moveTo(d.x(mx(32f)), d.y(100f))
        cubicTo(d.x(mx(36f)), d.y(104f), d.x(mx(44f)), d.y(105f), d.x(mx(48f)), d.y(103f))
        lineTo(d.x(mx(45f)), d.y(135f))
        lineTo(d.x(mx(34f)), d.y(135f))
        cubicTo(d.x(mx(31f)), d.y(123f), d.x(mx(30.5f)), d.y(111f), d.x(mx(32f)), d.y(100f))
        close()
    }

    // 10. Calves (Gastrocnemius)
    val calfColor = resolveColor(MuscleGroup.CALVES, intensities, baseColor, highlightColor)
    d.drawMirrored(calfColor, lineColor) { mx ->
        moveTo(d.x(mx(34f)), d.y(141f))
        lineTo(d.x(mx(44f)), d.y(141f))
        cubicTo(d.x(mx(47f)), d.y(151f), d.x(mx(46f)), d.y(160f), d.x(mx(42f)), d.y(166f))
        lineTo(d.x(mx(42f)), d.y(176f))
        lineTo(d.x(mx(36f)), d.y(176f))
        lineTo(d.x(mx(36f)), d.y(166f))
        cubicTo(d.x(mx(32f)), d.y(160f), d.x(mx(31f)), d.y(151f), d.x(mx(34f)), d.y(141f))
        close()
    }
}

private fun muscleBadgeViewport(muscle: MuscleGroup): Pair<Float, Float> = when (muscle) {
    MuscleGroup.NECK -> 34f to 74f
    MuscleGroup.TRAPS -> 44f to 78f
    MuscleGroup.SHOULDERS -> 48f to 84f
    MuscleGroup.CHEST -> 49f to 84f
    MuscleGroup.UPPER_BACK -> 51f to 84f
    MuscleGroup.LATS -> 58f to 88f
    MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> 58f to 84f
    MuscleGroup.ABDOMINALS -> 67f to 84f
    MuscleGroup.LOWER_BACK -> 70f to 84f
    MuscleGroup.FOREARMS -> 72f to 88f
    MuscleGroup.GLUTES -> 93f to 82f
    MuscleGroup.ABDUCTORS -> 104f to 82f
    MuscleGroup.ADDUCTORS -> 108f to 82f
    MuscleGroup.QUADRICEPS -> 112f to 84f
    MuscleGroup.HAMSTRINGS -> 116f to 84f
    MuscleGroup.CALVES -> 156f to 80f
    MuscleGroup.FULL_BODY, MuscleGroup.CARDIO, MuscleGroup.OTHER -> 95.5f to 206f
}

/**
 * Circular muscle preview avatar used in missing-GIF exercise rows, Muscle Group selector & filters.
 */
@Composable
fun MuscleAvatarBadge(
    muscle: MuscleGroup,
    modifier: Modifier = Modifier,
    secondaryMuscles: List<MuscleGroup> = emptyList()
) {
    val colors = LocalCarbonLiftColors.current
    Canvas(modifier = modifier.clip(CircleShape)) {
        drawCircle(colors.surface)
        val isBack = muscle in setOf(
            MuscleGroup.LATS, MuscleGroup.UPPER_BACK, MuscleGroup.LOWER_BACK,
            MuscleGroup.TRAPS, MuscleGroup.TRICEPS, MuscleGroup.GLUTES,
            MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES
        )
        val map = buildMap {
            if (muscle == MuscleGroup.CARDIO) {
                put(MuscleGroup.FULL_BODY, 0.55f)
            } else {
                put(muscle, 1f)
            }
            secondaryMuscles.forEach { sec ->
                if (sec != muscle) put(sec, 0.45f)
            }
        }
        val (focusY, span) = muscleBadgeViewport(muscle)
        val scale = minOf(size.width, size.height) / span
        val originX = (size.width - 100f * scale) / 2f
        val originY = size.height / 2f - focusY * scale
        val drawer = ScaledBodyDrawer(
            scope = this,
            scale = scale,
            originX = originX,
            originY = originY
        )
        if (isBack) {
            drawAnatomicalBack(map, colors.bodyBase, colors.bodyOutline, colors.primaryBlue, drawer)
        } else {
            drawAnatomicalFront(map, colors.bodyBase, colors.bodyOutline, colors.primaryBlue, drawer)
        }
        drawCircle(
            color = colors.divider,
            style = Stroke(width = 0.75.dp.toPx())
        )
    }
}
