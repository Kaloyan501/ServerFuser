
package com.kaloyandonev.serverFuserVelocity.Commands;

import com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants;
import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverFuserVelocity.ShardInfo;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;

import com.velocitypowered.api.TextHolder;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.scoreboard.DisplaySlot;
import com.velocitypowered.api.scoreboard.NumberFormat;
import com.velocitypowered.api.scoreboard.ProxyObjective;
import com.velocitypowered.api.scoreboard.ProxyScore;
import com.velocitypowered.api.scoreboard.ProxyScoreboard;
import com.velocitypowered.api.scoreboard.ScoreboardManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;
import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.modHashSet;

public class Admin {

    private static final String STATUS_OBJECTIVE = "sf_interconnect";
    private static final int MAX_SIDEBAR_LINES = 15;

    private static final Set<UUID> STATUS_MENU_VIEWERS =
            ConcurrentHashMap.newKeySet();

    private static final AtomicBoolean REFRESH_TASK_STARTED =
            new AtomicBoolean(false);

    public static BrigadierCommand createAdminCommand(
            final ProxyServer proxy,
            final Object plugin
    ) {
        startStatusRefreshTask(proxy, plugin);

        LiteralCommandNode<CommandSource> mainNode =
                BrigadierCommand.literalArgumentBuilder("serverfuserinterconnect")
                        //.requires(source -> source.hasPermission("serverfuser.admin"))
                        .executes(context -> {
                            context.getSource().sendMessage(
                                    Component.text(
                                            "This command requires an argument.",
                                            NamedTextColor.RED
                                    )
                            );
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(
                                BrigadierCommand.literalArgumentBuilder("status")
                                        .executes(context ->
                                                showStatus(context.getSource())
                                        )
                        )
                        .then(
                                BrigadierCommand.literalArgumentBuilder("statusmenu")
                                        .executes(context ->
                                                toggleStatusMenu(context.getSource())
                                        )
                        )
                        .then(
                                BrigadierCommand.literalArgumentBuilder("resetBaseline")
                                        .then(
                                                BrigadierCommand.requiredArgumentBuilder("serverUuid", StringArgumentType.string())
                                                        .executes(context -> {
                                                                UUID serverUuid = UUID.fromString(context.getArgument("serverUuid", String.class));
                                                                return resetBaseline(context.getSource(), serverUuid);
                                                        })
                                        )
                        )
                        .build();

        return new BrigadierCommand(mainNode);
    }

    // --------------------------------------------------
    // Shared shard status classification
    // --------------------------------------------------

    private static NamedTextColor getShardStatusColor(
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

    private static String getShardDisplayName(
            ShardInfo.ShardInfoRecord shard
    ) {
        return shard.name() != null
                ? shard.name()
                : shard.uuid().toString();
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

    private static int resetBaseline(CommandSource source, UUID serverUuid) {
        ShardConnection conn = CONNECTIONS.get(serverUuid);
        if (conn == null) {
            source.sendMessage(
                    Component.text("Shard " + serverUuid + " is not connected to the interconnect.", NamedTextColor.RED)
            );
            return Command.SINGLE_SUCCESS;
        }

        synchronized (InterconnectRuntimeConstants.class) {
            InterconnectRuntimeConstants.dataVer = conn.dataVer();
            InterconnectRuntimeConstants.modHashSet = conn.modHashSet();
            InterconnectRuntimeConstants.baselineSet = true;
        }

        String hash = conn.modHashSet() == null
                ? "NONE"
                : HexFormat.of().formatHex(
                conn.modHashSet(),
                0,
                Math.min(5, conn.modHashSet().length)
        );

        source.sendMessage(
                Component.text("Baseline reset from shard ", NamedTextColor.WHITE)
                        .append(Component.text(serverUuid.toString(), NamedTextColor.YELLOW))
                        .append(Component.text(": dataVer=", NamedTextColor.WHITE))
                        .append(Component.text(String.valueOf(conn.dataVer()), NamedTextColor.YELLOW))
                        .append(Component.text(", modHashSet=", NamedTextColor.WHITE))
                        .append(Component.text(hash, NamedTextColor.YELLOW))
        );

        ServerFuserVelocity.logger.info("Baseline reset by admin from shard {}: dataVer={}, modHashSet={}",
                serverUuid, conn.dataVer(), hash);

        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Sidebar toggle command
    // --------------------------------------------------

    private static int toggleStatusMenu(CommandSource source) {
        if (!(source instanceof Player player)) {
            source.sendMessage(
                    Component.text(
                            "This command can only be used by players.",
                            NamedTextColor.RED
                    )
            );
            return Command.SINGLE_SUCCESS;
        }

        UUID uuid = player.getUniqueId();

        if (!STATUS_MENU_VIEWERS.add(uuid)) {
            STATUS_MENU_VIEWERS.remove(uuid);

            ProxyScoreboard scoreboard =
                    ScoreboardManager.getInstance().getProxyScoreboard(player);

            if (scoreboard.getObjective(STATUS_OBJECTIVE) != null) {
                scoreboard.unregisterObjective(STATUS_OBJECTIVE);
            }

            source.sendMessage(
                    Component.text(
                            "Interconnect status menu hidden.",
                            NamedTextColor.YELLOW
                    )
            );

            return Command.SINGLE_SUCCESS;
        }

        updateStatusMenu(player);

        source.sendMessage(
                Component.text(
                        "Interconnect status menu enabled.",
                        NamedTextColor.GREEN
                )
        );

        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Automatic status refresh
    // --------------------------------------------------

    private static void startStatusRefreshTask(
            ProxyServer proxy,
            Object plugin
    ) {
        if (!REFRESH_TASK_STARTED.compareAndSet(false, true)) {
            return;
        }

        proxy.getScheduler()
                .buildTask(plugin, () -> {
                    for (UUID uuid : STATUS_MENU_VIEWERS) {
                        Player player = proxy.getPlayer(uuid).orElse(null);

                        if (player == null) {
                            STATUS_MENU_VIEWERS.remove(uuid);
                            continue;
                        }

                        updateStatusMenu(player);
                    }
                })
                .repeat(1L, TimeUnit.SECONDS)
                .schedule();
    }

    // --------------------------------------------------
    // Sidebar rendering
    // --------------------------------------------------

    private static void updateStatusMenu(Player player) {
        ProxyScoreboard scoreboard =
                ScoreboardManager.getInstance().getProxyScoreboard(player);

        ProxyObjective objective = scoreboard.getObjective(STATUS_OBJECTIVE);

        if (objective == null) {
            objective = scoreboard.createObjective(
                    STATUS_OBJECTIVE,
                    builder -> builder
                            .title(TextHolder.of(
                                    Component.text(
                                            "Interconnect",
                                            NamedTextColor.AQUA
                                    )
                            ))
                            .displaySlot(DisplaySlot.SIDEBAR)
            );
        } else {
            objective.setTitle(TextHolder.of(
                    Component.text("Interconnect", NamedTextColor.AQUA)
            ));

            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        }

        objective.setNumberFormat(NumberFormat.blank());

        List<Component> lines = buildStatusLines();

        Set<String> activeHolders = new HashSet<>();

        // Update existing entries or create new ones.
        for (int i = 0; i < lines.size(); i++) {
            final int score = lines.size() - i;
            final String holder = "sf_line_" + i;
            final Component line = lines.get(i);

            activeHolders.add(holder);

            ProxyScore existing = objective.getScore(holder);

            // Avoid sending unnecessary scoreboard updates.
            if (existing != null
                    && existing.getScore() == score
                    && line.equals(existing.getDisplayName())) {
                continue;
            }

            objective.setScore(
                    holder,
                    builder -> builder
                            .score(score)
                            .displayName(line)
            );
        }

        // Remove entries that are no longer needed.
        List<String> obsoleteHolders = new ArrayList<>();

        for (ProxyScore score : objective.getAllScores()) {
            if (!activeHolders.contains(score.getHolder())) {
                obsoleteHolders.add(score.getHolder());
            }
        }

        for (String holder : obsoleteHolders) {
            objective.removeScore(holder);
        }
    }

    // --------------------------------------------------
    // Sidebar content generation
    // --------------------------------------------------

    private static List<Component> buildStatusLines() {
        List<Component> lines = new ArrayList<>();

        lines.add(
                Component.text("Uptime: ", NamedTextColor.GRAY)
                        .append(Component.text(
                                ServerFuserVelocity.getInterconnectUptime(),
                                NamedTextColor.YELLOW
                        ))
        );

        lines.add(
                Component.text("Port: ", NamedTextColor.GRAY)
                        .append(Component.text(
                                String.valueOf(ServerFuserVelocity.config
                                        .node("serverfuser-proxy", "port").getInt()),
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

        lines.add(
                Component.text("Baseline: ", NamedTextColor.GRAY)
                        .append(Component.text(
                                String.valueOf(InterconnectRuntimeConstants.dataVer),
                                NamedTextColor.YELLOW
                        ))
                        .append(Component.text(" / ", NamedTextColor.GRAY))
                        .append(Component.text(hash, NamedTextColor.WHITE))
        );

        lines.add(Component.text(" "));
        lines.add(Component.text("Shards:", NamedTextColor.AQUA));

        List<ShardInfo.ShardInfoRecord> shards = ShardInfo.shardInfos();

        int availableLines = MAX_SIDEBAR_LINES - lines.size();

        if (shards.isEmpty()) {
            lines.add(Component.text("No shards", NamedTextColor.GRAY));
        } else {
            boolean truncated = shards.size() > availableLines;

            int visibleShards = truncated
                    ? availableLines - 1
                    : shards.size();

            for (int i = 0; i < visibleShards; i++) {
                ShardInfo.ShardInfoRecord shard = shards.get(i);

                lines.add(
                        Component.text(
                                        getShardDisplayName(shard),
                                        NamedTextColor.WHITE
                                )
                                .append(Component.text(
                                        " \u25CF",
                                        getShardStatusColor(shard)
                                ))
                );
            }

            if (truncated) {
                lines.add(
                        Component.text(
                                "+" + (shards.size() - visibleShards) + " more shards",
                                NamedTextColor.GRAY
                        )
                );
            }
        }

        return lines;
    }
}
