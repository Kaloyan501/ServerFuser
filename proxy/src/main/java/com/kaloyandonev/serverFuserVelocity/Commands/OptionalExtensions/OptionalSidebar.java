package com.kaloyandonev.serverFuserVelocity.Commands.OptionalExtensions;

import com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverFuserVelocity.ShardInfo;
import com.mojang.brigadier.Command;
import com.velocitypowered.api.TextHolder;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.scoreboard.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.kaloyandonev.serverFuserVelocity.Commands.Admin.getShardDisplayName;
import static com.kaloyandonev.serverFuserVelocity.Commands.Admin.getShardStatusColor;
import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.modHashSet;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.PENDING;

public class OptionalSidebar {

    private static final String STATUS_OBJECTIVE = "sf_interconnect";
    private static final int MAX_SIDEBAR_LINES = 15;

    private static final Set<UUID> STATUS_MENU_VIEWERS =
            ConcurrentHashMap.newKeySet();

    private static final AtomicBoolean REFRESH_TASK_STARTED =
            new AtomicBoolean(false);

    // --------------------------------------------------
    // Sidebar toggle command
    // --------------------------------------------------

    public static int toggleStatusMenu(CommandSource source) {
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

    public static void startStatusRefreshTask(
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

        lines.add(
                Component.text("Pending: ", NamedTextColor.GRAY)
                        .append(Component.text(String.valueOf(PENDING.size()),
                PENDING.isEmpty() ? NamedTextColor.GREEN : NamedTextColor.YELLOW))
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
