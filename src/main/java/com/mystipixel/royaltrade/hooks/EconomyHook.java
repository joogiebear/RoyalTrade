package com.mystipixel.royaltrade.hooks;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Money, via Vault. The provider is looked up on every call, so an economy that registers after
 * RoyalTrade (or replaces another) is used at once. With no economy every balance reads zero, so coin
 * offers can't be confirmed but items still trade.
 */
public final class EconomyHook {

    private Economy economy;

    public EconomyHook() {
        economy();
    }

    private Economy economy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            return economy;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        announce(rsp);
        if (rsp != null && rsp.getProvider() != null) {
            economy = rsp.getProvider();
        }
        return economy;
    }

    public boolean isPresent() {
        return economy() != null;
    }

    public double balance(Player player) {
        return economy() == null ? 0.0 : economy.getBalance(player);
    }

    public boolean has(Player player, double amount) {
        if (amount <= 0) {
            return true;
        }
        return economy() != null && economy.has(player, amount);
    }

    public boolean withdraw(Player player, double amount) {
        if (amount <= 0) {
            return true;
        }
        return economy() != null && economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    public boolean deposit(Player player, double amount) {
        if (amount <= 0) {
            return true;
        }
        return economy() != null && economy.depositPlayer(player, amount).transactionSuccess();
    }

    public String format(double amount) {
        return economy() == null ? String.format("%,.2f", amount) : economy.format(amount);
    }

    // the economy last named in the log, so a provider is announced once and again only when it changes
    private Economy announced;

    private void announce(RegisteredServiceProvider<Economy> rsp) {
        Economy found = rsp == null ? null : rsp.getProvider();
        if (found != null && found != announced) {
            announced = found;
            JavaPlugin.getProvidingPlugin(getClass()).getLogger()
                    .info("Using Vault economy '" + found.getName() + "' from " + rsp.getPlugin().getName() + ".");
        }
    }
}
