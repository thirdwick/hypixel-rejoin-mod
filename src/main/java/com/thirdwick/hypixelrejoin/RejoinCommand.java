package com.thirdwick.hypixelrejoin;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;

import java.util.Collections;
import java.util.List;

public class RejoinCommand extends CommandBase {
    public static final RejoinCommand INSTANCE = new RejoinCommand();

    @Override
    public String getCommandName() {
        return "rejoin";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/rejoin [list|confirm]";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            RejoinTracker.INSTANCE.requestRequeue();
        } else if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            RejoinTracker.INSTANCE.listHistory();
        } else if (args.length == 1 && args[0].equalsIgnoreCase("confirm")) {
            RejoinTracker.INSTANCE.confirmRequeue();
        } else {
            sender.addChatMessage(new ChatComponentText("Usage: " + getCommandUsage(sender)));
        }
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "list", "confirm");
        }
        return Collections.emptyList();
    }
}
