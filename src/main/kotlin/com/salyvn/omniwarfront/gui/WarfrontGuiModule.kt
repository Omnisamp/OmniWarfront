package com.salyvn.omniwarfront.gui

import com.salyvn.omniwarfront.OmniWarfrontPlugin
import com.salyvn.omniwarfront.config.GuiButtonSpec
import com.salyvn.omniwarfront.config.WarfrontConfig
import com.salyvn.omniwarfront.util.TextUtil
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack
import kotlin.math.roundToInt

class WarfrontGuiModule(
    private val plugin: OmniWarfrontPlugin,
    private val config: WarfrontConfig
) : Listener {

    private sealed class WarfrontHolder : InventoryHolder {
        lateinit var backing: Inventory
        override fun getInventory(): Inventory = backing
    }

    private class HubHolder : WarfrontHolder()
    private class AuraHolder : WarfrontHolder()
    private class WardHolder : WarfrontHolder()
    private class EchoHolder : WarfrontHolder()
    private class BossHolder : WarfrontHolder()
    private class AdminHolder : WarfrontHolder()

    fun openHub(player: Player) {
        val holder = HubHolder()
        val inv = Bukkit.createInventory(holder, config.hubSize, TextUtil.colorize(config.hubTitle))
        holder.backing = inv
        fillBackground(inv)

        val uuid = player.uniqueId
        val profile = plugin.playerStore.get(uuid)
        val tier = plugin.pvpAura.tierOf(uuid)

        placeFormattedButton(
            inv,
            config.hubAuraButton,
            "%tier_colored%" to tier.coloredName(),
            "%aura%" to profile.aura.toString(),
            "%kills%" to profile.kills.toString(),
            "%deaths%" to profile.deaths.toString()
        )
        placeFormattedButton(
            inv,
            config.hubWardButton,
            "%total_wards%" to plugin.controlWards.activeCount().toString(),
            "%own_wards%" to plugin.controlWards.countOf(uuid).toString(),
            "%max_wards%" to config.wardMaxPerPlayer.toString()
        )
        placeFormattedButton(
            inv,
            config.hubEchoButton,
            "%own_echoes%" to plugin.deathEchoes.countOf(uuid).toString(),
            "%total_echoes%" to plugin.deathEchoes.activeCount().toString()
        )
        placeFormattedButton(
            inv,
            config.hubBossButton,
            "%boss_kills%" to profile.bossKills.toString(),
            "%boss_damage%" to TextUtil.formatDecimal(profile.totalBossDamage),
            "%active_bosses%" to plugin.bossContribution.activeFightCount().toString()
        )
        if (player.hasPermission("omniwarfront.admin")) {
            placeFormattedButton(inv, config.hubAdminButton)
        }
        placeFormattedButton(inv, config.hubCloseButton)
        player.openInventory(inv)
    }

    fun openAuraMenu(player: Player) {
        val holder = AuraHolder()
        val inv = Bukkit.createInventory(holder, config.auraMenuSize, TextUtil.colorize(config.auraMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        val currentAura = plugin.pvpAura.auraOf(player.uniqueId)
        val currentTier = plugin.pvpAura.tierForAura(currentAura)
        for ((index, tier) in config.orderedAuraTiers.withIndex()) {
            val slot = config.auraMenuTierSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            val status = when {
                tier.id == currentTier.id -> config.auraStatusCurrent
                currentAura >= tier.minAura -> config.auraStatusUnlocked
                else -> config.auraStatusLocked
            }
            val lore = config.auraMenuTierLore.map { line ->
                line.replace("%min_aura%", tier.minAura.toString())
                    .replace("%hp%", TextUtil.formatDecimal(tier.maxHealthBonus))
                    .replace("%damage%", TextUtil.formatDecimal(tier.damageBonus))
                    .replace("%status%", status)
            }
            inv.setItem(slot, buildItem(tier.icon, tier.coloredName(), lore))
        }
        placeBackButton(inv, config.auraMenuBackSlot)
        player.openInventory(inv)
    }

    fun openWardMenu(player: Player) {
        val holder = WardHolder()
        val inv = Bukkit.createInventory(holder, config.wardMenuSize, TextUtil.colorize(config.wardMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        val now = System.currentTimeMillis()
        for ((index, ward) in plugin.controlWards.allWards().withIndex()) {
            val slot = config.wardMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            val ttl = ((ward.expiresAt - now) / 1000L).coerceAtLeast(0L)
            val pct = (ward.captureProgress * 100.0).roundToInt().coerceIn(0, 100)
            val lore = config.wardMenuEntryLore.map { line ->
                line.replace("%owner%", ward.ownerName)
                    .replace("%world%", ward.location.world?.name ?: "world")
                    .replace("%x%", ward.location.blockX.toString())
                    .replace("%y%", ward.location.blockY.toString())
                    .replace("%z%", ward.location.blockZ.toString())
                    .replace("%capture%", pct.toString())
                    .replace("%ttl%", ttl.toString())
            }
            inv.setItem(slot, buildItem(config.wardCrystalBlock, "&b${ward.ownerName}'s Ward", lore))
        }
        placeFormattedButton(
            inv,
            config.wardPlantButton,
            "%radius%" to TextUtil.formatDecimal(config.wardRadius)
        )
        placeBackButton(inv, config.wardMenuBackSlot)
        player.openInventory(inv)
    }

    fun openEchoMenu(player: Player) {
        val holder = EchoHolder()
        val inv = Bukkit.createInventory(holder, config.echoMenuSize, TextUtil.colorize(config.echoMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        val now = System.currentTimeMillis()
        for ((index, echo) in plugin.deathEchoes.allEchoes().withIndex()) {
            val slot = config.echoMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            val ttl = ((echo.expiresAt - now) / 1000L).coerceAtLeast(0L)
            val lore = config.echoMenuEntryLore.map { line ->
                line.replace("%owner%", echo.ownerName)
                    .replace("%world%", echo.location.world?.name ?: "world")
                    .replace("%x%", echo.location.blockX.toString())
                    .replace("%y%", echo.location.blockY.toString())
                    .replace("%z%", echo.location.blockZ.toString())
                    .replace("%xp%", echo.xp.toString())
                    .replace("%items%", echo.items.size.toString())
                    .replace("%ttl%", ttl.toString())
            }
            inv.setItem(slot, buildItem(config.echoCrystalBlock, "&d${echo.ownerName}'s Echo", lore))
        }
        placeBackButton(inv, config.echoMenuBackSlot)
        player.openInventory(inv)
    }

    fun openBossMenu(player: Player) {
        val holder = BossHolder()
        val inv = Bukkit.createInventory(holder, config.bossMenuSize, TextUtil.colorize(config.bossMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        val profile = plugin.playerStore.get(player.uniqueId)
        placeFormattedButton(
            inv,
            config.bossSummaryButton,
            "%boss_kills%" to profile.bossKills.toString(),
            "%top_finishes%" to profile.topFinishes.toString(),
            "%boss_damage%" to TextUtil.formatDecimal(profile.totalBossDamage)
        )

        val icons = listOf(Material.NETHERITE_INGOT, Material.DIAMOND, Material.GOLD_INGOT, Material.IRON_INGOT)
        for ((index, tier) in config.bossRewardTiers.withIndex()) {
            val slot = config.bossMenuTierSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            val lore = config.bossMenuTierLore.map { line ->
                line.replace("%percent%", TextUtil.formatDecimal(tier.minPercent * 100.0))
                    .replace("%xp%", tier.xpReward.toString())
            }
            val icon = icons.getOrElse(index) { Material.IRON_INGOT }
            inv.setItem(slot, buildItem(icon, tier.displayName, lore))
        }
        placeBackButton(inv, config.bossMenuBackSlot)
        player.openInventory(inv)
    }

    fun openAdminMenu(player: Player) {
        val holder = AdminHolder()
        val inv = Bukkit.createInventory(holder, config.adminGuiSize, TextUtil.colorize(config.adminGuiTitle))
        holder.backing = inv
        fillBackground(inv)

        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (spec.slot !in 0 until inv.size) continue
            val enabled = config.isModuleEnabled(moduleKey)
            val mat = if (enabled) spec.enabledMaterial else spec.disabledMaterial
            val stateText = if (enabled) config.stateEnabledText else config.stateDisabledText
            val lore = spec.lore.map { line ->
                line.replace("%state%", stateText)
                    .replace("%active_wards%", plugin.controlWards.activeCount().toString())
                    .replace("%active_echoes%", plugin.deathEchoes.activeCount().toString())
                    .replace("%active_bosses%", plugin.bossContribution.activeFightCount().toString())
            }
            inv.setItem(spec.slot, buildItem(mat, spec.name, lore))
        }

        placeFormattedButton(inv, config.adminShowcaseWardButton)
        placeFormattedButton(inv, config.adminShowcaseEchoButton)
        placeFormattedButton(
            inv,
            config.adminBoostAuraButton,
            "%amount%" to config.auraAdminBoostAmount.toString()
        )
        placeFormattedButton(inv, config.adminReloadButton)
        placeFormattedButton(inv, config.adminBackButton)
        player.openInventory(inv)
    }

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        val holder = event.view.topInventory.holder as? WarfrontHolder ?: return
        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        if (event.clickedInventory != event.view.topInventory) return
        val slot = event.slot

        when (holder) {
            is HubHolder -> handleHubClick(player, slot)
            is AuraHolder -> if (slot == config.auraMenuBackSlot) openHub(player)
            is WardHolder -> {
                when (slot) {
                    config.wardPlantButton.slot -> {
                        player.closeInventory()
                        plugin.controlWards.plantWard(player)
                    }
                    config.wardMenuBackSlot -> openHub(player)
                }
            }
            is EchoHolder -> if (slot == config.echoMenuBackSlot) openHub(player)
            is BossHolder -> if (slot == config.bossMenuBackSlot) openHub(player)
            is AdminHolder -> handleAdminClick(player, slot)
        }
    }

    private fun handleHubClick(player: Player, slot: Int) {
        when (slot) {
            config.hubAuraButton.slot -> openAuraMenu(player)
            config.hubWardButton.slot -> openWardMenu(player)
            config.hubEchoButton.slot -> openEchoMenu(player)
            config.hubBossButton.slot -> openBossMenu(player)
            config.hubAdminButton.slot -> if (player.hasPermission("omniwarfront.admin")) openAdminMenu(player)
            config.hubCloseButton.slot -> player.closeInventory()
        }
    }

    private fun handleAdminClick(player: Player, slot: Int) {
        if (!player.hasPermission("omniwarfront.admin")) {
            player.closeInventory()
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("no-permission")))
            return
        }

        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (slot == spec.slot) {
                val next = !config.isModuleEnabled(moduleKey)
                plugin.toggleModule(moduleKey, next)
                val stateText = if (next) config.stateEnabledText else config.stateDisabledText
                val msg = config.prefix() + config.message("module-toggled")
                    .replace("%module%", moduleKey)
                    .replace("%state%", stateText)
                player.sendMessage(TextUtil.colorize(msg))
                openAdminMenu(player)
                return
            }
        }

        when (slot) {
            config.adminShowcaseWardButton.slot -> {
                player.closeInventory()
                plugin.controlWards.plantShowcaseInFront(player)
            }
            config.adminShowcaseEchoButton.slot -> {
                player.closeInventory()
                plugin.deathEchoes.spawnTestEchoInFront(player)
            }
            config.adminBoostAuraButton.slot -> {
                val amount = config.auraAdminBoostAmount
                val nextAura = plugin.pvpAura.adjustAura(player, amount, notify = false)
                val tier = plugin.pvpAura.tierForAura(nextAura)
                val msg = config.prefix() + config.message("aura-boosted")
                    .replace("%player%", player.name)
                    .replace("%delta%", "+$amount")
                    .replace("%aura%", nextAura.toString())
                    .replace("%tier%", tier.coloredName())
                player.sendMessage(TextUtil.colorize(msg))
                openAdminMenu(player)
            }
            config.adminReloadButton.slot -> {
                plugin.reload()
                player.sendMessage(TextUtil.colorize(config.prefix() + config.message("reloaded")))
                openAdminMenu(player)
            }
            config.adminBackButton.slot -> openHub(player)
        }
    }

    private fun fillBackground(inv: Inventory) {
        val filler = ItemStack(config.fillerMaterial)
        val meta = filler.itemMeta
        if (meta != null) {
            meta.displayName(Component.empty())
            filler.itemMeta = meta
        }
        for (i in 0 until inv.size) inv.setItem(i, filler)
    }

    private fun placeBackButton(inv: Inventory, slot: Int) {
        if (slot !in 0 until inv.size) return
        val back = config.adminBackButton
        inv.setItem(slot, buildItem(back.material, back.name, back.lore))
    }

    private fun placeFormattedButton(inv: Inventory, spec: GuiButtonSpec, vararg replacements: Pair<String, String>) {
        if (spec.slot !in 0 until inv.size) return
        val lore = spec.lore.map { raw ->
            var line = raw
            for ((k, v) in replacements) line = line.replace(k, v)
            line
        }
        inv.setItem(spec.slot, buildItem(spec.material, spec.name, lore))
    }

    private fun buildItem(material: Material, name: String, lore: List<String>): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(name))
        if (lore.isNotEmpty()) meta.lore(TextUtil.guiLore(lore))
        item.itemMeta = meta
        return item
    }
}
