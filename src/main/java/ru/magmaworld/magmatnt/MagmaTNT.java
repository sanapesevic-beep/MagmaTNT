package ru.magmaworld.magmatnt;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.TNTPrimeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class MagmaTNT extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    private NamespacedKey tntTypeKey;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<String, String> placedTnt = new HashMap<>();
    private static final List<String> VALID_TYPES = List.of("x3", "x7", "x15", "spawner50", "spawner100", "obsidian", "water");

    @Override
    public void onEnable() {
        tntTypeKey = new NamespacedKey(this, "custom_tnt_type");
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("magmatnt")).setExecutor(this);
        Objects.requireNonNull(getCommand("magmatnt")).setTabCompleter(this);
    }

    public ItemStack createCustomTnt(String type, int amount) {
        ItemStack item = new ItemStack(Material.TNT, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.getPersistentDataContainer().set(tntTypeKey, PersistentDataType.STRING, type.toLowerCase());
        meta.setEnchantmentGlintOverride(true);

        switch (type.toLowerCase()) {
            case "x3" -> {
                meta.displayName(mm.deserialize("<!i><gradient:#9D00FF:#FF2A1F><b>Динамит «Разлом»</b></gradient>"));
                meta.lore(List.of(
                        mm.deserialize("<!i><gray>Взрывает область в <white>3 раза</white> больше"),
                        mm.deserialize("<!i><gray>обычного динамита.")
                ));
            }
            case "x7" -> {
                meta.displayName(mm.deserialize("<!i><gradient:#9D00FF:#FF2A1F><b>Динамит «Катаклизм»</b></gradient>"));
                meta.lore(List.of(
                        mm.deserialize("<!i><gray>Взрывает область в <white>7 раз</white> больше"),
                        mm.deserialize("<!i><gray>обычного динамита.")
                ));
            }
            case "x15" -> {
                meta.displayName(mm.deserialize("<!i><gradient:#FF2A1F:#FFAA00><b>Динамит «Армагеддон»</b></gradient>"));
                meta.lore(List.of(
                        mm.deserialize("<!i><gray>Взрывает область в <white>15 раз</white> больше"),
                        mm.deserialize("<!i><gray>обычного динамита.")
                ));
            }
            case "spawner50" -> {
                meta.displayName(mm.deserialize("<!i><gradient:#00E5FF:#9D00FF><b>ТНТ «Ловец душ»</b></gradient>"));
                meta.lore(List.of(
                        mm.deserialize("<!i><gray>При взрыве с шансом <yellow>50%</yellow>"),
                        mm.deserialize("<!i><gray>выбивает <white>пустой спавнер</white>.")
                ));
            }
            case "spawner100" -> {
                meta.displayName(mm.deserialize("<!i><gradient:#FFD700:#FF2A1F><b>ТНТ «Пожиратель»</b></gradient>"));
                meta.lore(List.of(
                        mm.deserialize("<!i><gray>При взрыве с шансом <green>100%</green> выбивает"),
                        mm.deserialize("<!i><gray>спавнер с <gold>мобом внутри</gold>.")
                ));
            }
            case "obsidian" -> {
                meta.displayName(mm.deserialize("<!i><gradient:#7A00FF:#FF2A1F><b>ТНТ «Крушитель тверди»</b></gradient>"));
                meta.lore(List.of(
                        mm.deserialize("<!i><gray>Обычный взрыв, но с шансом <light_purple>35%</light_purple>"),
                        mm.deserialize("<!i><gray>разрушает <white>обсидиан</white>.")
                ));
            }
            case "water" -> {
                meta.displayName(mm.deserialize("<!i><gradient:#00B4DB:#9D00FF><b>ТНТ «Испаритель бездны»</b></gradient>"));
                meta.lore(List.of(
                        mm.deserialize("<!i><gray>Обычный взрыв, но с шансом <aqua>40%</aqua>"),
                        mm.deserialize("<!i><gray>взрывает и убирает <white>воду</white>.")
                ));
            }
        }

        item.setItemMeta(meta);
        return item;
    }

    private String locKey(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (e.getBlockPlaced().getType() != Material.TNT) return;
        ItemMeta meta = e.getItemInHand().getItemMeta();
        if (meta == null) return;

        String type = meta.getPersistentDataContainer().get(tntTypeKey, PersistentDataType.STRING);
        if (type != null) {
            placedTnt.put(locKey(e.getBlockPlaced().getLocation()), type);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Block block = e.getBlock();
        if (block.getType() != Material.TNT) return;

        String type = placedTnt.remove(locKey(block.getLocation()));
        if (type != null && e.getPlayer().getGameMode() != GameMode.CREATIVE) {
            e.setDropItems(false);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), createCustomTnt(type, 1));
        }
                  }
      @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onIgnite(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        Block block = e.getClickedBlock();
        if (block.getType() != Material.TNT) return;

        ItemStack hand = e.getItem();
        if (hand == null || (hand.getType() != Material.FLINT_AND_STEEL && hand.getType() != Material.FIRE_CHARGE)) return;

        String type = placedTnt.remove(locKey(block.getLocation()));
        if (type != null) {
            e.setCancelled(true);
            block.setType(Material.AIR);
            spawnCustomPrimedTnt(block.getLocation().add(0.5, 0.0, 0.5), type);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRedstonePrime(TNTPrimeEvent e) {
        Block block = e.getBlock();
        String type = placedTnt.remove(locKey(block.getLocation()));
        if (type != null) {
            e.setCancelled(true);
            block.setType(Material.AIR);
            spawnCustomPrimedTnt(block.getLocation().add(0.5, 0.0, 0.5), type);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent e) {
        ItemStack item = e.getItem();
        if (item.getType() != Material.TNT || item.getItemMeta() == null) return;
        String type = item.getItemMeta().getPersistentDataContainer().get(tntTypeKey, PersistentDataType.STRING);
        if (type != null && e.getBlock().getBlockData() instanceof org.bukkit.block.data.Directional dir) {
            e.setCancelled(true);
            Block target = e.getBlock().getRelative(dir.getFacing());
            if (target.getType().isAir()) {
                if (e.getBlock().getState() instanceof org.bukkit.block.Dispenser dispenser) {
                    ItemStack toRemove = item.clone();
                    toRemove.setAmount(1);
                    dispenser.getInventory().removeItem(toRemove);
                }
                spawnCustomPrimedTnt(target.getLocation().add(0.5, 0.0, 0.5), type);
            }
        }
    }

    private void spawnCustomPrimedTnt(Location loc, String type) {
        TNTPrimed tnt = loc.getWorld().spawn(loc, TNTPrimed.class);
        tnt.getPersistentDataContainer().set(tntTypeKey, PersistentDataType.STRING, type);
        tnt.setCustomNameVisible(true);

        switch (type) {
            case "x3" -> {
                tnt.setYield(12.0f);
                tnt.customName(mm.deserialize("<gradient:#9D00FF:#FF2A1F><b>Разлом</b></gradient>"));
            }
            case "x7" -> {
                tnt.setYield(28.0f);
                tnt.customName(mm.deserialize("<gradient:#9D00FF:#FF2A1F><b>Катаклизм</b></gradient>"));
            }
            case "x15" -> {
                tnt.setYield(4.0f);
                tnt.customName(mm.deserialize("<gradient:#FF2A1F:#FFAA00><b>Армагеддон</b></gradient>"));
            }
            case "spawner50" -> {
                tnt.setYield(4.0f);
                tnt.customName(mm.deserialize("<gradient:#00E5FF:#9D00FF><b>Ловец душ</b></gradient>"));
            }
            case "spawner100" -> {
                tnt.setYield(4.0f);
                tnt.customName(mm.deserialize("<gradient:#FFD700:#FF2A1F><b>Пожиратель</b></gradient>"));
            }
            case "obsidian" -> {
                tnt.setYield(4.0f);
                tnt.customName(mm.deserialize("<gradient:#7A00FF:#FF2A1F><b>Крушитель тверди</b></gradient>"));
            }
            case "water" -> {
                tnt.setYield(4.0f);
                tnt.customName(mm.deserialize("<gradient:#00B4DB:#9D00FF><b>Испаритель бездны</b></gradient>"));
            }
        }
        loc.getWorld().playSound(loc, Sound.ENTITY_TNT_PRIMED, 1.0f, 1.0f);
    }
      @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        if (!(e.getEntity() instanceof TNTPrimed tnt)) return;

        Iterator<Block> it = e.blockList().iterator();
        while (it.hasNext()) {
            Block b = it.next();
            if (b.getType() == Material.TNT) {
                String chainType = placedTnt.remove(locKey(b.getLocation()));
                if (chainType != null) {
                    it.remove();
                    b.setType(Material.AIR);
                    TNTPrimed chained = b.getWorld().spawn(b.getLocation().add(0.5, 0, 0.5), TNTPrimed.class);
                    chained.setFuseTicks(ThreadLocalRandom.current().nextInt(10, 25));
                    chained.getPersistentDataContainer().set(tntTypeKey, PersistentDataType.STRING, chainType);
                }
            }
        }

        String type = tnt.getPersistentDataContainer().get(tntTypeKey, PersistentDataType.STRING);
        if (type == null) return;

        Location center = tnt.getLocation();
        World world = center.getWorld();

        if (type.equals("x15")) {
            e.blockList().clear();
            int radius = 16;

            world.spawnParticle(Particle.EXPLOSION_EMITTER, center, 8, 4, 4, 4);
            world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 4.0f, 0.7f);

            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        double dist = Math.sqrt(x * x + y * y + z * z);
                        if (dist <= radius - ThreadLocalRandom.current().nextDouble(0, 2.2)) {
                            Block b = world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() + z);
                            Material mat = b.getType();
                            if (mat.isAir() || mat == Material.BEDROCK || mat == Material.BARRIER
                                    || mat == Material.END_PORTAL_FRAME || mat == Material.END_PORTAL
                                    || mat == Material.COMMAND_BLOCK || mat == Material.SPAWNER) {
                                continue;
                            }
                            b.setType(Material.AIR, false);
                        }
                    }
                }
            }
            return;
        }

        if (type.equals("obsidian")) {
            int radius = 3;
            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x * x + y * y + z * z <= radius * radius) {
                            Block b = world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() + z);
                            if (b.getType() == Material.OBSIDIAN || b.getType() == Material.CRYING_OBSIDIAN) {
                                if (ThreadLocalRandom.current().nextInt(100) < 35) {
                                    b.setType(Material.AIR);
                                }
                            }
                        }
                    }
                }
            }
            return;
        }

          if (type.equals("water")) {
            int radius = 3;
            boolean evaporated = false;
            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x * x + y * y + z * z <= radius * radius) {
                            Block b = world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() + z);
                            if (b.getType() == Material.WATER) {
                                if (ThreadLocalRandom.current().nextInt(100) < 40) {
                                    b.setType(Material.AIR);
                                    evaporated = true;
                                }
                            } else if (b.getBlockData() instanceof Waterlogged wl && wl.isWaterlogged()) {
                                if (ThreadLocalRandom.current().nextInt(100) < 40) {
                                    wl.setWaterlogged(false);
                                    b.setBlockData(wl);
                                    evaporated = true;
                                }
                            }
                        }
                    }
                }
            }
            if (evaporated) {
                world.spawnParticle(Particle.CLOUD, center, 25, 1.5, 1.5, 1.5, 0.05);
                world.playSound(center, Sound.BLOCK_FIRE_EXTINGUISH, 1.5f, 1.0f);
            }
            return;
        }

        if (type.equals("spawner50") || type.equals("spawner100")) {
            for (Block b : e.blockList()) {
                if (b.getType() == Material.SPAWNER && b.getState() instanceof CreatureSpawner spawner) {
                    if (type.equals("spawner50")) {
                        if (ThreadLocalRandom.current().nextInt(100) < 50) {
                            ItemStack emptySpawner = new ItemStack(Material.SPAWNER);
                            ItemMeta meta = emptySpawner.getItemMeta();
                            if (meta != null) {
                                meta.displayName(mm.deserialize("<!i><white>Пустой спавнер"));
                                emptySpawner.setItemMeta(meta);
                            }
                            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), emptySpawner);
                        }
                    } else {
                        EntityType mobType = spawner.getSpawnedType();
                        ItemStack mobSpawner = new ItemStack(Material.SPAWNER);
                        if (mobSpawner.getItemMeta() instanceof BlockStateMeta bsm && bsm.getBlockState() instanceof CreatureSpawner itemSpawner) {
                            itemSpawner.setSpawnedType(mobType);
                            bsm.setBlockState(itemSpawner);
                            if (mobType != null) {
                                bsm.displayName(mm.deserialize("<!i><gold>Спавнер (" + mobType.name() + ")"));
                            }
                            mobSpawner.setItemMeta(bsm);
                        }
                        b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), mobSpawner);
                    }
                }
            }
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length < 1) {
            sender.sendMessage(mm.deserialize("<red>Использование: /magmatnt <x3|x7|x15|spawner50|spawner100|obsidian|water> [игрок] [кол-во]"));
            return true;
        }

        String type = args[0].toLowerCase();
        if (!VALID_TYPES.contains(type)) {
            sender.sendMessage(mm.deserialize("<red>Неверный тип! Доступно: " + String.join(", ", VALID_TYPES)));
            return true;
        }

        Player target = args.length >= 2 ? Bukkit.getPlayer(args[1]) : (sender instanceof Player p ? p : null);
        if (target == null) {
            sender.sendMessage(mm.deserialize("<red>Игрок не найден!"));
            return true;
        }

        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.max(1, Integer.parseInt(args[2]));
            } catch (NumberFormatException ignored) {}
        }

        target.getInventory().addItem(createCustomTnt(type, amount));
        sender.sendMessage(mm.deserialize("<green>Выдано <white>" + amount + " шт.</white> ТНТ типа <yellow>" + type + "</yellow> игроку <white>" + target.getName() + "</white>."));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) return VALID_TYPES;
        if (args.length == 2) return null;
        if (args.length == 3) return List.of("1", "4", "16", "64");
        return Collections.emptyList();
    }
                        }
