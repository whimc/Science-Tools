package edu.whimc.sciencetools.commands.subcommands;

import edu.whimc.sciencetools.gui.ScienceToolGui;
import edu.whimc.sciencetools.utils.Utils;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Opens the participant's read-only measurement history.
 */
public class History extends AbstractSubCommand {

    private final ScienceToolGui gui;

    /**
     * Constructs the history command.
     *
     * @param gui The same menu used by the Tricorder.
     */
    public History(ScienceToolGui gui) {
        super("history", null, null, "See your last five measurements", Permission.USER);
        this.gui = gui;
    }

    @Override
    protected boolean commandRoutine(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            Utils.msg(sender, "&cOnly players can view their measurements.");
            return false;
        }
        if (args.length != 0) {
            Utils.msg(sender, getUsage());
            return false;
        }
        this.gui.openHistory((Player) sender);
        return true;
    }
}
