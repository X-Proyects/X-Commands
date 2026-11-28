package com.fabian.xcommands.bootstrap;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;

/**
 * Auto-downloader for X-API.
 * Call {@link #ensurePresent(JavaPlugin)} inside {@code onLoad()}.
 *
 * @return {@code true} if X-API is loaded and ready; {@code false} if it was
 *         just downloaded (or missing) and a server restart is required.
 */
public final class XAPIBootstrapper {

    private static final String JAR_NAME = "X-API.jar";
    private static final String MODRINTH_API_URL =
            "https://api.modrinth.com/v2/project/xapi/version?limit=1";
    private static final String SPIGET_DOWNLOAD_URL =
            "https://api.spiget.org/v2/resources/140963/download";

    private XAPIBootstrapper() {
    }

    public static boolean ensurePresent(JavaPlugin plugin) {
        Logger log = plugin.getLogger();

        if (Bukkit.getPluginManager().getPlugin("X-API") != null) {
            return true;
        }

        File pluginsDir = plugin.getDataFolder().getParentFile();
        if (pluginsDir == null) {
            pluginsDir = new File("plugins");
        }
        File xapiJar = new File(pluginsDir, JAR_NAME);

        if (xapiJar.exists()) {
            log.warning("X-API.jar found in plugins/ but is not loaded yet. Please restart the server.");
            return false;
        }

        log.info("X-API not found. Attempting automatic download...");
        boolean downloaded = downloadXAPI(xapiJar, log);

        if (downloaded) {
            log.info("X-API downloaded successfully to plugins/" + JAR_NAME);
            log.warning("A server restart is required to load X-API.");
            Bukkit.broadcast(
                    ChatColor.translateAlternateColorCodes('&',
                            "&8[&b" + plugin.getName() + "&8] &eX-API was downloaded automatically. Please restart the server."),
                    "bukkit.broadcast.admin"
            );
        } else {
            log.severe("Could not auto-download X-API. Please install it manually in plugins/");
            log.severe("Download X-API from Modrinth or SpigotMC.");
        }
        return false;
    }

    private static boolean downloadXAPI(File destination, Logger log) {

        String modrinthUrl = resolveModrinthUrl(log);
        if (modrinthUrl != null && downloadFrom(modrinthUrl, destination, log)) return true;

        if (!SPIGET_DOWNLOAD_URL.contains("/resources/0/")) {
            return downloadFrom(SPIGET_DOWNLOAD_URL, destination, log);
        }
        return false;
    }

    private static boolean downloadFrom(String urlStr, File destination, Logger log) {
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(urlStr).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("User-Agent", "X-Projects-AutoDownloader/1.0");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(true);

            int status = conn.getResponseCode();
            if (status == HttpURLConnection.HTTP_MOVED_TEMP
                    || status == HttpURLConnection.HTTP_MOVED_PERM
                    || status == 307 || status == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location != null && !location.isEmpty()) {
                    return downloadFrom(location, destination, log);
                }
                return false;
            }

            if (status != HttpURLConnection.HTTP_OK) {
                log.warning("HTTP " + status + " from " + urlStr);
                return false;
            }

            if (destination.getParentFile() != null && !destination.getParentFile().exists()) {
                destination.getParentFile().mkdirs();
            }

            try (InputStream in = conn.getInputStream()) {
                Files.copy(in, destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            if (destination.length() < 1024) {
                log.warning("Downloaded file looks invalid (" + destination.length() + " bytes).");
                destination.delete();
                return false;
            }
            return true;
        } catch (Exception e) {
            log.warning("Download failed from " + urlStr + ": " + e.getMessage());
            if (destination.exists()) {
                destination.delete();
            }
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String resolveModrinthUrl(Logger log) {
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(MODRINTH_API_URL).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("User-Agent", "X-Projects-AutoDownloader/1.0");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) return null;

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
            }
            String json = sb.toString();
            int filesIdx = json.indexOf("\"files\"");
            if (filesIdx < 0) return null;
            int urlIdx = json.indexOf("\"url\"", filesIdx);
            if (urlIdx < 0) return null;
            int start = json.indexOf('"', urlIdx + 5) + 1;
            int end = json.indexOf('"', start);
            if (start <= 0 || end <= start) return null;
            return json.substring(start, end);
        } catch (Exception e) {
            log.warning("Modrinth lookup failed: " + e.getMessage());
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
