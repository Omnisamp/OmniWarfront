package com.salyvn.omniwarfront.util

import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin

object AttributeUtil {

    const val NAMESPACE = "omniwarfront"

    fun resolveAttribute(raw: String): Attribute? {
        val plain = raw.substringAfterLast('.').lowercase()
        val candidates = listOf(plain, "generic.$plain", raw.lowercase())
        for (candidate in candidates) {
            val key = NamespacedKey.minecraft(candidate)
            val attr = Registry.ATTRIBUTE.get(key)
            if (attr != null) return attr
        }
        return null
    }

    fun key(suffix: String): NamespacedKey {
        val safe = suffix.lowercase().replace(Regex("[^a-z0-9_./-]"), "_")
        return NamespacedKey(NAMESPACE, safe)
    }

    fun applyModifier(
        player: Player,
        attributeName: String,
        keySuffix: String,
        amount: Double,
        operation: AttributeModifier.Operation,
        plugin: JavaPlugin? = null
    ) {
        val attribute = resolveAttribute(attributeName)
        if (attribute == null) {
            plugin?.logger?.warning("Unknown attribute '$attributeName' for key '$keySuffix'.")
            return
        }
        val inst = player.getAttribute(attribute) ?: return
        val modKey = key(keySuffix)
        inst.modifiers.filter { it.key == modKey }.forEach { inst.removeModifier(it) }
        if (amount != 0.0) {
            inst.addModifier(AttributeModifier(modKey, amount, operation))
        }
        if (attribute == Attribute.MAX_HEALTH) {
            val maxHp = inst.value.coerceAtLeast(1.0)
            if (player.health > maxHp) player.health = maxHp
        }
    }

    fun stripByPrefix(player: Player, keyPrefix: String) {
        for (attribute in Registry.ATTRIBUTE) {
            val inst = player.getAttribute(attribute) ?: continue
            var removed = false
            inst.modifiers
                .filter { it.key.namespace == NAMESPACE && it.key.key.startsWith(keyPrefix) }
                .forEach {
                    inst.removeModifier(it)
                    removed = true
                }
            if (removed && attribute == Attribute.MAX_HEALTH) {
                val maxHp = inst.value.coerceAtLeast(1.0)
                if (player.health > maxHp) player.health = maxHp
            }
        }
    }
}
