package com.technophobia.numilb.service;

import com.technophobia.numilb.CreateNumismaticsLeaderboard;
import dev.ithundxr.createnumismatics.content.backend.BankAccount;
import dev.ithundxr.createnumismatics.content.backend.BankSavedData;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

public final class NumismaticsBankValueProvider implements BankValueProvider {
    @Override
    public OptionalLong bankValue(MinecraftServer server, UUID playerId) {
        try {
            Map<UUID, BankAccount> accounts = BankSavedData.load(server).getAccounts();
            BankAccount account = accounts.get(playerId);
            return OptionalLong.of(account == null ? 0L : account.getBalance());
        } catch (Throwable t) {
            CreateNumismaticsLeaderboard.LOGGER.warn("Could not read Numismatics bank data for {}", playerId, t);
            return OptionalLong.empty();
        }
    }
}
