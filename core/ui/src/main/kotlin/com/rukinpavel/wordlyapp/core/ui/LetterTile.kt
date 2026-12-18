package com.rukinpavel.wordlyapp.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rukinpavel.wordlyapp.core.model.LetterState

private const val FLIP_HALF_MS = 250
private const val FLIP_CAMERA_DISTANCE = 12f

internal fun shouldFlip(
    revealDelayMillis: Int?,
    shownState: LetterState,
    newState: LetterState,
): Boolean = revealDelayMillis != null && shownState == LetterState.INITIAL && newState != LetterState.INITIAL

@Composable
fun LetterTile(
    char: Char,
    state: LetterState,
    size: Dp,
    modifier: Modifier = Modifier,
    revealDelayMillis: Int? = null,
) {
    var shownState by remember { mutableStateOf(state) }
    val flipRotation = remember { Animatable(0f) }

    LaunchedEffect(state) {
        if (shouldFlip(revealDelayMillis, shownState, state)) {
            flipRotation.animateTo(90f, tween(FLIP_HALF_MS, delayMillis = revealDelayMillis ?: 0))
            shownState = state
            flipRotation.animateTo(0f, tween(FLIP_HALF_MS))
        } else {
            flipRotation.snapTo(0f)
            shownState = state
        }
    }

    val backgroundColor =
        when (shownState) {
            LetterState.INITIAL -> Color.Transparent
            LetterState.CORRECT -> WordleGreen
            LetterState.WRONG_POSITION -> WordleYellow
            LetterState.NOT_IN_WORD -> WordleDarkGray
        }

    val borderColor =
        when (shownState) {
            LetterState.INITIAL -> if (char == ' ') WordleDarkGray else WordleGray
            else -> backgroundColor
        }

    val textColor =
        when (shownState) {
            LetterState.INITIAL -> MaterialTheme.colorScheme.onBackground
            LetterState.CORRECT, LetterState.WRONG_POSITION -> Color.White
            LetterState.NOT_IN_WORD -> Color.White
        }

    val scale by animateFloatAsState(
        targetValue = if (char != ' ' && shownState == LetterState.INITIAL) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
        label = "PopAnimation",
    )

    val shape = RoundedCornerShape(size * 0.1f)
    val isFilled = char != ' '
    val fontSize = with(LocalDensity.current) { (size * 0.5f).toSp() }
    val borderWidth = (size * 0.04f).coerceAtLeast(1.dp)

    Surface(
        color = backgroundColor,
        modifier =
            modifier
                .size(size)
                .graphicsLayer {
                    val pop = if (char != ' ' && shownState == LetterState.INITIAL) scale else 1f
                    scaleX = pop
                    scaleY = pop
                    rotationX = flipRotation.value
                    cameraDistance = FLIP_CAMERA_DISTANCE * density
                }
                .shadow(if (isFilled) 2.dp else 0.dp, shape)
                .border(borderWidth, borderColor, shape),
        shape = shape,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = char.toString().uppercase(),
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LetterTilePreview() {
    WordlyTheme {
        Row(modifier = Modifier.padding(16.dp)) {
            LetterTile(char = 'W', state = LetterState.INITIAL, size = 48.dp)
            LetterTile(char = 'O', state = LetterState.CORRECT, size = 48.dp)
            LetterTile(char = 'R', state = LetterState.WRONG_POSITION, size = 48.dp)
            LetterTile(char = 'D', state = LetterState.NOT_IN_WORD, size = 48.dp)
            LetterTile(char = ' ', state = LetterState.INITIAL, size = 48.dp)
        }
    }
}
