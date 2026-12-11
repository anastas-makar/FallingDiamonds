package pro.progr.fallingdiamonds

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import pro.progr.diamondapi.AddDiamondsInterface
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun DraggableDiamond(
    @DrawableRes drawableId: Int,
    grid: Grid,
    slotNum: Int,
    onDragStarted: () -> Unit,
    onOverflowFallFinished: () -> Unit,
    viewModel: AddDiamondsInterface
) {
    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val offsetX = remember { Animatable(0f) }
    val wiggle = remember { Animatable(0f) }
    var shouldFindSlot by remember { mutableStateOf(true) }
    var isCollecting by remember { mutableStateOf(false) }
    val diamondPath = remember { mutableStateOf<DiamondPath?>(null) }

    data class Sparkle(
        val id: Int,
        var offset: Offset,
        var alpha: Float,
        val velocity: Offset,
        val birthTime: Long,
        val lifetime: Long = 1000L
    )

    val sparkles = remember { mutableStateListOf<Sparkle>() }

    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            sparkles.removeAll { now - it.birthTime > it.lifetime }
            sparkles.forEach {
                it.offset += it.velocity
                it.alpha *= 0.70f
            }
            delay(16L)
        }
    }

    LaunchedEffect(shouldFindSlot) {
        if (shouldFindSlot) {
            while (true) {
                delay(Random.nextLong(1500L, 3600L))
                wiggle.animateTo(4f, tween(65))
                wiggle.animateTo(-4f, tween(90))
                wiggle.animateTo(2f, tween(70))
                wiggle.animateTo(0f, tween(65))
            }
        } else {
            wiggle.snapTo(0f)
        }
    }

    LaunchedEffect(diamondPath.value) {
        val path = diamondPath.value ?: return@LaunchedEffect
        snapshotFlow { path.dropDown.value }.first { it }
        shouldFindSlot = false
        wiggle.snapTo(0f)
        offsetY.animateTo(
            targetValue = path.fallDownYOffset,
            animationSpec = tween(durationMillis = 260)
        )
        onOverflowFallFinished()
    }

    suspend fun collectIntoChest(path: DiamondPath) {
        if (isCollecting || !shouldFindSlot) return
        isCollecting = true
        viewModel.add(1)
        onDragStarted()

        offsetY.animateTo(
            targetValue = path.firstYOffset,
            animationSpec = tween(durationMillis = 1500),
            block = {
                if (path.firstYOffset > value + 10f) {
                    sparkles.add(
                        Sparkle(
                            id = sparkles.size,
                            offset = Offset(
                                offsetX.value + grid.gridWidth.value / grid.slots.size / 2 + Random.nextFloat() * 20f - 10f,
                                value + Random.nextFloat() * 20f - 10f
                            ),
                            alpha = 0.7f,
                            velocity = Offset(
                                Random.nextFloat() * 1.5f - 0.75f,
                                Random.nextFloat() * -2f - 0.5f
                            ),
                            birthTime = System.currentTimeMillis()
                        )
                    )
                }
            }
        )

        path.xOffset?.let { xOffset ->
            offsetX.animateTo(xOffset, animationSpec = tween(durationMillis = 800))
        }
        path.secondYOffset?.let { secondYOffset ->
            offsetY.animateTo(secondYOffset, animationSpec = tween(durationMillis = 200))
        }
        shouldFindSlot = false
        isCollecting = false
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize()) {
            sparkles.forEach {
                drawCircle(
                    color = Color.LightGray.copy(alpha = it.alpha),
                    radius = 10f,
                    center = it.offset
                )
            }
        }

        Image(
            painter = painterResource(id = drawableId),
            contentDescription = stringResource(R.string.falling_diamonds_diamond),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .graphicsLayer { rotationZ = wiggle.value }
                .clickable(enabled = shouldFindSlot && !isCollecting) {
                    coroutineScope.launch {
                        val path = grid.getDiamondPath(slotNum)
                        diamondPath.value = path
                        collectIntoChest(path)
                    }
                }
                .draggable(
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch { offsetY.snapTo(offsetY.value + delta) }
                    },
                    orientation = Orientation.Vertical,
                    onDragStarted = {
                        if (shouldFindSlot && !isCollecting) {
                            diamondPath.value = grid.getDiamondPath(slotNum)
                        }
                    },
                    onDragStopped = {
                        val path = diamondPath.value
                        if (path != null && shouldFindSlot && !isCollecting) {
                            coroutineScope.launch { collectIntoChest(path) }
                        } else if (path != null && !shouldFindSlot) {
                            val target = path.secondYOffset ?: path.firstYOffset
                            coroutineScope.launch {
                                offsetY.animateTo(target, animationSpec = tween(durationMillis = 1500))
                            }
                        }
                    }
                )
        )
    }
}
