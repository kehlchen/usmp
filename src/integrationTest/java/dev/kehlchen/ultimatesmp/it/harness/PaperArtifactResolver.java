package dev.kehlchen.ultimatesmp.it.harness;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Resolves the official Paper server JAR through the PaperMC Fill v3 API and verifies its SHA-256. */
public final class PaperArtifactResolver {
    public record Artifact(Path jar, String build, String sha256, String source) { }

    private final HarnessConfig config;

    public PaperArtifactResolver(HarnessConfig config) {
        this.config = config;
    }

    public Artifact resolve() throws IOException, InterruptedException {
        Artifact artifact = locate();
        Files.createDirectories(config.diagnosticsDir());
        Files.writeString(config.diagnosticsDir().resolve("resolved-paper.properties"),
                "minecraftVersion=" + config.minecraftVersion()
                        + "\npaperBuild=" + artifact.build()
                        + "\nsha256=" + artifact.sha256()
                        + "\nsource=" + artifact.source() + "\n");
        return artifact;
    }

    private Artifact locate() throws IOException, InterruptedException {
        if (config.paperJar() != null) {
            String hash = sha256(config.paperJar());
            requirePinnedHash(hash);
            return new Artifact(config.paperJar(), "local-override", hash, config.paperJar().toString());
        }
        Path jars = config.cacheDir().resolve("jars");
        Files.createDirectories(jars);
        // A pinned build that is already cached and intact needs no network access.
        if (config.paperBuild() > 0) {
            Path cached = jarPath(jars, config.paperBuild());
            Path sidecar = Path.of(cached + ".sha256");
            if (Files.isRegularFile(cached) && Files.isRegularFile(sidecar)) {
                String hash = sha256(cached);
                if (hash.equals(Files.readString(sidecar).trim())) {
                    requirePinnedHash(hash);
                    return new Artifact(cached, String.valueOf(config.paperBuild()), hash, "cache");
                }
            }
        }

        URI api = URI.create(config.apiBaseUrl() + "/v3/projects/paper/versions/"
                + config.minecraftVersion() + "/builds");
        try (HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(config.commandTimeout())
                .build()) {
            HttpResponse<String> response = await(client.sendAsync(
                    request(api), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)), client, api);
            if (response.statusCode() != 200) {
                throw new IOException("Paper API returned HTTP " + response.statusCode() + " for " + api);
            }
            Map<?, ?> build = select((List<?>) Json.parse(response.body()));
            int id = ((Number) build.get("id")).intValue();
            Map<?, ?> download = (Map<?, ?>) ((Map<?, ?>) build.get("downloads")).get("server:default");
            String expected = (String) ((Map<?, ?>) download.get("checksums")).get("sha256");
            URI url = URI.create((String) download.get("url"));
            if ("https".equals(api.getScheme()) && !"https".equals(url.getScheme())) {
                throw new IOException("Refusing non-HTTPS download: " + url);
            }
            requirePinnedHash(expected);

            Path target = jarPath(jars, id);
            if (!Files.isRegularFile(target) || !sha256(target).equals(expected)) {
                Path partial = Files.createTempFile(jars, "download-", ".part");
                try {
                    HttpResponse<Path> file = await(client.sendAsync(
                            request(url), HttpResponse.BodyHandlers.ofFile(partial)), client, url);
                    if (file.statusCode() != 200) {
                        throw new IOException("Download returned HTTP " + file.statusCode() + " for " + url);
                    }
                    String actual = sha256(partial);
                    if (!actual.equals(expected)) {
                        throw new IOException("SHA-256 mismatch for " + url + ": expected " + expected
                                + " but got " + actual);
                    }
                    Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(partial);
                }
            }
            Files.writeString(Path.of(target + ".sha256"), expected);
            return new Artifact(target, String.valueOf(id), expected, url.toString());
        }
    }

    /** A pinned build wins; otherwise the newest build in one of the allowed channels. */
    private Map<?, ?> select(List<?> builds) throws IOException {
        Map<?, ?> best = null;
        for (Object entry : builds) {
            Map<?, ?> build = (Map<?, ?>) entry;
            int id = ((Number) build.get("id")).intValue();
            boolean wanted = config.paperBuild() > 0
                    ? id == config.paperBuild()
                    : config.channels().contains(String.valueOf(build.get("channel")));
            if (wanted && (best == null || id > ((Number) best.get("id")).intValue())) {
                best = build;
            }
        }
        if (best == null) {
            throw new IOException("No Paper " + config.minecraftVersion() + " build matches "
                    + (config.paperBuild() > 0 ? "build " + config.paperBuild() : "channels " + config.channels()));
        }
        return best;
    }

    private HttpRequest request(URI uri) {
        return HttpRequest.newBuilder(uri).header("User-Agent", config.userAgent()).GET().build();
    }

    /** Bounds the whole transfer, not only the response headers. */
    private <T> HttpResponse<T> await(Future<HttpResponse<T>> future, HttpClient client, URI uri)
            throws IOException, InterruptedException {
        try {
            return future.get(config.downloadTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            client.shutdownNow();
            throw new IOException("Request to " + uri + " timed out after " + config.downloadTimeout().toSeconds() + " s", ex);
        } catch (ExecutionException ex) {
            throw new IOException("Request to " + uri + " failed: " + ex.getCause(), ex.getCause());
        }
    }

    private Path jarPath(Path directory, int build) {
        return directory.resolve("paper-" + config.minecraftVersion() + "-" + build + ".jar");
    }

    private void requirePinnedHash(String actual) throws IOException {
        if (config.paperSha256() != null && !config.paperSha256().equalsIgnoreCase(actual)) {
            throw new IOException("Paper JAR SHA-256 " + actual + " differs from pinned " + config.paperSha256());
        }
    }

    static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new DigestInputStream(Files.newInputStream(file), digest)) {
                in.transferTo(java.io.OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
