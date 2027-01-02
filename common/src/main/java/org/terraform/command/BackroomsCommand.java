package org.terraform.command;

import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.terraform.backrooms.BackroomsGenerator;
import org.terraform.backrooms.BackroomsLevel;
import org.terraform.backrooms.BackroomsTravel;
import org.terraform.command.contants.TerraCommand;
import org.terraform.command.contants.TerraCommandArgument;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

/**
 * Goes to the Backrooms, or a level of it, or leaves again. Operators and the
 * console can make the world with "create".
 */
public class BackroomsCommand extends TerraCommand {

    public BackroomsCommand(TerraformGeneratorPlugin plugin, String... aliases) {
        super(plugin, aliases);
        this.parameters.add(new LevelArgument());
    }

    @Override
    public @NotNull String getDefaultDescription() {
        return "Enters or leaves the Backrooms. Add a level from 0 to 13, or \"create\" to make the world";
    }

    @Override
    public boolean canConsoleExec() {
        return true;
    }

    @Override
    public boolean hasPermission(@NotNull CommandSender sender) {
        return sender.isOp() || sender.hasPermission("terraformgenerator.backrooms");
    }

    @Override
    public void execute(@NotNull CommandSender sender, @NotNull Stack<String> args) {
        String arg = args.isEmpty() ? "" : args.pop();
        if (arg.equalsIgnoreCase("create")) {
            create(sender);
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("From the console, only \"backrooms create\" works.");
            return;
        }
        if (arg.isEmpty() && BackroomsGenerator.isBackrooms(player.getWorld())) {
            BackroomsTravel.leave(player);
            return;
        }
        BackroomsLevel level = BackroomsLevel.LOBBY;
        if (!arg.isEmpty()) {
            level = arg.matches("\\d{1,2}") ? BackroomsLevel.byNumber(Integer.parseInt(arg)) : null;
            if (level == null) {
                sender.sendMessage("Levels go from 0 to 13.");
                return;
            }
        }
        World world = BackroomsGenerator.isBackrooms(player.getWorld()) ? player.getWorld() : BackroomsTravel.findWorld();
        if (world == null) {
            sender.sendMessage("There is no Backrooms world yet. An operator can make one with /terra backrooms create.");
            return;
        }
        BackroomsTravel.enter(player, world, level);
    }

    private static void create(@NotNull CommandSender sender) {
        if (!sender.isOp()) {
            sender.sendMessage("Only operators can do that.");
            return;
        }
        List<String> worlds = TConfig.c.BACKROOMS_WORLDS;
        if (worlds.isEmpty()) {
            sender.sendMessage("Add a world name to backrooms.worlds in the config first.");
            return;
        }
        World existing = BackroomsTravel.findWorld();
        if (existing != null) {
            sender.sendMessage("The Backrooms are already there: " + existing.getName());
            return;
        }
        try {
            World world = BackroomsTravel.load(worlds.get(0));
            if (BackroomsGenerator.isBackrooms(world)) {
                sender.sendMessage("The Backrooms are ready: " + world.getName());
            }
            else {
                sender.sendMessage(worlds.get(0) + " is already a different kind of world.");
            }
        }
        catch (RuntimeException e) {
            TerraformGeneratorPlugin.logger.stackTrace(e);
            sender.sendMessage("Couldn't make the world, see the console.");
        }
    }

    private static class LevelArgument extends TerraCommandArgument<String> {
        LevelArgument() {
            super("level", true);
        }

        @Override
        public String parse(CommandSender sender, String value) {
            return value;
        }

        @Override
        public @NotNull String validate(CommandSender sender, String value) {
            return "";
        }

        @Override
        public @NotNull ArrayList<String> getTabOptions(String @NotNull [] args) {
            ArrayList<String> options = new ArrayList<>();
            if (args.length == 2) {
                for (int i = 0; i <= 13; i++) {
                    options.add(String.valueOf(i));
                }
                options.add("create");
            }
            return options;
        }
    }
}
