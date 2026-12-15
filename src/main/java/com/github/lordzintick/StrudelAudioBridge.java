package com.github.lordzintick;

import com.sun.net.httpserver.HttpServer;
import net.mcreator.workspace.Workspace;

import javax.sound.sampled.*;
import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;

public class StrudelAudioBridge {

    private SourceDataLine line;
    private HttpServer server;
    private int port = -1;

    public StrudelAudioBridge(Workspace workspace) {
        try {
            AudioFormat format = new AudioFormat(44100, 16, 2, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
            line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(format, 16384);
            line.start();

            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

            server.createContext("/pcm", exchange -> {
                if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    byte[] pcmBytes = exchange.getRequestBody().readAllBytes();
                    if (line != null && pcmBytes.length > 0) {
                        line.write(pcmBytes, 0, pcmBytes.length);
                    }
                }
                exchange.sendResponseHeaders(200, -1);
            });

            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                if (path.equals("/")) path = "/index.html";

                try (InputStream is = getClass().getResourceAsStream("/strudel" + path)) {
                    if (is == null) {
                        exchange.sendResponseHeaders(404, -1);
                        return;
                    }
                    byte[] bytes = is.readAllBytes();
                    exchange.getResponseHeaders().set("Content-Type", getMimeType(path));
                    exchange.sendResponseHeaders(200, bytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                }
            });

            server.createContext("/open-in-browser", exchange -> {
                Desktop.getDesktop().browse(URI.create(getUrl()));
            });

            server.createContext("/export", exchange -> {
                if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    String query = exchange.getRequestURI().getQuery();
                    String rawName = (query != null && query.startsWith("name="))
                            ? java.net.URLDecoder.decode(query.substring(5), java.nio.charset.StandardCharsets.UTF_8)
                            : "untitled";

                    String soundName = rawName.toLowerCase().replaceAll("[^a-z0-9_]", "_");
                    if (soundName.isEmpty()) soundName = "untitled";

                    byte[] oggBytes = exchange.getRequestBody().readAllBytes();

                    java.io.File soundsDir = workspace.getFolderManager().getSoundsDir();
                    soundsDir.mkdirs();
                    java.io.File outFile = new java.io.File(soundsDir, soundName + ".ogg");
                    java.nio.file.Files.write(outFile.toPath(), oggBytes);

                    final String finalName = soundName;
                    javax.swing.SwingUtilities.invokeLater(() -> {
                        net.mcreator.workspace.elements.SoundElement soundElement =
                                new net.mcreator.workspace.elements.SoundElement(
                                        finalName,
                                        java.util.List.of(finalName),
                                        "music",
                                        null
                                );
                        workspace.addSoundElement(soundElement);
                        workspace.markDirty();
                    });

                    byte[] resp = ("Exported " + soundName + ".ogg").getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, resp.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(resp);
                    }
                    return;
                }
                exchange.sendResponseHeaders(405, -1);
            });

            java.io.File strudelDir = new java.io.File(workspace.getWorkspaceFolder(), ".strudel");
            strudelDir.mkdirs();

            server.createContext("/songs/list", exchange -> {
                String[] files = strudelDir.list((dir, name) -> name.endsWith(".strudel") && !name.equals("autosave.strudel"));
                java.util.List<String> names = new java.util.ArrayList<>();
                if (files != null) {
                    java.util.Arrays.sort(files);
                    for (String f : files) {
                        names.add(f.substring(0, f.length() - ".strudel".length()));
                    }
                }
                String json = new com.google.gson.Gson().toJson(names);
                byte[] resp = json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
                exchange.sendResponseHeaders(200, resp.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(resp);
                }
            });

            server.createContext("/songs/load", exchange -> {
                String query = exchange.getRequestURI().getQuery();
                String rawName = (query != null && query.startsWith("name="))
                        ? java.net.URLDecoder.decode(query.substring(5), java.nio.charset.StandardCharsets.UTF_8)
                        : "autosave";
                String safeName = rawName.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
                java.io.File songFile = new java.io.File(strudelDir, safeName + ".strudel");

                if (!songFile.exists()) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                byte[] resp = java.nio.file.Files.readAllBytes(songFile.toPath());
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
                exchange.sendResponseHeaders(200, resp.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(resp);
                }
            });

            server.createContext("/songs/save", exchange -> {
                if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    String query = exchange.getRequestURI().getQuery();
                    String rawName = (query != null && query.startsWith("name="))
                            ? java.net.URLDecoder.decode(query.substring(5), java.nio.charset.StandardCharsets.UTF_8)
                            : "autosave";
                    String safeName = rawName.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
                    if (safeName.isEmpty()) safeName = "untitled";

                    byte[] codeBytes = exchange.getRequestBody().readAllBytes();
                    java.io.File songFile = new java.io.File(strudelDir, safeName + ".strudel");
                    java.nio.file.Files.write(songFile.toPath(), codeBytes);

                    byte[] resp = safeName.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, resp.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(resp);
                    }
                    return;
                }
                exchange.sendResponseHeaders(405, -1);
            });

            server.createContext("/songs/delete", exchange -> {
                if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    String query = exchange.getRequestURI().getQuery();
                    String rawName = (query != null && query.startsWith("name="))
                            ? java.net.URLDecoder.decode(query.substring(5), java.nio.charset.StandardCharsets.UTF_8)
                            : "";
                    String safeName = rawName.toLowerCase().replaceAll("[^a-z0-9_-]", "_");

                    if (!safeName.isEmpty() && !safeName.equals("autosave")) {
                        java.io.File songFile = new java.io.File(strudelDir, safeName + ".strudel");
                        if (songFile.exists()) {
                            songFile.delete();
                        }
                    }

                    exchange.sendResponseHeaders(200, -1);
                    return;
                }
                exchange.sendResponseHeaders(405, -1);
            });

            server.setExecutor(null);
            server.start();
            port = server.getAddress().getPort();
        } catch (LineUnavailableException | IOException e) {
            e.printStackTrace();
        }
    }

    public String getUrl() {
        return "http://localhost:" + port + "/index.html";
    }

    private String getMimeType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".json")) return "application/json; charset=utf-8";
        if (path.endsWith(".wav")) return "audio/wav";
        if (path.endsWith(".ogg")) return "audio/ogg";
        return "application/octet-stream";
    }

    public void close() {
        if (server != null) server.stop(0);
        if (line != null) {
            line.drain();
            line.close();
        }
    }
}
