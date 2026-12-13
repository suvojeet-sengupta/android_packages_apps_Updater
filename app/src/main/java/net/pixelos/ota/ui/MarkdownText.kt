/*
 * SPDX-FileCopyrightText: 2026 PixelOS
 * SPDX-License-Identifier: Apache-2.0
 */

package net.pixelos.ota.ui

import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.core.MarkwonTheme

// Markwon's defaults (2x, 1.5x ... with a rule under h1 and h2) are sized for
// a document page; in a card or a sheet they dwarf the screen's own titles.
private val HeadingSizes = floatArrayOf(1.3f, 1.15f, 1.05f, 1f, 1f, 1f)

// A little air between lines keeps long bullet lists readable.
private const val LineSpacingMultiplier = 1.15f

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary.toArgb()
    val ruleColor = MaterialTheme.colorScheme.outlineVariant.toArgb()
    val markwon = remember(context, linkColor, ruleColor) {
        Markwon.builder(context)
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder
                        .headingTextSizeMultipliers(HeadingSizes)
                        .headingBreakHeight(0)
                        .linkColor(linkColor)
                        .thematicBreakColor(ruleColor)
                }
            })
            .build()
    }
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val textSize = MaterialTheme.typography.bodyMedium.fontSize.value

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            TextView(viewContext).apply {
                movementMethod = LinkMovementMethod.getInstance()
                setLineSpacing(0f, LineSpacingMultiplier)
            }
        },
        update = { textView ->
            textView.setTextColor(textColor)
            textView.textSize = textSize
            markwon.setMarkdown(textView, markdown)
        },
    )
}
