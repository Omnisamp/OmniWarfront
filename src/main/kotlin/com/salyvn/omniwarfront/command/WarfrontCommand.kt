package com.salyvn.omniwarfront.command

import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.salyvn.omniwarfront.OmniWarfrontPlugin
import com.salyvn.omniwarfront.util.TextUtil
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class WarfrontCommand(private val plugin: OmniWarfrontPlugin) {

    private val validModules = listOf("control-wards", "death-echo", "pvp-aura", "boss-contribution")

    @Suppress("UnstableApiUsage")
    fun register() {
        plugin.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val root = Commands.literal("warfront")
                .requires { it.sender.hasPermission("omniwarfront.use") || it.sender.hasPermission("omniwarfront.admin") }
                .executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openHub(player)
                    1
                }
                .then(Commands.literal("aura").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openAuraMenu(player)
                    1
                })
                .then(Commands.literal("wards").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openWardMenu(player)
                    1
                })
                .then(Commands.literal("echoes").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openEchoMenu(player)
                    1
                })
                .then(Commands.literal("bosses").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openBossMenu(player)
                    1
                })
                .then(
                    Commands.literal("ward")
                        .then(Commands.literal("plant").executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.controlWards.plantWard(player)
                            1
                        })
                )
                .then(
                    Commands.literal("admin")
                        .requires { it.sender.hasPermission("omniwarfront.admin") }
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.gui.openAdminMenu(player)
                            1
                        }
                )
                .then(
                    Commands.literal("toggle")
                        .requires { it.sender.hasPermission("omniwarfront.admin") }
                        .then(
                            Commands.argument("module", StringArgumentType.word())
                                .suggests { _, b ->
                                    for (m in validModules) b.suggest(m)
                                    b.buildFuture()
                                }
                                .executes { ctx ->
                                    val sender = ctx.source.sender
                                    val moduleKey = StringArgumentType.getString(ctx, "module").lowercase()
                                    if (moduleKey !in validModules) {
                                        sendMsg(sender, "unknown-module", "%module%" to moduleKey)
                                        return@executes 1
                                    }
                                    val next = !plugin.suiteConfig.isModuleEnabled(moduleKey)
                                    plugin.toggleModule(moduleKey, next)
                                    val state = if (next) plugin.suiteConfig.stateEnabledText else plugin.suiteConfig.stateDisabledText
                                    sendMsg(sender, "module-toggled", "%module%" to moduleKey, "%state%" to state)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("boost")
                        .requires { it.sender.hasPermission("omniwarfront.admin") }
                        .then(
                            Commands.argument("player", StringArgumentType.word())
                                .then(
                                    Commands.argument("amount", IntegerArgumentType.integer(-10000, 10000))
                                        .executes { ctx ->
                                            val sender = ctx.source.sender
                                            val targetName = StringArgumentType.getString(ctx, "player")
                                            val amount = IntegerArgumentType.getInteger(ctx, "amount")
                                            val target = Bukkit.getPlayerExact(targetName)
                                            if (target == null) {
                                                sendMsg(sender, "player-offline", "%player%" to targetName)
                                                return@executes 1
                                            }
                                            val updated = plugin.pvpAura.adjustAura(target, amount, notify = true)
                                            val tier = plugin.pvpAura.tierForAura(updated)
                                            val sign = if (amount >= 0) "+$amount" else amount.toString()
                                            sendMsg(
                                                sender,
                                                "aura-boosted",
                                                "%player%" to target.name,
                                                "%delta%" to sign,
                                                "%aura%" to updated.toString(),
                                                "%tier%" to tier.coloredName()
                                            )
                                            1
                                        }
                                )
                        )
                )
                .then(
                    Commands.literal("reload")
                        .requires { it.sender.hasPermission("omniwarfront.admin") }
                        .executes { ctx ->
                            plugin.reload()
                            sendMsg(ctx.source.sender, "reloaded")
                            1
                        }
                )
                .then(
                    Commands.literal("version")
                        .executes { ctx ->
                            sendMsg(
                                ctx.source.sender,
                                "version-info",
                                "%current%" to plugin.updateChecker.currentVersion,
                                "%status%" to plugin.updateChecker.statusSummary()
                            )
                            1
                        }
                )
                .build()

            event.registrar().register(root, "OmniWarfront open-world PvP and objective suite", listOf("wf", "omniwarfront", "conquest"))
        }
    }

    private fun requirePlayer(sender: CommandSender): Player? {
        val player = sender as? Player
        if (player == null) sendMsg(sender, "player-only")
        return player
    }

    private fun sendMsg(sender: CommandSender, key: String, vararg replacements: Pair<String, String>) {
        var text = plugin.suiteConfig.prefix() + plugin.suiteConfig.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        sender.sendMessage(TextUtil.colorize(text))
    }
}
