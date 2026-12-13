package dev.yusuf.muqriwarsh;

import android.content.res.AssetManager;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The app's own files, served to the WebView from 127.0.0.1.
 *
 * Why a server at all: the microphone (getUserMedia) needs a secure origin, and http://127.0.0.1 is one for
 * Chromium while file:// is not. The port is fixed (and remembered by the caller) so that the origin, and with it
 * the key and the history kept in localStorage, survive a restart.
 *
 * It speaks only what a page needs: GET/HEAD, a MIME type per extension, index.html for "/", and index.html for a
 * route without an extension (/mushaf), which is how the app's own screens are addressed.
 */
final class AssetServer {
    static final int FIRST_PORT = 8734;
    private static final int LAST_PORT = FIRST_PORT + 24;
    private static final String TAG = "MuqriWarsh";

    private final AssetManager assets;
    private final String root; // "www": the app's build, copied into assets/www by build.sh
    private final ExecutorService pool = Executors.newFixedThreadPool(8);
    private ServerSocket socket;
    private volatile boolean running;

    AssetServer(AssetManager assets, String root) {
        this.assets = assets;
        this.root = root;
    }

    /** Binds the first free port at or after {@code preferred}, and starts serving. Returns the port. */
    int start(int preferred) throws IOException {
        IOException last = null;
        for (int port = Math.max(1024, preferred); port < LAST_PORT; port++) {
            try {
                ServerSocket s = new ServerSocket();
                s.setReuseAddress(true);
                s.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 64);
                socket = s;
                break;
            } catch (IOException e) {
                last = e; // taken: the next one
            }
        }
        if (socket == null) throw last != null ? last : new IOException("no free port");
        running = true;
        final ServerSocket bound = socket;
        Thread t = new Thread(() -> {
            while (running) {
                try {
                    final Socket client = bound.accept();
                    pool.execute(() -> serve(client));
                } catch (IOException e) {
                    if (running) Log.w(TAG, "accept: " + e.getMessage());
                }
            }
        }, "asset-server");
        t.setDaemon(true);
        t.start();
        return socket.getLocalPort();
    }

    void stop() {
        running = false;
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
        pool.shutdownNow();
    }

    private void serve(Socket client) {
        try (Socket c = client) {
            c.setSoTimeout(15000);
            InputStream in = new BufferedInputStream(c.getInputStream());
            OutputStream out = new BufferedOutputStream(c.getOutputStream(), 32 * 1024);

            String requestLine = readLine(in);
            if (requestLine == null || requestLine.isEmpty()) return;
            String header;
            do {
                header = readLine(in);
            } while (header != null && !header.isEmpty());

            String[] parts = requestLine.split(" ");
            if (parts.length < 2) return;
            String method = parts[0];
            String target = parts[1];
            boolean head = "HEAD".equals(method);
            if (!head && !"GET".equals(method)) {
                write(out, 405, "text/plain; charset=utf-8", "method".getBytes(StandardCharsets.UTF_8), false);
                return;
            }

            String path = target;
            String query = "";
            int q = path.indexOf('?');
            if (q >= 0) {
                query = path.substring(q + 1);
                path = path.substring(0, q);
            }
            int h = path.indexOf('#');
            if (h >= 0) path = path.substring(0, h);
            try {
                path = URLDecoder.decode(path, "UTF-8");
            } catch (Exception ignored) {
            }
            if (path.contains("..")) path = "/";

            // the few endpoints the app calls: upstream they live in a Cloudflare Worker; here they are answered
            // from the same files, on the phone, with no server of anyone else's in the middle
            if (path.startsWith("/api/")) {
                Reply reply = api(path, query);
                write(out, reply.status, "application/json; charset=utf-8",
                        reply.body.getBytes(StandardCharsets.UTF_8), head);
                return;
            }

            String asset = resolve(path);
            if (asset == null) {
                write(out, 404, "text/plain; charset=utf-8", "not found".getBytes(StandardCharsets.UTF_8), head);
                return;
            }
            byte[] body = read(asset);
            if (body == null) {
                write(out, 404, "text/plain; charset=utf-8", "not found".getBytes(StandardCharsets.UTF_8), head);
                return;
            }
            write(out, 200, mime(asset), body, head);
        } catch (IOException e) {
            Log.w(TAG, "serve: " + e.getMessage());
        }
    }

    /** The asset behind a URL path: the file, else the file + .html, else index.html (the app's own routes). */
    private String resolve(String path) {
        if (path.isEmpty() || path.equals("/")) return root + "/index.html";
        String rel = path.startsWith("/") ? path.substring(1) : path;
        String direct = root + "/" + rel;
        if (exists(direct)) return direct;
        if (!rel.contains(".") || rel.endsWith(".html")) {
            if (exists(direct + ".html")) return direct + ".html";
        }
        if (!rel.contains(".")) return root + "/index.html"; // /mushaf and the app's other screens
        return null;
    }

    private boolean exists(String asset) {
        try (InputStream ignored = assets.open(asset)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private byte[] read(String asset) {
        try (InputStream in = assets.open(asset, AssetManager.ACCESS_STREAMING)) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream(64 * 1024);
            byte[] chunk = new byte[32 * 1024];
            int n;
            while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
            return buf.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    private void write(OutputStream out, int status, String type, byte[] body, boolean head) throws IOException {
        String head1 = "HTTP/1.1 " + status + " " + (status == 200 ? "OK" : status == 404 ? "Not Found" : "Method Not Allowed") + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Cache-Control: no-cache\r\n"
                + "Connection: close\r\n\r\n";
        out.write(head1.getBytes(StandardCharsets.ISO_8859_1));
        if (!head) out.write(body);
        out.flush();
    }

    private static String readLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder(120);
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') return sb.toString();
            if (c != '\r') sb.append((char) c);
            if (sb.length() > 8192) break;
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private static String mime(String asset) {
        String a = asset.toLowerCase();
        if (a.endsWith(".html")) return "text/html; charset=utf-8";
        if (a.endsWith(".js") || a.endsWith(".mjs")) return "text/javascript; charset=utf-8";
        if (a.endsWith(".css")) return "text/css; charset=utf-8";
        if (a.endsWith(".json") || a.endsWith(".map")) return "application/json; charset=utf-8";
        if (a.endsWith(".webmanifest") || a.endsWith("manifest.json")) return "application/manifest+json; charset=utf-8";
        if (a.endsWith(".svg")) return "image/svg+xml";
        if (a.endsWith(".png")) return "image/png";
        if (a.endsWith(".jpg") || a.endsWith(".jpeg")) return "image/jpeg";
        if (a.endsWith(".webp")) return "image/webp";
        if (a.endsWith(".ico")) return "image/x-icon";
        if (a.endsWith(".woff2")) return "font/woff2";
        if (a.endsWith(".woff")) return "font/woff";
        if (a.endsWith(".ttf")) return "font/ttf";
        if (a.endsWith(".txt") || a.endsWith(".md")) return "text/plain; charset=utf-8";
        if (a.endsWith(".xml")) return "application/xml; charset=utf-8";
        if (a.endsWith(".wasm")) return "application/wasm";
        if (a.endsWith(".mp3")) return "audio/mpeg";
        if (a.endsWith(".m4a")) return "audio/mp4";
        if (a.endsWith(".webm")) return "audio/webm";
        return "application/octet-stream";
    }

    // ── the app's own endpoints, answered on the phone ────────────────────────────────────────────────────────
    // Upstream these are the Cloudflare Worker's (/api/tafsir, /api/library, /api/sessions). A copy built from the
    // public repository has Ibn Juzay's tafsir only if those files were exported into it, and has no Shamela
    // library at all, so the answers here are the same words the Worker uses for that case: the teacher says the
    // book is not in this copy instead of failing silently.
    private static final String TAFSIR_MISSING = "تفسير ابن جُزَيّ غير مثبَّت في هذه النسخة من التطبيق.";
    private static final String LIBRARY_PRIVATE = "هذا الكتاب ليس في هذه النسخة من التطبيق: مكتبة الشاملة على حاسوب صاحبه.";

    private static final class Reply {
        final int status;
        final String body;

        Reply(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    private Reply api(String path, String query) {
        try {
            if (path.equals("/api/tafsir")) return tafsir(query);
            if (path.equals("/api/library")) return new Reply(403, error(LIBRARY_PRIVATE));
            if (path.equals("/api/sessions")) return new Reply(404, error("لا تُحفَظ الجلسات على خادم في هذه النسخة."));
            if (path.equals("/api/audio")) return new Reply(404, error("لا تسجيل صوتي في هذه النسخة."));
            return new Reply(404, error("no such endpoint"));
        } catch (Exception e) {
            return new Reply(500, error(String.valueOf(e.getMessage())));
        }
    }

    /** Ibn Juzay on one ayah, from the files the app already carries (the Worker's /api/tafsir). */
    private Reply tafsir(String query) throws Exception {
        String book = param(query, "book", "ibn_juzay");
        int hafs = Integer.parseInt(param(query, "hafs", "0"));
        if (!book.equals("ibn_juzay")) return new Reply(403, error(LIBRARY_PRIVATE));
        if (hafs <= 0) return new Reply(404, error("لا توجد هذه الآية"));
        byte[] indexBytes = read(root + "/tafsir/hafs_surah.json");
        if (indexBytes == null) return new Reply(404, error(TAFSIR_MISSING));
        JSONArray index = new JSONArray(new String(indexBytes, StandardCharsets.UTF_8));
        int surah = hafs < index.length() ? index.optInt(hafs, -1) : -1;
        if (surah < 0) return new Reply(404, error("لا توجد هذه الآية"));
        byte[] bookBytes = read(root + "/tafsir/ibn_juzay/" + surah + ".json");
        if (bookBytes == null) return new Reply(404, error(TAFSIR_MISSING));
        JSONObject d = new JSONObject(new String(bookBytes, StandardCharsets.UTF_8));
        JSONObject ayah = d.optJSONObject("ayat") == null ? null : d.getJSONObject("ayat").optJSONObject(String.valueOf(hafs));
        if (ayah == null) return new Reply(404, error("لا يوجد كلام لابن جُزَيّ على هذه الآية"));
        JSONObject out = new JSONObject();
        out.put("ok", true);
        out.put("book", d.optString("book"));
        out.put("author", d.optString("author"));
        out.put("part", ayah.optString("part"));
        out.put("page", ayah.optInt("page"));
        out.put("text", ayah.optString("text"));
        return new Reply(200, out.toString());
    }

    private static String error(String message) {
        try {
            return new JSONObject().put("ok", false).put("error", message).toString();
        } catch (Exception e) {
            return "{\"ok\":false}";
        }
    }

    private static String param(String query, String name, String fallback) {
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq < 0) continue;
            if (!pair.substring(0, eq).equals(name)) continue;
            try {
                return URLDecoder.decode(pair.substring(eq + 1), "UTF-8");
            } catch (Exception e) {
                return fallback;
            }
        }
        return fallback;
    }
}
