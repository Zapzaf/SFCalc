package io.github.seggan.sfcalc;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.common.CommonPatterns;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static io.github.seggan.sfcalc.StringRegistry.format;

/**
 * /sfcalc [calc] &lt;item&gt; [amount]
 */
public class CalcCommand implements TabExecutor {

    private static final String CALC_SUBCOMMAND = "calc";

    private final SFCalc plugin;

    public CalcCommand(SFCalc pl) {
        this.plugin = pl;
    }

    @Override
    public boolean onCommand(@Nonnull CommandSender sender, @Nonnull Command command, @Nonnull String alias, @Nonnull String[] args) {
        String[] arguments = withoutCalcSubcommand(args);

        // Returning false makes Bukkit show the usage line from plugin.yml
        if (arguments.length == 0 || arguments.length > 2) {
            return false;
        }

        StringRegistry registry = plugin.getStringRegistry();

        long amount = 1;
        if (arguments.length == 2) {
            if (!CommonPatterns.NUMERIC.matcher(arguments[1]).matches()) {
                sender.sendMessage(format(registry.getNotANumberString()));
                return true;
            }

            try {
                amount = Long.parseLong(arguments[1]);
            } catch (NumberFormatException e) {
                amount = 0;
            }

            if (amount <= 0 || amount > Integer.MAX_VALUE) {
                sender.sendMessage(format(registry.getInvalidNumberString()));
                return true;
            }
        }

        SlimefunItem item = SlimefunItem.getById(arguments[0].toUpperCase(Locale.ROOT));
        if (item == null) {
            sender.sendMessage(format(registry.getNoItemString()));
            return true;
        }

        SFCalcMetrics.addItemSearched(item.getItemName());
        plugin.getCalc().printResults(sender, item, amount, false);
        return true;
    }

    @Override
    public List<String> onTabComplete(@Nonnull CommandSender sender, @Nonnull Command command, @Nonnull String alias, @Nonnull String[] args) {
        List<String> tabs = new ArrayList<>();
        String[] arguments = withoutCalcSubcommand(args);

        if (arguments.length != 1) {
            return tabs;
        }

        // Read the registry each time: addons may register items after the first completion
        String typed = arguments[0].toLowerCase(Locale.ROOT);
        for (SlimefunItem item : Slimefun.getRegistry().getEnabledSlimefunItems()) {
            String id = item.getId().toLowerCase(Locale.ROOT);
            if (!item.isHidden() && id.contains(typed)) {
                tabs.add(id);
            }
        }

        tabs.sort(null);

        if (args.length == 1 && CALC_SUBCOMMAND.startsWith(typed)) {
            tabs.add(0, CALC_SUBCOMMAND);
        }

        return tabs;
    }

    /**
     * plugin.yml has always documented "/sfcalc calc &lt;item&gt;": accept that form as well as "/sfcalc &lt;item&gt;".
     */
    @Nonnull
    private static String[] withoutCalcSubcommand(@Nonnull String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase(CALC_SUBCOMMAND)) {
            return Arrays.copyOfRange(args, 1, args.length);
        }

        return args;
    }
}
