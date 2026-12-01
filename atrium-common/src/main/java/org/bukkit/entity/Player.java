package org.bukkit.entity;

import org.bukkit.command.CommandSender;

public interface Player extends LivingEntity, CommandSender {
    String getName();
    void kickPlayer(String message);
    boolean isOp();
}
