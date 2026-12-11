package com.glasswave.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

/**
 * Floating glass search bar shown in the library's tab row. Matches the tab pill's height so
 * swapping between the tab bar and the field does not make the row jump.
 */
@Composable
fun GlassSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    placeholder: String = "Artists, songs, albums"
) {
    val keyboard = LocalSoftwareKeyboardController.current

    // Auto-focus as soon as the field replaces the tab bar, and pull up the keyboard.
    LaunchedEffect(Unit) {
        focusRequester?.requestFocus()
        keyboard?.show()
    }

    Row(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .liquidGlass(
                backdrop,
                quality,
                RoundedCornerShape(percent = 50),
                radius = 18.dp
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchGlyph(MistDim, size = 20)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Mist),
                cursorBrush = SolidColor(Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}
