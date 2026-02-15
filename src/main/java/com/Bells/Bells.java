package com.Bells;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class Bells extends JavaPlugin implements Listener, CommandExecutor {

    private Economy econ;
    private final NamespacedKey bellKey = new NamespacedKey("animalcrossing", "bell_value");

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        this.getCommand("bells").setExecutor(this);
        setupEconomy();
        getLogger().info("Bells plugin enabled – ready to handle bell deposits.");
    }

    private void setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            getLogger().warning("Vault not found – economy features disabled.");
            return;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            getLogger().warning("No economy provider found via Vault.");
            return;
        }
        econ = rsp.getProvider();
    }

    @EventHandler
    public void onRightClickBell(PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR &&
                event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.GOLD_NUGGET) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        Integer value = meta.getPersistentDataContainer().get(bellKey, PersistentDataType.INTEGER);
        if (value == null || value <= 0) {
            return;
        }

        Player player = event.getPlayer();

        if (econ == null) {
            player.sendMessage(ChatColor.RED + "Economy system is unavailable.");
            return;
        }

        EconomyResponse response = econ.depositPlayer(player, value);
        if (response.transactionSuccess()) {
            player.sendMessage(ChatColor.GREEN + "Successfully deposited " + value + " bells.");
            item.setAmount(item.getAmount() - 1); // Consume one item
        } else {
            player.sendMessage(ChatColor.RED + "Deposit failed: " + response.errorMessage);
        }

        event.setCancelled(true); // Prevent default right-click behaviour
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player player) {
                double balance = econ != null ? econ.getBalance(player) : 0;
                player.sendMessage(ChatColor.YELLOW + "Your balance: " + (int) balance + " bells");
            }
            return true;
        }

        if (!sender.hasPermission("bells.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }

        if (args[0].equalsIgnoreCase("give") && args.length == 3) {
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found.");
                return true;
            }
            int amount;
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.RED + "Invalid amount.");
                return true;
            }

            ItemStack bells = new ItemStack(Material.GOLD_NUGGET, 1);
            ItemMeta meta = bells.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.GOLD + "Bell");
                meta.getPersistentDataContainer().set(bellKey, PersistentDataType.INTEGER, amount);
                bells.setItemMeta(meta);
            }
            target.getInventory().addItem(bells);
            sender.sendMessage(ChatColor.GREEN + "Gave " + amount + " bells to " + target.getName());
            return true;
        }

        sender.sendMessage(ChatColor.RED + "Usage: /bells [give <player> <amount>]");
        return true;
    }
}