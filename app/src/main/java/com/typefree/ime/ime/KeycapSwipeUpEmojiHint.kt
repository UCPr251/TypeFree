package com.typefree.ime.ime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typefree.ime.ui.components.TypeFreeIcons
import com.typefree.ime.ui.theme.LocalTypeFreeKeyboardPalette

/**
 * Monochrome `↑` + smile hint for keys that swipe up into the emoji panel.
 * Uses a vector glyph so the keycap stays on the same black/white palette as the rest of the keyboard.
 */
@Composable
internal fun KeycapSwipeUpEmojiHint(
    modifier: Modifier = Modifier,
    arrowFontSp: Float = 9.5f,
    iconSizeDp: Float = 10.5f
) {
    val palette = LocalTypeFreeKeyboardPalette.current
    val metrics = LocalKeyboardMetrics.current
    val tint = palette.keyTextMuted.copy(alpha = 0.82f)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = "↑",
            style = TextStyle(
                color = tint,
                fontSize = (arrowFontSp * metrics.widthScale).sp,
                lineHeight = ((arrowFontSp + 1.5f) * metrics.widthScale).sp,
                fontWeight = FontWeight.SemiBold,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1
        )
        Icon(
            imageVector = TypeFreeIcons.EmojiSmile,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((iconSizeDp * metrics.widthScale).dp)
        )
    }
}
