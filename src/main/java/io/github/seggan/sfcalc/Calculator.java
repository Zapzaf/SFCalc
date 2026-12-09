package io.github.seggan.sfcalc;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

import static io.github.seggan.sfcalc.StringRegistry.format;

/**
 * The main class for the calculator
 *
 * @author Seggan
 * @author TheBusyBiscuit
 */
public class Calculator {
    private final SFCalc plugin;

    /** Upper bound on uncrafting steps, so a circular recipe can't loop forever. */
    private static final int MAX_UNCRAFT_STEPS = 100_000;

    public Calculator(SFCalc pl) {
        this.plugin = pl;
    }

    /**
     * Calculates the resources for the item and prints the out to the specified {@link CommandSender}
     *
     * @param sender the sender to send the calculation to
     * @param item   the Slimefun item to calculate
     * @param amount the amount to calculate for
     * @param needed whether it should print out how many are needed. Requires {@code sender instanceof Player}
     *               to be {@code true}
     */
    public void printResults(@Nonnull CommandSender sender, @Nonnull SlimefunItem item, long amount, boolean needed) {
        // Slimefun's registry, item stacks and inventories are not thread-safe: always work on the server thread.
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> printResults(sender, item, amount, needed));
            return;
        }

        StringRegistry registry = plugin.getStringRegistry();

        Map<ItemStack, Long> results;
        try {
            results = calculate(item, amount);
        } catch (IllegalStateException e) {
            plugin.getLogger().warning("Could not calculate " + item.getId() + ": " + e.getMessage());
            sender.sendMessage(format(registry.getRecipeTooComplexString()));
            return;
        }

        {
            String header;
            String name = getBasicName(item.getItem());
            if (amount == 1) {
                header = format(registry.getHeaderString(), name);
            } else {
                header = format(registry.getHeaderAmountString(), name, amount);
            }

            sender.sendMessage(header);

            // This will put our entries in order from lowest to highest
            List<Map.Entry<ItemStack, Long>> entries = new ArrayList<>(results.entrySet());
            entries.sort(Comparator.comparingLong(Map.Entry::getValue));

            if (needed && sender instanceof Player) {
                Map<ItemStack, Long> inv = getInventoryAsItemList((Player) sender);

                for (Map.Entry<ItemStack, Long> entry : entries) {
                    long inInventory = inv.getOrDefault(entry.getKey(), 0L);
                    if (entry.getValue() <= 0) continue; //intermediate product/byproduct
                    long a = entry.getValue() - inInventory;
                    if (a < 0) a = 0;
                    String parsedAmount;
                    int maxStackSize = entry.getKey().getMaxStackSize();
                    if (a <= maxStackSize) {
                        parsedAmount = Long.toString(a);
                    } else {
                        parsedAmount = format(registry.getStackString(), a, a / maxStackSize, maxStackSize, a % maxStackSize);
                    }
                    sender.sendMessage(format(registry.getNeededString(), getBasicName(entry.getKey()), parsedAmount));
                }
            } else {
                for (Map.Entry<ItemStack, Long> entry : entries) {
                    long originalValues = entry.getValue();
                    if (originalValues <= 0) continue;
                    String parsedAmount;
                    int maxStackSize = entry.getKey().getMaxStackSize();
                    if (originalValues <= maxStackSize) {
                        parsedAmount = Long.toString(originalValues);
                    } else {
                        parsedAmount = format(registry.getStackString(), originalValues, originalValues / maxStackSize, maxStackSize, originalValues % maxStackSize);
                    }
                    sender.sendMessage(format(registry.getAmountString(), getBasicName(entry.getKey()), parsedAmount));
                }
            }
        }
    }

    @Nonnull
    private Map<ItemStack, Long> getInventoryAsItemList(@Nonnull Player player) {
        Map<ItemStack, Long> inv = new HashMap<>();

        for (ItemStack item : player.getInventory().getContents()) {
            // if the Item is null or air, it will return null too
            if (item == null || item.getType().isAir()) {
                continue;
            }
            add(inv, item, item.getAmount());
        }

        return inv;
    }

    @Nonnull
    public Map<ItemStack, Long> calculate(@Nonnull SlimefunItem parent, long amount) {
        Map<ItemStack, Long> result = new HashMap<>();

        // uncraft the material first to bypass the blacklist
        long multiplier = outputAmount(parent);
        long operations = (amount + multiplier - 1) / multiplier; // ceiling(needed/multiplier) but abusing fast ints
        for (ItemStack item : parent.getRecipe()) {
            if (item == null) continue;
            add(result, item, item.getAmount() * operations);
        }

        // uncraft submaterials
        SlimefunItem next = getNextItem(result, parent);
        int steps = 0;
        while (next != null) {
            if (++steps > MAX_UNCRAFT_STEPS) {
                throw new IllegalStateException("recipe tree too deep or circular (stopped at " + next.getId() + ")");
            }

            multiplier = outputAmount(next);
            operations = (result.get(next.getItem()) + multiplier - 1) / multiplier; // ceiling(needed/multiplier) but abusing fast ints
            add(result, next.getItem(), -(multiplier * operations));
            for (ItemStack item : next.getRecipe()) {
                if (item == null) continue;
                add(result, item, item.getAmount() * operations);
            }
            next = getNextItem(result, parent);
        }

        return result;
    }

    /**
     * Gets the next item of a map that needs to be uncrafted. Returns null if no items are found.
     * An item needs to be uncrafted if
     * - it is a slimefun item
     * - there is a positive amount in the map(still requires crafting), and
     * - it is not blacklisted.
     */
    @Nullable
    private SlimefunItem getNextItem(Map<ItemStack, Long> map, SlimefunItem top) {
        for (Map.Entry<ItemStack, Long> entry : map.entrySet()) {
            SlimefunItem item = SlimefunItem.getByItem(entry.getKey());
            if (item != null) {
                if (!plugin.getBlacklistedRecipes().contains(item.getRecipeType())
                        &&
                        !plugin.getBlacklistedIds().contains(item.getId())
                        &&
                        top != item
                ) {
                    if (entry.getValue() > 0) {
                        return item;
                    }
                }
            }
        }
        return null;
    }

    /**
     * How many items one craft of this recipe makes (at least 1, also for items without a recipe output).
     */
    private static long outputAmount(@Nonnull SlimefunItem item) {
        ItemStack output = item.getRecipeOutput();
        return output == null ? 1 : Math.max(1, output.getAmount());
    }

    private void add(@Nonnull Map<ItemStack, Long> map, @Nonnull ItemStack key, long amount) {
        ItemStack clone = key.clone();
        clone.setAmount(1);
        map.merge(clone, amount, Long::sum);
    }

    /**
     * Name of an item for the chat output. dough's ItemUtils.getItemName can't read vanilla item names on
     * Minecraft 26.x (it returns "unknown"), so the name comes from the item's display name or Paper's API.
     */
    @Nonnull
    static String getBasicName(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            Component displayName = meta.displayName();
            if (displayName != null) {
                return PlainTextComponentSerializer.plainText().serialize(displayName);
            }
        }

        try {
            Component rendered = GlobalTranslator.render(stack.effectiveName(), Locale.US);
            String name = PlainTextComponentSerializer.plainText().serialize(rendered);
            if (!name.isBlank() && !name.startsWith("item.") && !name.startsWith("block.")) {
                return name;
            }
        } catch (RuntimeException | LinkageError ignored) {
            // fall through to the material name
        }

        StringBuilder name = new StringBuilder();
        for (String word : stack.getType().name().toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) continue;
            if (name.length() > 0) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }
}
