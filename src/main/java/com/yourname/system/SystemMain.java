package com.yourname.system;

import com.yourname.system.MaintenanceCommand;
import com.yourname.system.MaintenanceListener;
import com.yourname.system.friend.FriendCommand;
import com.yourname.system.friend.FriendGUI;
import com.yourname.system.friend.FriendManager;
import com.yourname.system.party.PartyCommand;
import com.yourname.system.party.PartyGUI;
import com.yourname.system.party.PartyManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class SystemMain extends JavaPlugin implements CommandExecutor, Listener {

    private static SystemMain instance;

    // 🌐 あなたのRenderアプリのURL（末尾に /get_command をつける）
    private final String BOT_API_URL = "https://discordbot-xokk.onrender.com/get_command";

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        // 0. メンテナンス機能の登録
        if (getCommand("maintenance") != null) {
            getCommand("maintenance").setExecutor(new MaintenanceCommand(this));
        }
        getServer().getPluginManager().registerEvents(new MaintenanceListener(this), this);

        // 1. フレンド機能の登録
        FriendManager friendManager = new FriendManager(this);
        FriendCommand friendCmd = new FriendCommand(friendManager);
        if (getCommand("f") != null) {
            getCommand("f").setExecutor(friendCmd);
        }
        Bukkit.getPluginManager().registerEvents(new FriendGUI(friendManager), this);

        // 2. パーティー機能の登録
        PartyManager partyManager = new PartyManager();
        PartyCommand partyCmd = new PartyCommand(partyManager);
        if (getCommand("p") != null) {
            getCommand("p").setExecutor(partyCmd);
        }
        Bukkit.getPluginManager().registerEvents(new PartyGUI(partyManager), this);

        // 3. システムコマンドの登録
        if (getCommand("systemplugin") != null) getCommand("systemplugin").setExecutor(this);
        if (getCommand("hub") != null) getCommand("hub").setExecutor(this);
        if (getCommand("leave") != null) getCommand("leave").setExecutor(this);
        if (getCommand("sethub") != null) getCommand("sethub").setExecutor(this);

        // 4. イベントの登録
        Bukkit.getPluginManager().registerEvents(this, this);

        // ---------------------------------------------------------
        // 🔄 5. HTTPコンソールブリッジの定期タスク開始 (3秒ごと)
        // ---------------------------------------------------------
        new BukkitRunnable() {
            @Override
            public void run() {
                fetchAndExecuteCommand();
            }
        }.runTaskTimerAsynchronously(this, 0L, 60L); // 60L = 3秒 (20tick = 1秒)

        getLogger().info("SystemPlugin が正常に有効化されました！（Discordコンソール連携有効）");
    }

    @Override
    public void onDisable() {
        getLogger().info("SystemPlugin が停止しました。");
    }

    public static SystemMain getInstance() {
        return instance;
    }

    // --- Discordからのコマンドを取得して実行する処理 ---
    private void fetchAndExecuteCommand() {
        try {
            URL url = new URL(BOT_API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);

            if (conn.getResponseCode() == 200) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                String json = response.toString();
                
                // 返ってきたJSONから "command":"..." の中身を抜き出す簡易パース
                if (json.contains("\"command\":\"") && !json.contains("\"command\":\"\"")) {
                    int startIndex = json.indexOf("\"command\":\"") + 11;
                    int endIndex = json.indexOf("\"", startIndex);
                    String command = json.substring(startIndex, endIndex);

                    if (!command.isEmpty()) {
                        // マイクラのメインスレッドに戻して安全にコンソールコマンドを実行
                        Bukkit.getScheduler().runTask(this, () -> {
                            getLogger().info("Discordから受信したコマンドを実行します: " + command);
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
                        });
                    }
                }
            }
        } catch (Exception e) {
            // 接続エラーなどは無視して次回リトライ
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // ★ /systemplugin reload（コンソール・Discordからも実行可能）
        if (command.getName().equalsIgnoreCase("systemplugin")) {
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("system.admin")) {
                    sender.sendMessage("§c権限がありません。");
                    return true;
                }
                reloadConfig();
                sender.sendMessage("§a§l[System] §aconfig.yml を再読み込みしました！");
                if (sender instanceof Player) {
                    Player p = (Player) sender;
                    p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
                }
                return true;
            }
            sender.sendMessage("§c使用方法: /systemplugin reload");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("プレイヤーのみ実行できます。");
            return true;
        }

        Player player = (Player) sender;

        if (command.getName().equalsIgnoreCase("sethub")) {
            if (!player.hasPermission("system.admin")) {
                player.sendMessage("§c権限がありません。");
                return true;
            }
            saveHubLocation(player.getLocation());
            player.sendMessage("§a§l[System] §aロビーのスポーン地点を設定しました！");
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            return true;
        }

        if (command.getName().equalsIgnoreCase("hub") || command.getName().equalsIgnoreCase("leave")) {
            teleportToHub(player);
            return true;
        }

        return false;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        double voidY = getConfig().getDouble("void-y", 0.0);

        if (player.getLocation().getY() < voidY) {
            teleportToHub(player);
        }
    }

    public void teleportToHub(Player player) {
        Location hubLoc = getHubLocation();
        if (hubLoc == null) {
            player.sendMessage("§cロビーの位置が設定されていません！ /sethub で設定してください。");
            return;
        }

        player.teleport(hubLoc);
        player.setFallDistance(0);
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
    }

    private void saveHubLocation(Location loc) {
        getConfig().set("hub.world", loc.getWorld().getName());
        getConfig().set("hub.x", loc.getX());
        getConfig().set("hub.y", loc.getY());
        getConfig().set("hub.z", loc.getZ());
        getConfig().set("hub.yaw", loc.getYaw());
        getConfig().set("hub.pitch", loc.getPitch());
        saveConfig();
    }

    private Location getHubLocation() {
        if (!getConfig().contains("hub.world")) return null;
        String worldName = getConfig().getString("hub.world");
        double x = getConfig().getDouble("hub.x");
        double y = getConfig().getDouble("hub.y");
        double z = getConfig().getDouble("hub.z");
        float yaw = (float) getConfig().getDouble("hub.yaw");
        float pitch = (float) getConfig().getDouble("hub.pitch");

        if (Bukkit.getWorld(worldName) == null) return null;
        return new Location(Bukkit.getWorld(worldName), x, y, z, yaw, pitch);
    }
}
