package org.terraform.command;

import org.terraform.structure.village.chinese.ChineseVillagePopulator;
import org.terraform.biome.BiomeBank;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.command.contants.IntegerArgument;
import org.terraform.command.contants.InvalidArgumentException;
import org.terraform.command.contants.TerraCommand;
import org.terraform.command.contants.TerraCommandArgument;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.MegaChunk;
import org.terraform.data.TerraformWorld;
import org.terraform.main.LangOpt;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.structure.*;
import org.terraform.structure.stronghold.StrongholdPopulator;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Stack;
import java.util.UUID;


public class LocateCommand extends TerraCommand implements Listener {

    public LocateCommand(@NotNull TerraformGeneratorPlugin plugin, String... aliases) {
        super(plugin, aliases);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        this.parameters.add(new StructurePopulatorArgument("structureType", true));
        this.parameters.add(new IntegerArgument("skip", true));
    }

    @EventHandler(ignoreCancelled = true)
    public void onLocateCommand(@NotNull PlayerCommandPreprocessEvent event) {
        if (!TConfig.c.MISC_DISABLE_VANILLA_LOCATE_COMMAND) {
            return;
        }
        if (isBlockedVanillaLocate(event.getMessage(), event.getPlayer().getWorld())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(LangOpt.COMMAND_LOCATE_NOVANILLA.parse());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onServerLocateCommand(@NotNull ServerCommandEvent event) {
        if (!TConfig.c.MISC_DISABLE_VANILLA_LOCATE_COMMAND) {
            return;
        }
        CommandSender sender = event.getSender();
        World defaultWorld = null;
        if (sender instanceof BlockCommandSender blockSender) {
            defaultWorld = blockSender.getBlock().getWorld();
        }
        else if (sender instanceof Entity entity) {
            defaultWorld = entity.getWorld();
        }
        else if (!Bukkit.getWorlds().isEmpty()) {
            defaultWorld = Bukkit.getWorlds().get(0);
        }

        if (isBlockedVanillaLocate(event.getCommand(), defaultWorld)) {
            event.setCancelled(true);
            sender.sendMessage(LangOpt.COMMAND_LOCATE_NOVANILLA.parse());
        }
    }

    @EventHandler
    public void onCommandSend(@NotNull PlayerCommandSendEvent event) {
        if (!TConfig.c.MISC_DISABLE_VANILLA_LOCATE_COMMAND) {
            return;
        }
        if (isTerraformWorld(event.getPlayer().getWorld())) {
            event.getCommands().removeIf(LocateCommand::isVanillaLocateLabel);
        }
    }

    @EventHandler
    public void onWorldChange(@NotNull PlayerChangedWorldEvent event) {
        if (!TConfig.c.MISC_DISABLE_VANILLA_LOCATE_COMMAND) {
            return;
        }
        if (isTerraformWorld(event.getFrom()) != isTerraformWorld(event.getPlayer().getWorld())) {
            event.getPlayer().updateCommands();
        }
    }

    private static boolean isTerraformWorld(@Nullable World world) {
        return world != null && world.getGenerator() instanceof TerraformGenerator;
    }

    private static boolean isVanillaLocateLabel(@NotNull String label) {
        String lower = label.toLowerCase(Locale.ENGLISH);
        return lower.equals("locate")
                || lower.equals("minecraft:locate")
                || lower.equals("locatebiome")
                || lower.equals("minecraft:locatebiome");
    }

    private static @NotNull String stripLeadingSlash(@NotNull String token) {
        return token.startsWith("/") ? token.substring(1) : token;
    }

    private static @Nullable World resolveDimension(@NotNull String dim) {
        NamespacedKey key = NamespacedKey.fromString(dim.toLowerCase(Locale.ENGLISH));
        if (key != null) {
            World byKey = Bukkit.getWorld(key);
            if (byKey != null) {
                return byKey;
            }
        }
        return Bukkit.getWorld(dim);
    }

    private static boolean isBlockedVanillaLocate(@NotNull String rawCommand, @Nullable World defaultWorld) {
        String trimmed = rawCommand.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        String withoutSlash = stripLeadingSlash(trimmed);
        if (withoutSlash.isEmpty()) {
            return false;
        }

        int firstWs = -1;
        for (int idx = 0; idx < withoutSlash.length(); idx++) {
            if (Character.isWhitespace(withoutSlash.charAt(idx))) {
                firstWs = idx;
                break;
            }
        }
        String firstLabel = (firstWs == -1 ? withoutSlash : withoutSlash.substring(0, firstWs))
                .toLowerCase(Locale.ENGLISH);

        if (isVanillaLocateLabel(firstLabel)) {
            return isTerraformWorld(defaultWorld);
        }
        if (!firstLabel.equals("execute") && !firstLabel.equals("minecraft:execute")) {
            return false;
        }

        String[] tokens = withoutSlash.split("\\s+");
        World targetWorld = defaultWorld;
        int i = 0;
        while (i < tokens.length) {
            String label = stripLeadingSlash(tokens[i]).toLowerCase(Locale.ENGLISH);
            if (isVanillaLocateLabel(label)) {
                return isTerraformWorld(targetWorld);
            }
            if (!label.equals("execute") && !label.equals("minecraft:execute")) {
                return false;
            }
            int runIdx = -1;
            for (int j = i + 1; j < tokens.length; j++) {
                if (tokens[j].equalsIgnoreCase("run")) {
                    runIdx = j;
                    break;
                }
                if (tokens[j].equalsIgnoreCase("in") && j + 1 < tokens.length) {
                    World resolved = resolveDimension(tokens[j + 1]);
                    if (resolved != null) {
                        targetWorld = resolved;
                    }
                    j++;
                }
            }
            if (runIdx == -1 || runIdx + 1 >= tokens.length) {
                return false;
            }
            i = runIdx + 1;
        }
        return false;
    }

    @Override
    public @NotNull String getDefaultDescription() {
        return "Locates nearest TerraformGenerator structures. Do /terra locate for all searchable structures.";
    }

    @Override
    public boolean canConsoleExec() {
        return true;
    }

    @Override
    public boolean hasPermission(@NotNull CommandSender sender) {
        return sender.isOp() || sender.hasPermission("terraformgenerator.locate");
    }

    @Override
    public void execute(@NotNull CommandSender sender, @NotNull Stack<String> args) throws InvalidArgumentException {
        ArrayList<Object> params = this.parseArguments(sender, args);
        if (params.isEmpty()) {
            sender.sendMessage(LangOpt.COMMAND_LOCATE_LIST_HEADER.parse());
            for (StructurePopulator spop : StructureRegistry.getAllPopulators()) {
                sender.sendMessage(LangOpt.COMMAND_LOCATE_LIST_ENTRY.parse("%entry%",
                        spop.getClass().getSimpleName().replace("Populator", "")
                ));
            }
            sender.sendMessage(LangOpt.COMMAND_LOCATE_LIST_ENTRY.parse("%entry%", "Stronghold"));
            return;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage(LangOpt.fetchLang("permissions.console-cannot-exec"));
            return;
        }
        StructurePopulator spop = (StructurePopulator) params.get(0); // TODO: Get populator by name
        int skip = params.size() == 2 ? (int) params.get(1) : 0;

        // There are none to search for outside the China worlds
        if (!spop.isEnabled() || StructureRegistry.isBanned(TerraformWorld.get(p.getWorld()), spop.getClass())
            || spop instanceof ChineseVillagePopulator
            && !BiomeBank.hasChinaBiomes(TerraformWorld.get(p.getWorld())))
        {
            p.sendMessage(LangOpt.COMMAND_LOCATE_STRUCTURE_NOT_ENABLED.parse());
            return;
        }

        // Stronghold Special Case
        if (spop instanceof StrongholdPopulator) {
            if(skip != 0)
                p.sendMessage(LangOpt.COMMAND_LOCATE_SKIP_UNIMPLEMENTED.parse());
            final TerraformWorld tw = TerraformWorld.get(p.getWorld());
            int[] coords = ((StrongholdPopulator) spop).getNearestFeature(tw,
                    p.getLocation().getBlockX(),
                    p.getLocation().getBlockZ()
            );
            syncSendMessage(p, spop, coords);
            return;
        }

        if (spop instanceof SingleMegaChunkStructurePopulator) {
            locateSingleMegaChunkStructure(p, (SingleMegaChunkStructurePopulator) spop, skip);
        }
        else {
            locateMultiMegaChunkStructure(p, (MultiMegaChunkStructurePopulator) spop, skip);
        }
    }

    private void locateMultiMegaChunkStructure(@NotNull Player p, @NotNull MultiMegaChunkStructurePopulator populator, int skip) {

        MegaChunk center = new MegaChunk(p.getLocation().getBlockX(),
                p.getLocation().getBlockY(),
                p.getLocation().getBlockZ()
        );
        TerraformWorld tw = TerraformWorld.get(p.getWorld());
        p.sendMessage(LangOpt.COMMAND_LOCATE_SEARCHING.parse());
        UUID uuid = p.getUniqueId();

        long startTime = System.currentTimeMillis();

        Runnable runnable = new Runnable() {
            public void run() {
                int[] loc = StructureLocator.locateMultiMegaChunkStructure(tw, center, populator, -1, skip);
                long timeTaken = System.currentTimeMillis() - startTime;

                syncSendMessage(uuid, LangOpt.COMMAND_LOCATE_COMPLETED_TASK.parse("%time%", timeTaken + ""));
                syncSendMessage(p, populator, loc);
            }
        };
        TerraformGeneratorPlugin.taskScheduler.execAsync(runnable);
    }

    private void locateSingleMegaChunkStructure(@NotNull Player p, @NotNull SingleMegaChunkStructurePopulator populator, int skip)
    {
        if(skip != 0)
            p.sendMessage(LangOpt.COMMAND_LOCATE_SKIP_UNIMPLEMENTED.parse());

        MegaChunk center = new MegaChunk(p.getLocation().getBlockX(),
                p.getLocation().getBlockY(),
                p.getLocation().getBlockZ()
        );
        TerraformWorld tw = TerraformWorld.get(p.getWorld());
        p.sendMessage(LangOpt.COMMAND_LOCATE_SEARCHING.parse());
        UUID uuid = p.getUniqueId();


        long startTime = System.currentTimeMillis();

        Runnable runnable = new Runnable() {
            public void run() {
                int[] loc = StructureLocator.locateSingleMegaChunkStructure(tw, center, populator, -1);
                long timeTaken = System.currentTimeMillis() - startTime;

                syncSendMessage(uuid, LangOpt.COMMAND_LOCATE_COMPLETED_TASK.parse("%time%", timeTaken + ""));
                syncSendMessage(p, populator, loc);
            }
        };
        TerraformGeneratorPlugin.taskScheduler.execAsync(runnable);
    }

    private void syncSendMessage(UUID uuid, String msg) {
        super.syncSendMessage(uuid, "Locate", msg);
    }

    private void syncSendMessage(@NotNull Player p, @NotNull StructurePopulator populator, @Nullable int[] loc) {
        final UUID uuid = p.getUniqueId();

        if (loc == null) {
            syncSendMessage(uuid, ChatColor.RED + "Could not find this structure.");
            return;
        }
        //getHighestY was invoking terrain generation. Use Heightmap instead.
        syncSendMessageTP(uuid,
                "Locate",
                ChatColor.GREEN
                + "["
                + populator.getClass().getSimpleName()
                + "] "
                + LangOpt.COMMAND_LOCATE_LOCATE_COORDS.parse("%x%", loc[0] + "", "%z%", loc[1] + ""),
                loc[0], HeightMap.getBlockHeight(TerraformWorld.get(p.getWorld()),loc[0],loc[1]),//getHighestY(TerraformWorld.get(p.getWorld()), loc[0], loc[1]),
                loc[1]
        );
    }

    static class StructurePopulatorArgument extends TerraCommandArgument<StructurePopulator> {

        public StructurePopulatorArgument(String name, boolean isOptional) {
            super(name, isOptional);
        }

        @Override
        public @Nullable StructurePopulator parse(CommandSender arg0, @NotNull String arg1) {
            if (arg1.equalsIgnoreCase("stronghold") || arg1.equalsIgnoreCase("strongholdpopulator")) {
                return new StrongholdPopulator();
            }
            for (StructurePopulator spop : StructureRegistry.getAllPopulators()) {
                if (spop.getClass().getSimpleName().equalsIgnoreCase(arg1) || spop.getClass()
                                                                                  .getSimpleName()
                                                                                  .equalsIgnoreCase(arg1 + "populator"))
                {
                    return spop;
                }
            }
            return null;
        }

        @Override
        public @NotNull String validate(CommandSender arg0, @NotNull String arg1) {
            if (this.parse(arg0, arg1) != null) {
                return "";
            }
            else {
                return "Structure type does not exist";
            }
        }

        @Override
        public @NotNull ArrayList<String> getTabOptions(String @NotNull [] args) {
            if (args.length != 2) {
                return new ArrayList<>();
            }
            ArrayList<String> values = new ArrayList<>();

            for (StructurePopulator spop : StructureRegistry.getAllPopulators()) {
                if (spop.getClass()
                        .getSimpleName()
                        .toUpperCase(Locale.ENGLISH)
                        .startsWith(args[1].toUpperCase(Locale.ENGLISH)))
                {
                    values.add(spop.getClass().getSimpleName());
                }
            }

            return values;
        }
    }
}
