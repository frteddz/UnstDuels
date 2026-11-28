package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.match.Match;
import net.unstpvp.duels.match.MatchState;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

public final class SpectateCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;

    public SpectateCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        if (plugin.matches().matchOf(player) != null) {
            plugin.messages().send(player, "spectate.in-match");
            return true;
        }
        Match target = plugin.matches().matches().stream()
                .filter(match -> match.state() == MatchState.ACTIVE && match.allowSpectators())
                .findFirst().orElse(null);
        if (target == null) {
            plugin.messages().send(player, "spectate.no-match");
            return true;
        }
        plugin.matches().addSpectator(target, player);
        player.teleport(target.arena().spawn1());
        plugin.messages().send(player, "spectate.start", Placeholder.unparsed("target", target.first().getName()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
