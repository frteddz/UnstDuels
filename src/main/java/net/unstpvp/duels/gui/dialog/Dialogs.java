package net.unstpvp.duels.gui.dialog;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.unstpvp.duels.config.Messages;
import net.unstpvp.duels.kit.Kit;
import net.unstpvp.duels.player.PlayerSettings;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;

public final class Dialogs {
    private Dialogs() {
    }

    public record DuelChoice(String kit, int rounds, boolean spectators, boolean showHealth, boolean dropItems) {
    }

    public record BanChoice(String reason, String duration) {
    }

    public static Dialog text(Messages messages, String titleKey, String inputKey, Consumer<String> onText) {
        DialogAction next = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            String value = view.getText(inputKey);
            if (value != null && !value.isBlank()) {
                onText.accept(value);
            }
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.next")).action(next).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get(titleKey))
                        .inputs(List.of(DialogInput.text(inputKey, messages.get(inputKey)).maxLength(32).build()))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog kitPicker(Messages messages, List<Kit> kits, Consumer<Kit> onPick) {
        List<SingleOptionDialogInput.OptionEntry> entries = kits.stream()
                .map(kit -> SingleOptionDialogInput.OptionEntry.create(kit.name(), Component.text(kit.name()), false))
                .toList();

        DialogAction pick = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            String name = view.getText("kit");
            if (name == null) {
                return;
            }
            kits.stream().filter(kit -> kit.name().equals(name)).findFirst().ifPresent(onPick);
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.accept")).action(pick).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.kits"))
                        .inputs(List.of(DialogInput.singleOption("kit", messages.get("dialog.kits"), entries).build()))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog createKit(Messages messages, Consumer<String> onCreate) {
        DialogAction next = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            String name = view.getText("kit_name");
            if (name != null && !name.isBlank()) {
                onCreate.accept(name);
            }
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.next")).action(next).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("gui.manager-new-title"))
                        .inputs(List.of(DialogInput.text("kit_name", messages.get("dialog.kit-name"))
                                .maxLength(32)
                                .build()))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog amount(Messages messages, int max, Consumer<Integer> onAmount) {
        DialogAction save = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player player)) {
                return;
            }
            String raw = view.getText("amount");
            try {
                int value = Integer.parseInt(raw);
                onAmount.accept(Math.max(1, Math.min(max, value)));
            } catch (Exception exception) {
                player.sendMessage(messages.get("gui.amount-invalid",
                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("max", String.valueOf(max))));
            }
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.save")).action(save).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("gui.amount-title"))
                        .inputs(List.of(DialogInput.text("amount", messages.get("dialog.amount")).build()))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog banName(Messages messages, Consumer<String> onName) {
        DialogAction next = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            String name = view.getText("player");
            if (name != null && !name.isBlank()) {
                onName.accept(name);
            }
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.next")).action(next).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.player"))
                        .inputs(List.of(DialogInput.text("player", messages.get("dialog.player")).build()))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog banDetails(Messages messages, Consumer<BanChoice> onBan) {
        List<SingleOptionDialogInput.OptionEntry> durations = List.of(
                SingleOptionDialogInput.OptionEntry.create("1m", messages.get("dialog.duration-1m"), false),
                SingleOptionDialogInput.OptionEntry.create("1h", messages.get("dialog.duration-1h"), false),
                SingleOptionDialogInput.OptionEntry.create("1d", messages.get("dialog.duration-1d"), false),
                SingleOptionDialogInput.OptionEntry.create("1w", messages.get("dialog.duration-1w"), false),
                SingleOptionDialogInput.OptionEntry.create("1y", messages.get("dialog.duration-1y"), false)
        );

        DialogAction save = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            String reason = view.getText("reason");
            String duration = view.getText("duration");
            if (duration == null) {
                return;
            }
            onBan.accept(new BanChoice(reason == null || reason.isBlank() ? "Duel ban" : reason, duration));
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.save")).action(save).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.reason"))
                        .inputs(List.of(
                                DialogInput.text("reason", messages.get("dialog.reason")).build(),
                                DialogInput.singleOption("duration", messages.get("dialog.duration"), durations).build()
                        ))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog kit(Messages messages, Kit kit, Consumer<Kit> onSave) {
        DialogAction save = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            String name = view.getText("name");
            Boolean enabled = view.getBoolean("enabled");
            Float hitDelay = view.getFloat("hit_delay");
            Float knockback = view.getFloat("knockback");
            Kit updated = new Kit(
                    name == null || name.isBlank() ? kit.name() : name,
                    kit.icon(),
                    kit.contents(),
                    Boolean.TRUE.equals(enabled),
                    hitDelay == null ? kit.hitDelay() : hitDelay.intValue(),
                    knockback == null ? kit.knockback() : knockback.doubleValue()
            );
            onSave.accept(updated);
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.save")).action(save).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.kit-title"))
                        .inputs(List.of(
                                DialogInput.text("name", messages.get("dialog.name"))
                                        .initial(kit.name())
                                        .maxLength(32)
                                        .build(),
                                DialogInput.bool("enabled", messages.get("dialog.enabled"))
                                        .initial(kit.enabled())
                                        .build(),
                                DialogInput.numberRange("hit_delay", messages.get("dialog.hit-delay"), 0F, 20F)
                                        .step(1F)
                                        .initial((float) kit.hitDelay())
                                        .build(),
                                DialogInput.numberRange("knockback", messages.get("dialog.knockback"), 0F, 4F)
                                        .step(0.1F)
                                        .initial((float) kit.knockback())
                                        .build()
                        ))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog preferences(Messages messages, PlayerSettings settings, Consumer<PlayerSettings> onSave) {
        DialogAction save = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            onSave.accept(new PlayerSettings(
                    !Boolean.FALSE.equals(view.getBoolean("spectators")),
                    !Boolean.FALSE.equals(view.getBoolean("requests")),
                    !Boolean.FALSE.equals(view.getBoolean("sounds")),
                    !Boolean.FALSE.equals(view.getBoolean("particles"))
            ));
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.save")).action(save).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.settings-title"))
                        .inputs(List.of(
                                DialogInput.bool("spectators", messages.get("dialog.spectators")).initial(settings.spectators()).build(),
                                DialogInput.bool("requests", messages.get("dialog.requests")).initial(settings.requests()).build(),
                                DialogInput.bool("sounds", messages.get("dialog.sounds")).initial(settings.sounds()).build(),
                                DialogInput.bool("particles", messages.get("dialog.particles")).initial(settings.particles()).build()
                        ))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog duelRequest(Messages messages, List<Kit> kits, Consumer<DuelChoice> onChoose) {
        List<SingleOptionDialogInput.OptionEntry> entries = kits.stream()
                .map(kit -> SingleOptionDialogInput.OptionEntry.create(kit.name(), Component.text(kit.name()), false))
                .toList();

        DialogAction send = DialogAction.customClick((view, audience) -> {
            if (!(audience instanceof Player)) {
                return;
            }
            String kit = view.getText("kit");
            Float rounds = view.getFloat("rounds");
            if (kit == null) {
                return;
            }
            onChoose.accept(new DuelChoice(
                    kit,
                    rounds == null ? 3 : rounds.intValue(),
                    !Boolean.FALSE.equals(view.getBoolean("spectators")),
                    !Boolean.FALSE.equals(view.getBoolean("show_health")),
                    !Boolean.FALSE.equals(view.getBoolean("drop_items"))
            ));
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.accept")).action(send).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.duel-title"))
                        .inputs(List.of(
                                DialogInput.singleOption("kit", messages.get("dialog.kits"), entries).build(),
                                DialogInput.numberRange("rounds", messages.get("dialog.rounds"), 1F, 10F)
                                        .step(1F)
                                        .initial(3F)
                                        .build(),
                                DialogInput.bool("spectators", messages.get("dialog.spectators")).initial(true).build(),
                                DialogInput.bool("show_health", messages.get("dialog.show-health")).initial(true).build(),
                                DialogInput.bool("drop_items", messages.get("dialog.drop-items")).initial(false).build()
                        ))
                        .build())
                .type(DialogType.confirmation(yes, no)));
    }

    public static Dialog adminHub(Messages messages) {
        List<ActionButton> actions = List.of(
                runCommand(messages, "dialog.reload", "/duelreload"),
                runCommand(messages, "dialog.config", "/duelconfig"),
                runCommand(messages, "dialog.kits-admin", "/akd"),
                runCommand(messages, "dialog.arenas", "/arenalist"),
                runCommand(messages, "dialog.debug", "/dueldebug"),
                runCommand(messages, "dialog.saveall", "/duelsaveall")
        );
        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.admin-title")).build())
                .type(DialogType.multiAction(actions).build()));
    }

    private static ActionButton runCommand(Messages messages, String label, String command) {
        DialogAction action = DialogAction.customClick((view, audience) -> {
            if (audience instanceof Player player) {
                player.performCommand(command);
            }
        }, ClickCallback.Options.builder().uses(1).build());
        return ActionButton.builder(messages.get(label)).action(action).build();
    }

    public static Dialog confirm(Messages messages, Runnable onConfirm) {
        DialogAction yesAction = DialogAction.customClick((view, audience) -> {
            if (audience instanceof Player) {
                onConfirm.run();
            }
        }, ClickCallback.Options.builder().uses(1).build());

        ActionButton yes = ActionButton.builder(messages.get("dialog.accept")).action(yesAction).build();
        ActionButton no = ActionButton.builder(messages.get("dialog.cancel")).build();

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(messages.get("dialog.confirm-title")).build())
                .type(DialogType.confirmation(yes, no)));
    }
}
