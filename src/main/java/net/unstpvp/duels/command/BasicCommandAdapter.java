package net.unstpvp.duels.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.TabExecutor;

import java.util.Collection;
import java.util.List;

public final class BasicCommandAdapter implements BasicCommand {
    private final TabExecutor executor;
    private final String label;
    private final String permission;

    public BasicCommandAdapter(TabExecutor executor, String label, String permission) {
        this.executor = executor;
        this.label = label;
        this.permission = permission;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        executor.onCommand(source.getSender(), null, label, args);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        List<String> suggestions = executor.onTabComplete(source.getSender(), null, label, args);
        return suggestions == null ? List.of() : suggestions;
    }

    @Override
    public String permission() {
        return permission;
    }
}
