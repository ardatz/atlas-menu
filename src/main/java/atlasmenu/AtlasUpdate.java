package atlasmenu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Looks at the latest GitHub release of one repository and fetches its jar. A download is kept only if its size and
 * SHA-256 are the ones GitHub lists for that file, and only from that repository's release downloads.
 */
public final class AtlasUpdate {
    public record Release(String version, String file, String url, String sha256, long size) {
    }

    private static final long LARGEST = 64L * 1024 * 1024;

    private final String repository;
    private final Pattern asset;

    public AtlasUpdate(String repository, String assetPattern) {
        this.repository = repository;
        this.asset = Pattern.compile(assetPattern);
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    private static HttpRequest get(String url) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60))
                .header("User-Agent", "atlas-updater").build();
    }

    /** The latest release if it is newer than {@code current}, else null. */
    public Release newer(String current) throws IOException, InterruptedException {
        try (HttpClient http = client()) {
            HttpResponse<String> answer = http.send(get("https://api.github.com/repos/" + repository + "/releases/latest"),
                    HttpResponse.BodyHandlers.ofString());
            if (answer.statusCode() != 200) {
                throw new IOException("GitHub answered " + answer.statusCode());
            }
            return parse(answer.body(), current);
        }
    }

    Release parse(String body, String current) {
        JsonObject release = JsonParser.parseString(body).getAsJsonObject();
        String version = release.get("tag_name").getAsString().replaceFirst("^v", "");
        if (!isNewer(version, current)) {
            return null;
        }
        for (JsonElement element : release.getAsJsonArray("assets")) {
            JsonObject file = element.getAsJsonObject();
            String name = file.get("name").getAsString();
            if (!asset.matcher(name).matches()) {
                continue;
            }
            String url = file.get("browser_download_url").getAsString();
            JsonElement digest = file.get("digest");
            long size = file.get("size").getAsLong();
            if (!url.startsWith("https://github.com/" + repository + "/releases/download/") || size > LARGEST
                    || digest == null || digest.isJsonNull() || !digest.getAsString().startsWith("sha256:")) {
                return null;
            }
            return new Release(version, name, url, digest.getAsString().substring(7), size);
        }
        return null;
    }

    static boolean isNewer(String found, String current) {
        if (!found.matches("\\d+(\\.\\d+)*")) {
            return false;
        }
        String[] a = found.split("\\.");
        String[] b = current.split("[-+]")[0].split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? Integer.parseInt(a[i]) : 0;
            int y = i < b.length ? Integer.parseInt(b[i]) : 0;
            if (x != y) {
                return x > y;
            }
        }
        return false;
    }

    /** Downloads into {@code folder} and returns the checked file. */
    public Path download(Release release, Path folder) throws IOException, InterruptedException {
        Files.createDirectories(folder);
        Path file = folder.resolve("download");
        MessageDigest sha;
        try {
            sha = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        long total = 0;
        try (HttpClient http = client()) {
            HttpResponse<InputStream> answer = http.send(get(release.url()), HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = answer.body(); OutputStream out = Files.newOutputStream(file)) {
                if (answer.statusCode() != 200) {
                    throw new IOException("GitHub answered " + answer.statusCode());
                }
                byte[] buffer = new byte[65536];
                for (int n; (n = in.read(buffer)) > 0; ) {
                    total += n;
                    if (total > release.size()) {
                        break;
                    }
                    sha.update(buffer, 0, n);
                    out.write(buffer, 0, n);
                }
            }
        }
        if (total != release.size() || !HexFormat.of().formatHex(sha.digest()).equalsIgnoreCase(release.sha256())) {
            Files.deleteIfExists(file);
            throw new IOException("The downloaded file does not match the release");
        }
        return file;
    }

    /** Replaces {@code old} with the downloaded file when the game closes. */
    public static void installOnExit(Path old, Path staged, Path target) throws IOException {
        // the helper runs from its own copy, so that the file it moves is not the one it is running from
        Path helper = staged.resolveSibling("helper.jar");
        Files.copy(staged, helper, StandardCopyOption.REPLACE_EXISTING);
        String java = ProcessHandle.current().info().command().orElse("java");
        String pid = Long.toString(ProcessHandle.current().pid());
        ProcessBuilder waiting = new ProcessBuilder(java, "-cp", helper.toString(), AtlasUpdateSwap.class.getName(), pid,
                old.toString(), staged.toString(), target.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!AtlasUpdateSwap.swap(old, staged, target)) {
                try {
                    waiting.start();
                } catch (IOException e) {
                    System.err.println("Update not installed: " + e);
                }
            }
        }));
    }
}
