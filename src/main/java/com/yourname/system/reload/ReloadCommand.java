package com.yourname.system.reload;

import com.yourname.system.SystemMain;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class ReloadCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("system.admin")) {
                sender.sendMessage("§cこのコマンドを実行する権限がありません。");
                return true;
            }

            SystemMain.getInstance().reloadConfig();
            sender.sendMessage("§a[SystemPlugin] config.yml を再読み込みしました！");
            return true;
        }

        sender.sendMessage("§c使用方法: /systemplugin reload");
        return true;
    }
}
