package com.technophobia.numilb.service;

import com.technophobia.numilb.Config;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class InventoryValueScanner {
    public long onlineValue(ServerPlayer player) {
        long sum = 0L;
        if (Config.INCLUDE_MAIN.get()) {
            for (ItemStack stack : player.getInventory().items) {
                sum += stackValue(stack);
            }
        }
        if (Config.INCLUDE_OFFHAND.get()) {
            for (ItemStack stack : player.getInventory().offhand) {
                sum += stackValue(stack);
            }
        }
        if (Config.INCLUDE_ARMOR.get()) {
            for (ItemStack stack : player.getInventory().armor) {
                sum += stackValue(stack);
            }
        }
        return sum;
    }

    public long offlineValue(Path playerDataDir, UUID uuid) throws IOException {
        Path file = playerDataDir.resolve(uuid + ".dat");
        if (!Files.exists(file)) {
            return 0L;
        }
        CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
        ListTag inventory = root.getList("Inventory", Tag.TAG_COMPOUND);
        long sum = 0L;
        for (int i = 0; i < inventory.size(); i++) {
            CompoundTag itemTag = inventory.getCompound(i);
            int slot = itemTag.getByte("Slot");
            if (!includeSlot(slot)) {
                continue;
            }
            String itemId = itemTag.getString("id");
            int count = itemTag.contains("count", Tag.TAG_INT)
                    ? itemTag.getInt("count")
                    : itemTag.getByte("Count");
            sum += CurrencyValueResolver.valueOf(itemId, count);
        }
        return sum;
    }

    private static boolean includeSlot(int slot) {
        if (Config.INCLUDE_MAIN.get() && slot >= 0 && slot <= 35) {
            return true;
        }
        if (Config.INCLUDE_ARMOR.get() && slot >= 100 && slot <= 103) {
            return true;
        }
        return Config.INCLUDE_OFFHAND.get() && (slot == -106 || slot == 150);
    }

    private static long stackValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0L;
        }
        return CurrencyValueResolver.valueOf(stack.getItemHolder().unwrapKey().orElseThrow().location().toString(), stack.getCount());
    }
}
