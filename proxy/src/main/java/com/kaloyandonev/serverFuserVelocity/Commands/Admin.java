
package com.kaloyandonev.serverFuserVelocity.Commands;

import com.kaloyandonev.serverFuserVelocity.Commands.OptionalExtensions.OptionalSidebar;
import com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants;
import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverFuserVelocity.ShardInfo;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;
import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.PENDING;
import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.modHashSet;

public class Admin {



    public static BrigadierCommand createAdminCommand(final ProxyServer proxy, final Object plugin) {
        boolean sidebar = proxy.getPluginManager().isLoaded("velocity-scoreboard-api"); // same id as in your @Dependency

        LiteralArgumentBuilder<CommandSource> root =
                BrigadierCommand.literalArgumentBuilder("sfi")
                        .requires(source -> source.hasPermission("serverfuser.admin"))
                        .executes(context -> {
                            context.getSource().sendMessage(Component.text("This command requires an argument.", NamedTextColor.RED));
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(BrigadierCommand.literalArgumentBuilder("status")
                                .executes(context -> showStatus(context.getSource())))
                        .then(BrigadierCommand.literalArgumentBuilder("resetBaseline")
                                .executes(context -> resetBaseline(context.getSource())));

        if (sidebar) {
            OptionalSidebar.startStatusRefreshTask(proxy, plugin);
            root.then(BrigadierCommand.literalArgumentBuilder("statusmenu")
                    .executes(context -> OptionalSidebar.toggleStatusMenu(context.getSource())));
        } else {
            ServerFuserVelocity.logger.info("velocity-scoreboard-api not found; statusmenu disabled");
        }

        return new BrigadierCommand(root.build());
    }

    // --------------------------------------------------
    // Shared shard status classification
    // --------------------------------------------------

    public static NamedTextColor getShardStatusColor(
            ShardInfo.ShardInfoRecord shard
    ) {
        if (shard.name() == null || !shard.registered()) {
            return NamedTextColor.YELLOW;
        }

        if (!shard.connected()) {
            return NamedTextColor.RED;
        }

        return NamedTextColor.GREEN;
    }

    private static String getShardStatusText(
            ShardInfo.ShardInfoRecord shard
    ) {
        if (shard.name() == null) {
            return "Unmapped";
        }

        if (!shard.registered()) {
            return "Bad Server Name";
        }

        if (!shard.connected()) {
            return "Offline";
        }

        return "Working";
    }

    public static String getShardDisplayName(
            ShardInfo.ShardInfoRecord shard
    ) {
        return shard.name() != null
                ? shard.name()
                : shard.uuid().toString();
    }

    public static long pendingOutgoing(UUID shard) {
        return PENDING.keySet().stream().filter(k -> k.sender().equals(shard)).count();
    }
    public static long pendingIncoming(UUID shard) {
        return PENDING.values().stream().filter(p -> p.target().equals(shard)).count();
    }

    // --------------------------------------------------
    // Regular status command
    // --------------------------------------------------

    private static int showStatus(CommandSource source) {
        List<ShardInfo.ShardInfoRecord> shards = ShardInfo.shardInfos();

        source.sendMessage(
                Component.text("Interconnect Status | Uptime: ", NamedTextColor.WHITE)
                        .append(Component.text(
                                ServerFuserVelocity.getInterconnectUptime(),
                                NamedTextColor.YELLOW
                        ))
                        .append(Component.text(" | Port: ", NamedTextColor.WHITE))
                        .append(Component.text(
                                ServerFuserVelocity.config
                                        .node("serverfuser-proxy", "port")
                                        .getInt(),
                                NamedTextColor.YELLOW
                        ))
        );

        String hash = modHashSet == null
                ? "NONE"
                : HexFormat.of().formatHex(
                modHashSet,
                0,
                Math.min(5, modHashSet.length)
        );

        source.sendMessage(
                Component.text("Baseline: ", NamedTextColor.WHITE)
                        .append(Component.text(
                                InterconnectRuntimeConstants.dataVer,
                                NamedTextColor.YELLOW
                        ))
                        .append(Component.text(" / ", NamedTextColor.WHITE))
                        .append(Component.text(hash, NamedTextColor.WHITE))
        );

        source.sendMessage(
                Component.text("Pending transfers: ", NamedTextColor.WHITE)
                        .append(Component.text(PENDING.size(),
                        PENDING.isEmpty() ? NamedTextColor.GREEN : NamedTextColor.YELLOW))
                );

        source.sendMessage(Component.text("Shard status: "));

        for (ShardInfo.ShardInfoRecord shard : shards) {
            UUID uuid = shard.uuid();

            NamedTextColor statusColor = getShardStatusColor(shard);
            String textStatus = getShardStatusText(shard);

            Component hover = Component.text("Shard name: ")
                    .append(Component.text(
                            shard.name() != null ? shard.name() : "NONE",
                            NamedTextColor.WHITE
                    ))
                    .append(Component.newline())
                    .append(Component.text("UUID: "))
                    .append(Component.text(uuid.toString(), NamedTextColor.WHITE))
                    .append(Component.newline())
                    .append(Component.text("Status: "))
                    .append(Component.text(textStatus, statusColor))
                    .append(Component.newline())
                    .append(Component.text("Pending: "))
                    .append(Component.text(pendingOutgoing(uuid) + " out / " + pendingIncoming(uuid) + " in",
                    NamedTextColor.WHITE))
                    .append(Component.newline())
                    .append(Component.text(
                            "Click the status icon to copy the shard UUID!",
                            NamedTextColor.YELLOW
                    ));

            source.sendMessage(
                    Component.text("    ")
                            .append(Component.text(
                                    getShardDisplayName(shard),
                                    NamedTextColor.WHITE
                            ))
                            .append(
                                    Component.text(" \u25CF", statusColor)
                                            .clickEvent(ClickEvent.copyToClipboard(
                                                    uuid.toString()
                                            ))
                                            .hoverEvent(HoverEvent.showText(hover))
                            )
            );
        }

        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Baseline reset command
    // --------------------------------------------------

    private static int resetBaseline(CommandSource source) {
        synchronized (InterconnectRuntimeConstants.class) {
            InterconnectRuntimeConstants.baselineSet = false;
            InterconnectRuntimeConstants.dataVer = 0;
            InterconnectRuntimeConstants.modHashSet = null;
        }

        CONNECTIONS.values().forEach(ShardConnection::close);

        source.sendMessage(Component.text(
                "Baseline cleared. The next shard to handshake sets the new one.", NamedTextColor.YELLOW));
        ServerFuserVelocity.logger.info("Baseline cleared by admin; next handshake sets it");
        return Command.SINGLE_SUCCESS;
    }
}
