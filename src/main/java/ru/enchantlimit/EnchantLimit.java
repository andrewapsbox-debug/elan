package ru.enchantlimit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class EnchantLimit implements ModInitializer {

    /** Максимальные уровни. 0 = чар запрещён, нет в списке = без ограничений. */
    private static class Config {
        Map<String, Integer> sword = new LinkedHashMap<>();
        Map<String, Integer> bow = new LinkedHashMap<>();
    }

    private Config config;

    @Override
    public void onInitialize() {
        config = loadConfig();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                Inventory inventory = player.getInventory();
                for (int i = 0; i < inventory.getContainerSize(); i++) {
                    limit(inventory.getItem(i));
                }
                // предмет, который игрок держит курсором
                limit(player.containerMenu.getCarried());
            }
        });
    }

    private void limit(ItemStack stack) {
        if (stack.isEmpty()) return;

        Map<String, Integer> limits;
        if (stack.is(ItemTags.SWORDS)) limits = config.sword;
        else if (stack.getItem() instanceof BowItem) limits = config.bow;
        else return;

        ItemEnchantments current = stack.getEnchantments();
        for (Holder<Enchantment> enchantment : current.keySet()) {
            Integer max = enchantment.unwrapKey()
                    .map(key -> limits.get(key.identifier().toString()))
                    .orElse(null);
            if (max != null && current.getLevel(enchantment) > max) {
                EnchantmentHelper.updateEnchantments(stack, m -> m.set(enchantment, max));
            }
        }
    }

    private static Config loadConfig() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("enchantlimit.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(path)) {
                return gson.fromJson(Files.readString(path), Config.class);
            }
            Config c = defaults();
            Files.createDirectories(path.getParent());
            Files.writeString(path, gson.toJson(c));
            return c;
        } catch (IOException e) {
            throw new RuntimeException("Не удалось прочитать " + path, e);
        }
    }

    private static Config defaults() {
        Config c = new Config();
        put(c.sword, "sharpness", 5);
        put(c.sword, "smite", 5);
        put(c.sword, "bane_of_arthropods", 5);
        put(c.sword, "knockback", 2);
        put(c.sword, "fire_aspect", 2);
        put(c.sword, "looting", 3);
        put(c.sword, "sweeping_edge", 3);
        put(c.sword, "unbreaking", 3);
        put(c.sword, "mending", 1);
        put(c.bow, "power", 5);
        put(c.bow, "punch", 2);
        put(c.bow, "flame", 1);
        put(c.bow, "infinity", 1);
        put(c.bow, "unbreaking", 3);
        put(c.bow, "mending", 1);
        return c;
    }

    private static void put(Map<String, Integer> map, String name, int level) {
        map.put("minecraft:" + name, level);
    }
}
