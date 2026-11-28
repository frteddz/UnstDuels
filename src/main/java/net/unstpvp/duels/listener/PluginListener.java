package net.unstpvp.duels.listener;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.gui.chest.GuiHolder;
import net.unstpvp.duels.match.Match;
import net.unstpvp.duels.match.MatchState;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class PluginListener implements Listener {
    private final UnstDuelsPlugin plugin;
    private final NamespacedKey wandKey;

    public PluginListener(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
        this.wandKey = new NamespacedKey(plugin, "arena_wand");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof GuiHolder holder) {
            holder.handle(event);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof GuiHolder holder) {
            holder.close();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.matches().onQuit(player);
        plugin.queue().leave(player);
        plugin.duelCommand().cancelFor(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.settings().get(player.getUniqueId());
        plugin.stats().get(player.getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.matches().onDeath(event.getEntity());
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Match match = plugin.matches().matchOf(victim);
        if (match == null || match.state() != MatchState.ACTIVE || !match.showHealth()) {
            return;
        }
        victim.sendActionBar(plugin.messages().get("duel.health",
                Placeholder.unparsed("health", String.valueOf((int) Math.max(0, victim.getHealth())))));
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Match match = plugin.matches().matchOf(event.getPlayer());
        if (match == null || match.state() != MatchState.ACTIVE) {
            return;
        }
        boolean participant = match.involves(event.getPlayer());
        boolean spectator = match.spectators().contains(event.getPlayer());
        if (!participant && !spectator) {
            return;
        }
        if (!match.contains(event.getTo())) {
            event.setCancelled(true);
            plugin.messages().send(event.getPlayer(), "spectate.boundary");
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (isWand(event.getPlayer().getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (!isWand(item) || event.getClickedBlock() == null) {
            return;
        }
        Player player = event.getPlayer();
        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        event.setCancelled(true);
        plugin.arenas().select(player.getUniqueId(), event.getClickedBlock().getLocation());
        plugin.effects().particle(player, org.bukkit.Particle.END_ROD, event.getClickedBlock().getLocation().add(0.5, 1, 0.5), 12, 0.2);
        plugin.messages().send(player, action == Action.LEFT_CLICK_BLOCK ? "arena.selection-first" : "arena.selection-second");
    }

    private boolean isWand(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }
}
