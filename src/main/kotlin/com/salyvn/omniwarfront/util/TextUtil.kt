package com.salyvn.omniwarfront.util

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer

object TextUtil {

    private val mini = MiniMessage.miniMessage()
    private val legacyAmp = LegacyComponentSerializer.builder()
        .character('&')
        .hexColors()
        .useUnusualXRepeatedCharacterHexFormat()
        .build()
    private val plainSerializer = PlainTextComponentSerializer.plainText()

    fun colorize(raw: String): Component {
        if (raw.isEmpty()) return Component.empty()
        val looksMini = raw.contains('<') && raw.contains('>')
        return if (looksMini) {
            try {
                mini.deserialize(raw)
            } catch (_: Exception) {
                legacyAmp.deserialize(raw)
            }
        } else {
            legacyAmp.deserialize(raw)
        }
    }

    fun guiComponent(raw: String): Component =
        colorize(raw).decoration(TextDecoration.ITALIC, false)

    fun guiLore(lines: List<String>): List<Component> =
        lines.map { guiComponent(it) }

    fun strip(raw: String): String = plainSerializer.serialize(colorize(raw))

    fun plain(component: Component): String = plainSerializer.serialize(component)

    fun formatDecimal(value: Double): String {
        val rounded = kotlin.math.round(value * 100.0) / 100.0
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }
}
