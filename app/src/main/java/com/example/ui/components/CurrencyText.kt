package com.example.ui.components

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

private val DUPLICATE_CURRENCY_REGEX = Regex("""([₳₺]\s*)+""")
private const val INLINE_LIRA_ID = "anadolu_lira_inline"

/**
 * Clean duplicate currency symbols such as "₳ ₺", "₺ ₺", "₳ ₳", or legacy "₺" into a single "₳".
 */
fun sanitizeCurrencySymbols(raw: String): String {
    if (!raw.contains('₳') && !raw.contains('₺')) return raw
    return DUPLICATE_CURRENCY_REGEX.replace(raw) { matchResult ->
        val trailingSpace = if (matchResult.value.endsWith(" ")) " " else ""
        "₳$trailingSpace"
    }
}

private fun String.withInlineLiraIcon(): AnnotatedString {
    val builder = AnnotatedString.Builder()
    var i = 0
    while (i < this.length) {
        val ch = this[i]
        if (ch == '₳') {
            builder.appendInlineContent(INLINE_LIRA_ID, "₳")
        } else {
            builder.append(ch)
        }
        i++
    }
    return builder.toAnnotatedString()
}

private fun createLiraInlineContent(
    fontSize: TextUnit,
    tint: Color
): InlineTextContent {
    val validSp = if (fontSize != TextUnit.Unspecified && fontSize.value > 0f) fontSize else androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp)
    val iconSizeSp = validSp * 1.12f
    return InlineTextContent(
        placeholder = androidx.compose.ui.text.Placeholder(
            width = iconSizeSp,
            height = iconSizeSp,
            placeholderVerticalAlign = androidx.compose.ui.text.PlaceholderVerticalAlign.Center
        )
    ) {
        AnadoluLiraIcon(
            size = androidx.compose.ui.unit.Dp(validSp.value * 1.08f)
        )
    }
}

/**
 * Drop-in replacement for [Text] that automatically intercepts any `₳` or `₺` character,
 * deduplicates double currency prefixes (`₳ ₺`), and replaces it with the custom [AnadoluLiraIcon] vector graphic inline.
 */
@Composable
fun CurrencyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val sanitizedText = remember(text) { sanitizeCurrencySymbols(text) }

    if (!sanitizedText.contains('₳')) {
        Text(
            text = sanitizedText,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontStyle = fontStyle,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout,
            style = style
        )
        return
    }

    val effectiveFontSize = when {
        fontSize != TextUnit.Unspecified -> fontSize
        style.fontSize != TextUnit.Unspecified -> style.fontSize
        else -> LocalTextStyle.current.fontSize
    }

    val effectiveColor = when {
        color != Color.Unspecified -> color
        style.color != Color.Unspecified -> style.color
        else -> LocalTextStyle.current.color
    }

    val annotated = remember(sanitizedText) { sanitizedText.withInlineLiraIcon() }
    val inlineMap = remember(effectiveFontSize, effectiveColor) {
        mapOf(
            INLINE_LIRA_ID to createLiraInlineContent(
                fontSize = effectiveFontSize,
                tint = effectiveColor
            )
        )
    }

    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        inlineContent = inlineMap,
        onTextLayout = onTextLayout,
        style = style
    )
}
