package com.pocketai.app.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons

/**
 * The white message capsule: [+] text [mic or send].
 * Mic uses the phone's own speech recognizer (works in Bangla and English).
 */
@Composable
fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onPlus: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val heard = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!heard.isNullOrBlank()) onValueChange((value + " " + heard).trim())
        }
    }
    val shape = RoundedCornerShape(30.dp)
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp)
            .shadow(8.dp, shape, clip = false, ambientColor = Pocket.Ink.copy(alpha = 0.05f), spotColor = Pocket.Ink.copy(alpha = 0.05f))
            .clip(shape).background(Pocket.Surface).border(1.dp, Pocket.Line, shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleButton(PocketIcons.Plus, "Add or save", size = 46.dp, filled = Pocket.Soft, onClick = onPlus)
        Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            if (value.isEmpty()) Text(placeholder, style = PType.body, color = Pocket.Faint, maxLines = 1)
            BasicTextField(
                value = value, onValueChange = onValueChange,
                textStyle = PType.body.copy(color = Pocket.Ink),
                cursorBrush = SolidColor(Pocket.Ink),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (value.isNotBlank() && !busy) onSend() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isBlank()) {
            CircleButton(PocketIcons.Mic, "Voice input", size = 46.dp, filled = Pocket.Ink, tint = androidx.compose.ui.graphics.Color.White) {
                runCatching {
                    speech.launch(
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    )
                }
            }
        } else {
            CircleButton(PocketIcons.Send, if (busy) "Sending" else "Send", size = 46.dp, filled = if (busy) Pocket.Chip else Pocket.Lime) {
                if (!busy) onSend()
            }
        }
    }
}
