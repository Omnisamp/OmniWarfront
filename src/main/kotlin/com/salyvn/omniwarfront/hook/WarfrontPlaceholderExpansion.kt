package com.salyvn.omniwarfront.hook

import com.salyvn.omniwarfront.OmniWarfrontPlugin
import com.salyvn.omniwarfront.util.TextUtil
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer

class WarfrontPlaceholderExpansion(
    private val plugin: OmniWarfrontPlugin
) : PlaceholderExpansion() {

    override fun getIdentifier(): String = "omniwarfront"

    override fun getAuthor(): String = "SalyVn"

    override fun getVersion(): String = plugin.pluginMeta.version

    override fun persist(): Boolean = true

    override fun onRequest(player: OfflinePlayer?, params: String): String {
        val uuid = player?.uniqueId ?: return ""
        val profile = plugin.playerStore.get(uuid)
        val tier = plugin.pvpAura.tierForAura(profile.aura)
        return when (params.lowercase()) {
            "aura" -> profile.aura.toString()
            "tier" -> tier.displayName
            "tier_colored" -> tier.coloredName()
            "kills" -> profile.kills.toString()
            "deaths" -> profile.deaths.toString()
            "active_wards" -> plugin.controlWards.countOf(uuid).toString()
            "active_echoes" -> plugin.deathEchoes.countOf(uuid).toString()
            "boss_kills" -> profile.bossKills.toString()
            "boss_damage" -> TextUtil.formatDecimal(profile.totalBossDamage)
            else -> ""
        }
    }
}
