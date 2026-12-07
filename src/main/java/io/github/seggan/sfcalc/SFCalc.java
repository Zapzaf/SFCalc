package io.github.seggan.sfcalc;

import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import lombok.Getter;
import org.bukkit.command.TabExecutor;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

@Getter
public class SFCalc extends JavaPlugin implements Listener {

    private static SFCalc instance;
    private final Set<RecipeType> blacklistedRecipes = new HashSet<>();
    private final Set<String> blacklistedIds = new HashSet<>();
    private Calculator calculator;
    private StringRegistry stringRegistry;

    @Override
    public void onEnable() {
        instance = this;

        // This port has no auto-updater (it would download upstream builds that don't run on 26.3)
        // and no automatic error reports to the upstream author.
        saveDefaultConfig();

        {
            new SFCalcMetrics(this);

            stringRegistry = new StringRegistry(getConfig(), new File(getDataFolder(), "config.yml"));
            calculator = new Calculator(this);

            blacklistedRecipes.add(RecipeType.ORE_WASHER);
            blacklistedRecipes.add(RecipeType.GEO_MINER);
            blacklistedRecipes.add(RecipeType.GOLD_PAN);
            blacklistedRecipes.add(RecipeType.MOB_DROP);
            blacklistedRecipes.add(RecipeType.BARTER_DROP);
            blacklistedRecipes.add(RecipeType.ORE_CRUSHER);
            blacklistedRecipes.add(RecipeType.NULL);

            blacklistedIds.add("UU_MATTER");
            blacklistedIds.add("SILICON");
            blacklistedIds.add("FALLEN_METEOR");
            blacklistedIds.add("RUBBER");
            blacklistedIds.add("VOID_BIT");
            if (getConfig().getBoolean("options.use-carbon-instead-of-coal", true)) {
                blacklistedIds.add("CARBON");
            }

            TabExecutor calcCommand = new CalcCommand(this);
            getCommand("sfcalc").setExecutor(calcCommand);
            getCommand("sfcalc").setTabCompleter(calcCommand);
        }
    }

    @Override
    public void onDisable() {
        instance = null;
    }

    public Calculator getCalc() {
        return calculator;
    }

}
