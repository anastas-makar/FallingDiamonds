package pro.progr.fallingdiamonds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pro.progr.diamondapi.AddDiamondsInterface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ChestParticle(
    val id: Long,
    val x: Float,
    val birthTime: Long,
    val lifetime: Long,
    val size: Float,
    val drift: Float,
    val color: Color,
    val isBubble: Boolean
)

private data class FireworkSpark(
    val id: Long,
    val origin: Offset,
    val velocity: Offset,
    val birthTime: Long,
    val lifetime: Long,
    val color: Color,
    val radius: Float
)

@Composable
fun Diamonds(viewModel: AddDiamondsInterface) {
    val rowWidth = remember { mutableStateOf(0) }
    val boxHeight = remember { mutableStateOf(0) }
    val screenWidth = remember { mutableStateOf(0) }
    val sundukHeight = remember { mutableStateOf(0) }
    val diamondCapHeight = remember { mutableStateOf(0) }
    val diamondHeight = remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val finalOffset = boxHeight.value - sundukHeight.value - diamondCapHeight.value

    val diamonds = listOf(
        R.drawable.diamond_green,
        R.drawable.diamond_navi,
        R.drawable.diamond_red,
        R.drawable.diamond_lilac,
        R.drawable.diamond_violet
    )
    val particles = remember { mutableStateListOf<ChestParticle>() }
    val fireworkSparks = remember { mutableStateListOf<FireworkSpark>() }
    var frameTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var nextParticleId by remember { mutableLongStateOf(0L) }
    var nextFireworkId by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            particles.removeAll { now - it.birthTime >= it.lifetime }
            fireworkSparks.removeAll { now - it.birthTime >= it.lifetime }

            val width = screenWidth.value.toFloat()
            val chestWidth = rowWidth.value.toFloat()
            if (width > 0f && chestWidth > 0f && sundukHeight.value > 0) {
                // Small, staggered streams rise from the open chest and fill the space
                // behind the diamonds and their existing fireworks.
                if (Random.nextFloat() < 0.42f && particles.size < 48) {
                    val colors = listOf(
                        Color(0xFFFFB52E), Color(0xFFFFD34F),
                        Color(0xFF34C6BE), Color(0xFFAC78F2), Color(0xFFFF7391)
                    )
                    val count = if (Random.nextFloat() < 0.18f) 2 else 1
                    val chestLeft = (width - chestWidth) / 2f
                    repeat(count) {
                        val size = Random.nextFloat() * 6f + 7f
                        val glowRadius = with(density) { size.dp.toPx() * 2.7f }
                        val horizontalRange = (chestWidth - glowRadius * 2f).coerceAtLeast(0f)
                        particles.add(
                            ChestParticle(
                                id = nextParticleId++,
                                x = chestLeft + glowRadius + Random.nextFloat() * horizontalRange,
                                birthTime = now,
                                lifetime = Random.nextLong(1700L, 2800L),
                                // Store visual dimensions in dp; Canvas converts them to pixels.
                                size = size,
                                drift = Random.nextFloat() * 16f - 8f,
                                color = colors.random(),
                                isBubble = Random.nextFloat() < 0.32f
                            )
                        )
                    }
                }

                // Keep the colorful burst effect in its own foreground layer.
                // Ambient stars stay behind the diamonds; these sparks render above them.
                if (Random.nextFloat() < 0.035f && fireworkSparks.size < 36) {
                    val chestTop = boxHeight.value - sundukHeight.value.toFloat()
                    val burstOrigin = Offset(
                        x = width * Random.nextFloat().coerceIn(0.24f, 0.76f),
                        y = (chestTop - with(density) { 24.dp.toPx() } - Random.nextFloat() * (boxHeight.value * 0.42f))
                            .coerceAtLeast(with(density) { 48.dp.toPx() })
                    )
                    val color = listOf(
                        Color(0xFFFFD54F), Color(0xFFFF6B8A), Color(0xFF53D9D1),
                        Color(0xFFB58AFF), Color(0xFFFF9F43)
                    ).random()
                    repeat(Random.nextInt(8, 13)) {
                        val angle = Random.nextFloat() * (2f * Math.PI.toFloat())
                        val speed = Random.nextFloat() * 95f + 45f
                        fireworkSparks.add(
                            FireworkSpark(
                                id = nextFireworkId++,
                                origin = burstOrigin,
                                velocity = Offset(
                                    x = kotlin.math.cos(angle) * speed,
                                    y = kotlin.math.sin(angle) * speed
                                ),
                                birthTime = now,
                                lifetime = Random.nextLong(650L, 1050L),
                                color = color,
                                radius = Random.nextFloat() * 2.5f + 2.5f
                            )
                        )
                    }
                }
            }
            frameTime = now
            delay(32L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                boxHeight.value = coordinates.size.height
                screenWidth.value = coordinates.size.width
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.sunduk),
            contentDescription = stringResource(R.string.falling_diamonds_chest),
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Ambient particles are intentionally behind the diamonds and the chest lid.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val now = frameTime
            val chestTop = size.height - sundukHeight.value.toFloat()
            val travel = (chestTop - 36.dp.toPx()).coerceAtLeast(size.height * 0.25f)
            val chestWidth = rowWidth.value.toFloat()
            val chestLeft = (size.width - chestWidth) / 2f

            particles.forEach { particle ->
                val progress = ((now - particle.birthTime).toFloat() / particle.lifetime).coerceIn(0f, 1f)
                val fadeIn = (progress / 0.12f).coerceIn(0f, 1f)
                val fadeOut = ((1f - progress) / 0.30f).coerceIn(0f, 1f)
                val alpha = minOf(fadeIn, fadeOut) * 0.95f
                val radius = particle.size.dp.toPx() * (0.75f + progress * 0.35f)
                val visualRadius = if (particle.isBubble) radius else radius * 2.7f
                val minX = chestLeft + visualRadius
                val maxX = chestLeft + chestWidth - visualRadius
                val center = Offset(
                    x = (particle.x + particle.drift.dp.toPx() * progress)
                        .coerceIn(minX.coerceAtMost(maxX), maxX.coerceAtLeast(minX)),
                    y = chestTop - progress * travel
                )

                if (particle.isBubble) {
                    drawCircle(
                        color = particle.color.copy(alpha = alpha * 0.12f),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = particle.color.copy(alpha = alpha * 0.92f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = (radius * 0.16f).coerceAtLeast(1.5.dp.toPx()))
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.95f),
                        radius = radius * 0.2f,
                        center = Offset(center.x - radius * 0.32f, center.y - radius * 0.34f)
                    )
                } else {
                    val pulse = 0.85f + 0.15f * sin(progress * PI * 8).toFloat()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(particle.color.copy(alpha = alpha * 0.4f), Color.Transparent),
                            center = center,
                            radius = radius * 2.7f
                        ),
                        radius = radius * 2.7f,
                        center = center
                    )
                    drawPath(
                        path = starPath(center, radius * pulse),
                        color = particle.color.copy(alpha = alpha)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.75f),
                        radius = radius * 0.16f,
                        center = center
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(with(LocalDensity.current) { rowWidth.value.toDp() })
                .wrapContentHeight()
                .onGloballyPositioned { coordinates ->
                    diamondCapHeight.value = coordinates.size.height / 4
                    diamondHeight.value = coordinates.size.height
                }
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                diamonds.forEachIndexed { index, drawableId ->
                    Box(modifier = Modifier.weight(0.1f)) {
                        val draggableDiamonds = remember { mutableStateListOf(0L) }
                        draggableDiamonds.forEach { diamondId ->
                            key(diamondId) {
                                DraggableDiamond(
                                    drawableId = drawableId,
                                    grid = grid,
                                    slotNum = index,
                                    onDragStarted = {
                                        draggableDiamonds.add((draggableDiamonds.lastOrNull() ?: 0L) + 1L)
                                    },
                                    onOverflowFallFinished = {
                                        draggableDiamonds.remove(diamondId)
                                    },
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bright, short-lived firework bursts sit above the ambient background and
        // diamonds, but below the chest lid.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val now = frameTime
            fireworkSparks.forEach { spark ->
                val progress = ((now - spark.birthTime).toFloat() / spark.lifetime).coerceIn(0f, 1f)
                val fadeIn = (progress / 0.08f).coerceIn(0f, 1f)
                val alpha = fadeIn * (1f - progress) * 0.95f
                val center = Offset(
                    x = spark.origin.x + spark.velocity.x * progress * 0.75f,
                    y = spark.origin.y + spark.velocity.y * progress * 0.75f
                )
                val radius = spark.radius * (1f - progress * 0.35f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(spark.color.copy(alpha = alpha), Color.Transparent),
                        center = center,
                        radius = radius * 4.5f
                    ),
                    radius = radius * 4.5f,
                    center = center
                )
                drawCircle(color = spark.color.copy(alpha = alpha), radius = radius, center = center)
                drawCircle(color = Color.White.copy(alpha = alpha * 0.9f), radius = radius * 0.35f, center = center)
            }
        }

        grid.gridWidth.value = rowWidth.value.toFloat()
        grid.gridHeight.value = finalOffset.toFloat()
        grid.diamondHeight.value = diamondHeight.value.toFloat()

        Image(
            painter = painterResource(id = R.drawable.polsunduka),
            contentDescription = stringResource(R.string.falling_diamonds_chest),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { coordinates ->
                    rowWidth.value = coordinates.size.width
                    sundukHeight.value = coordinates.size.height
                }
        )
    }

    DisposableEffect(Unit) {
        onDispose { grid.clearSlots() }
    }
}

private fun starPath(center: Offset, radius: Float): Path = Path().apply {
    val points = 10
    for (index in 0 until points) {
        val angle = -PI / 2.0 + index * PI / 5.0
        val pointRadius = if (index % 2 == 0) radius else radius * 0.43f
        val x = center.x + cos(angle).toFloat() * pointRadius
        val y = center.y + sin(angle).toFloat() * pointRadius
        if (index == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
