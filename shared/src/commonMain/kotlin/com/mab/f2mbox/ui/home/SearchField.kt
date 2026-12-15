
package com.mab.f2mbox.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mab.f2mbox.ui.common.F2mButton
import com.mab.f2mbox.ui.common.rememberTvKeyboardGateState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.mab.f2mbox.ui.home.LocalHomeStrings

private val SearchButtonWidth = 160.dp

// Rectangle with a small radius, matching the outlined text field's
// corners (tv buttons default to a full pill).
private val SearchControlShape = RoundedCornerShape(4.dp)

/**
 * Always-visible search input for the home navigation block. tv-material
 * has no text field yet, so this uses compose material3's outlined field
 * restyled with the TV theme's colors.
 *
 * Desktop behavior: the field is always editable — click or focus it and
 * type; submitting via Enter (the field's search action) or the button
 * hands the trimmed query to [onSubmit]. Up/Down move the focus out of the
 * field TV-style (the desktop equivalent of Android's
 * `interceptDPadAndMoveFocus`, which is not implemented on desktop), while
 * Left/Right stay with the text cursor.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardGate = rememberTvKeyboardGateState()
    // Locale of the context (system language), not the forced RTL layout:
    // the typed text follows it — right-to-left in a Persian locale, with
    // the actual content still winning per first-strong bidi rule, so
    // English titles lay out left-to-right inside the same field.
    val localeIsRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var fieldValue by remember { mutableStateOf(TextFieldValue(query)) }
    LaunchedEffect(query) {
        if (fieldValue.text != query) {
            fieldValue = TextFieldValue(query, TextRange(query.length))
        }
    }
    LaunchedEffect(keyboardGate.readOnly) {
        if (!keyboardGate.readOnly) {
            val text = fieldValue.text
            fieldValue = fieldValue.copy(selection = TextRange(text.length))
        }
    }

    val submit = {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) onSubmit(trimmed)
    }

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            // Buttons stretch to the text field's height.
            modifier = Modifier.height(IntrinsicSize.Min)
        ) {
            F2mButton(
                onClick = { submit() },
                modifier = Modifier
                    .width(SearchButtonWidth)
                    .fillMaxHeight(),
                shape = SearchControlShape,
            ) {
                Box(
                    modifier = Modifier.fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = LocalHomeStrings.current.search,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            OutlinedTextField(
                value = fieldValue,
                onValueChange = { updated ->
                    fieldValue = updated
                    onQueryChange(updated.text)
                },
                readOnly = keyboardGate.readOnly,
                textStyle = TextStyle(
                    textDirection = if (localeIsRtl) {
                        TextDirection.ContentOrRtl
                    } else {
                        TextDirection.ContentOrLtr
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .then(keyboardGate.modifier)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            val text = fieldValue.text
                            fieldValue = fieldValue.copy(selection = TextRange(text.length))
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        // Preview phase, so the interception happens before
                        // the field's own key handling: Up/Down leave the
                        // field (single-line, so they have no text role),
                        // Left/Right keep moving the text cursor.
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.key) {
                                Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
                                Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
                                else -> false
                            }
                        } else {
                            false
                        }
                    },
                singleLine = true,
                placeholder = {
                    Text(
                        text = LocalHomeStrings.current.searchHint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Left,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        Text(
            text = LocalHomeStrings.current.searchHintDetail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Left,
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
        )
    }
}
