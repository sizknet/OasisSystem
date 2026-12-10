package com.yourname.system;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class SystemCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // /systemplugin reload の処理
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            // 管理者権限のチェック
            if (!sender.hasPermission("systemplugin.admin")) {
                sender.sendMessage("§cこのコマンドを実行する権限がありません。");
                return true;
            }

            // config.yml を再読み込み（メインクラスのインスタンス経由）
            SystemMain.getInstance().reloadConfig();
            sender.sendMessage("§a[SystemPlugin] config.yml を再読み込みしました！");
            return true;
        }

        sender.sendMessage("§c使用方法: /systemplugin reload");
        return true;
    }
}
