package com.technophobia.numilb.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.technophobia.numilb.Config;
import com.technophobia.numilb.model.LeaderboardEntry;
import com.technophobia.numilb.model.LeaderboardSnapshot;
import com.technophobia.numilb.service.LeaderboardService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent;

public final class LeaderboardCommands {
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private LeaderboardCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("numilb")
                .then(Commands.literal("leaderboard")
                        .requires(src -> src.hasPermission(Config.VIEW_PERMISSION_LEVEL.get()))
                        .executes(ctx -> refreshAndList(ctx.getSource(), 1))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> refreshAndList(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page")))));
        dispatcher.register(root);
    }

    private static int refreshAndList(CommandSourceStack source, int page) {
        LeaderboardService.get(source.getServer()).refreshAsync(false);
        int boundedPageSize = Config.boundedPageSize(Config.DEFAULT_PAGE_SIZE.get());
        LeaderboardSnapshot snapshot = LeaderboardService.get(source.getServer()).currentSnapshot();
        List<LeaderboardEntry> entries = snapshot.page(Config.Metric.TOTAL, page, boundedPageSize);
        if (snapshot.bankUnavailable()) {
            source.sendSuccess(() -> Component.literal("[numilb] Bank data unavailable: showing inventory-only totals where necessary.").withStyle(ChatFormatting.RED), false);
        }
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No entries for page " + page + ".").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        sendHeader(source, snapshot, page, boundedPageSize);
        int startRank = (page - 1) * boundedPageSize + 1;
        for (int i = 0; i < entries.size(); i++) {
            int rank = startRank + i;
            LeaderboardEntry e = entries.get(i);
            source.sendSuccess(() -> row(rank, e), false);
        }
        source.sendSuccess(() -> controls(page, entries.size() == boundedPageSize), false);
        return entries.size();
    }

    private static void sendHeader(CommandSourceStack source, LeaderboardSnapshot snapshot, int page, int pageSize) {
        String refreshed = snapshot.lastRefreshEpochMillis() <= 0
                ? "n/a"
                : TS_FORMAT.format(Instant.ofEpochMilli(snapshot.lastRefreshEpochMillis()));
        MutableComponent title = Component.literal("=== Numismatics Leaderboard ===").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        MutableComponent meta = Component.literal("Page " + page + " | Size " + pageSize + " | Last " + refreshed + " | Auto " + Config.REFRESH_INTERVAL_SECONDS.get() + "s")
                .withStyle(ChatFormatting.DARK_GRAY);
        MutableComponent cols = Component.literal(String.format("%-4s %-16s %10s  %10s  %10s", "Rank", "Player", "Total", "Bank", "Inv"))
                .withStyle(ChatFormatting.GRAY);
        source.sendSuccess(() -> title, false);
        source.sendSuccess(() -> meta, false);
        source.sendSuccess(() -> cols, false);
    }

    private static MutableComponent row(int rank, LeaderboardEntry entry) {
        ChatFormatting rankColor = switch (rank) {
            case 1 -> ChatFormatting.GOLD;
            case 2 -> ChatFormatting.WHITE;
            case 3 -> ChatFormatting.RED;
            default -> ChatFormatting.GRAY;
        };
        String rankStr = "#" + rank;
        String player = trim(entry.playerName(), 16);
        String total = NumberFormatters.format(entry.totalValue());
        String bank = NumberFormatters.format(entry.bankValue());
        String inv = NumberFormatters.format(entry.inventoryValue());
        String line = String.format("%-4s %-16s %10s  %10s  %10s", rankStr, player, total, bank, inv);

        MutableComponent hover = Component.literal("UUID: " + entry.playerId()
                        + "\nTotal: " + total
                        + "\nBank: " + bank
                        + "\nInventory: " + inv
                        + "\nUpdated: " + TS_FORMAT.format(Instant.ofEpochMilli(entry.lastUpdatedEpochMillis())))
                .withStyle(ChatFormatting.GRAY);

        return Component.literal(line)
                .withStyle(ChatFormatting.GREEN)
                .withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)))
                .withStyle(style -> style.withColor(rankColor == ChatFormatting.GRAY ? ChatFormatting.GREEN.getColor() : rankColor.getColor()));
    }

    private static MutableComponent controls(int page, boolean hasNext) {
        MutableComponent prev = Component.literal("[Prev]").withStyle(page > 1 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY);
        if (page > 1) {
            prev = prev.withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/numilb leaderboard " + (page - 1)))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Go to previous page"))));
        }
        MutableComponent next = Component.literal("[Next]").withStyle(hasNext ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY);
        if (hasNext) {
            next = next.withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/numilb leaderboard " + (page + 1)))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Go to next page"))));
        }
        MutableComponent refresh = Component.literal("[Refresh]").withStyle(ChatFormatting.AQUA)
                .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/numilb leaderboard"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Refresh and show page 1"))));
        return Component.empty().append(prev).append(Component.literal(" ")).append(next).append(Component.literal(" ")).append(refresh);
    }

    private static String trim(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 1) + "~";
    }
}
