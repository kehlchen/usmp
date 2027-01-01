package dev.kehlchen.ultimatesmp.it.harness;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

/** Resolves the official Paper server JAR through the PaperMC Fill v3 API and verifies its SHA-256. */
public final class PaperArtifactResolver {
    public record Artifact(Path jar, String build, String sha256, String source) { }

    @FunctionalInterface
    interface UriValidator {
        void validate(URI uri) throws IOException;
    }

    static final Set<String> APPROVED_HOSTS = Set.of("fill.papermc.io", "fill-data.papermc.io");
    static final long MAX_METADATA_BYTES = 8L * 1024 * 1024;
    static final long MAX_JAR_BYTES = 256L * 1024 * 1024;
    static final int MAX_REDIRECTS = 5;

    private final HarnessConfig config;
    private final UriValidator uriValidator;
    private final long maxMetadataBytes;
    private final long maxJarBytes;

    public PaperArtifactResolver(HarnessConfig config) {
        this(config, PaperArtifactResolver::requireApprovedPaperUri, MAX_METADATA_BYTES, MAX_JAR_BYTES);
    }

    /** Package-private constructor for harness self-tests using local loopback stub servers. */
    PaperArtifactResolver(HarnessConfig config, UriValidator uriValidator, long maxMetadataBytes, long maxJarBytes) {
        if (maxMetadataBytes <= 0 || maxJarBytes <= 0) {
            throw new IllegalArgumentException("Response size limits must be positive");
        }
        this.config = config;
        this.uriValidator = uriValidator;
        this.maxMetadataBytes = maxMetadataBytes;
        this.maxJarBytes = maxJarBytes;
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

        URI api = parseUri(config.apiBaseUrl() + "/v3/projects/paper/versions/"
                + config.minecraftVersion() + "/builds", "API");
        uriValidator.validate(api);
        try (HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(config.commandTimeout())
                .build()) {
            HttpResponse<byte[]> response = sendFollowingRedirects(
                    client, api, boundedBytesHandler(maxMetadataBytes));
            if (response.statusCode() != 200) {
                throw new IOException("Paper API returned HTTP " + response.statusCode() + " for " + response.uri());
            }
            Map<?, ?> build = select((List<?>) Json.parse(new String(response.body(), StandardCharsets.UTF_8)));
            int id = ((Number) build.get("id")).intValue();
            Map<?, ?> download = (Map<?, ?>) ((Map<?, ?>) build.get("downloads")).get("server:default");
            String expected = (String) ((Map<?, ?>) download.get("checksums")).get("sha256");
            Object rawUrl = download.get("url");
            if (!(rawUrl instanceof String downloadUrl) || downloadUrl.isBlank()) {
                throw new IOException("Paper API build " + id + " did not include a valid download URL");
            }
            URI url = parseUri(downloadUrl, "download");
            uriValidator.validate(url);
            requirePinnedHash(expected);

            Path target = jarPath(jars, id);
            if (!Files.isRegularFile(target) || !sha256(target).equals(expected)) {
                downloadToFile(client, url, jars, target, expected);
            }
            Files.writeString(Path.of(target + ".sha256"), expected);
            return new Artifact(target, String.valueOf(id), expected, url.toString());
        }
    }

    private void downloadToFile(HttpClient client, URI url, Path jars, Path target, String expected)
            throws IOException, InterruptedException {
        AtomicReference<Path> partialRef = new AtomicReference<>();
        AtomicReference<OutputStream> streamRef = new AtomicReference<>();
        try {
            HttpResponse<Long> file = sendFollowingRedirects(client, url, info -> {
                if (info.statusCode() != 200) {
                    return HttpResponse.BodySubscribers.replacing(0L);
                }
                IOException lengthError = validateContentLength(info, maxJarBytes);
                if (lengthError != null) {
                    return failedSubscriber(lengthError);
                }
                try {
                    Path partial = Files.createTempFile(jars, "download-", ".part");
                    partialRef.set(partial);
                    OutputStream out = Files.newOutputStream(partial);
                    streamRef.set(out);
                    return new BoundedOutputStreamSubscriber(out, maxJarBytes, () -> streamRef.set(null));
                } catch (IOException ex) {
                    return failedSubscriber(ex);
                }
            });
            if (file.statusCode() != 200) {
                throw new IOException("Download returned HTTP " + file.statusCode() + " for " + file.uri());
            }
            closeQuietly(streamRef.getAndSet(null));
            Path partial = partialRef.get();
            if (partial == null) {
                throw new IOException("Download produced no file for " + file.uri());
            }
            String actual = sha256(partial);
            if (!actual.equals(expected)) {
                throw new IOException("SHA-256 mismatch for " + file.uri() + ": expected " + expected
                        + " but got " + actual);
            }
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
            partialRef.set(null);
        } finally {
            closeQuietly(streamRef.getAndSet(null));
            Path partial = partialRef.get();
            if (partial != null) {
                Files.deleteIfExists(partial);
            }
        }
    }

    private <T> HttpResponse<T> sendFollowingRedirects(
            HttpClient client, URI initial, HttpResponse.BodyHandler<T> handler)
            throws IOException, InterruptedException {
        URI current = initial;
        for (int redirects = 0; ; redirects++) {
            uriValidator.validate(current);
            HttpResponse<T> response = await(client.sendAsync(request(current), handler), client, current);
            int status = response.statusCode();
            if (!isRedirect(status)) {
                return response;
            }
            if (redirects >= MAX_REDIRECTS) {
                throw new IOException("Too many redirects (exceeded " + MAX_REDIRECTS + ") for " + initial);
            }
            String location = response.headers().firstValue("Location").orElse(null);
            if (location == null || location.isBlank()) {
                throw new IOException("Redirect HTTP " + status + " missing Location header for " + current);
            }
            URI next;
            try {
                next = current.resolve(location.trim());
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid redirect Location '" + location + "' from " + current, ex);
            }
            // Validate target before issuing the next request.
            uriValidator.validate(next);
            current = next;
        }
    }

    private static boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }

    private static URI parseUri(String value, String label) throws IOException {
        try {
            return URI.create(value);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid Paper " + label + " URL: " + value, ex);
        }
    }

    private static void requireApprovedPaperUri(URI uri) throws IOException {
        String scheme = uri.getScheme();
        String host = uri.getHost();
        int port = uri.getPort();
        if (scheme == null || !"https".equalsIgnoreCase(scheme)) {
            throw new IOException("Refusing non-HTTPS Paper URL: " + uri);
        }
        if (uri.getUserInfo() != null || host == null) {
            throw new IOException("Refusing invalid Paper URL: " + uri);
        }
        if (port != -1 && port != 443) {
            throw new IOException("Refusing non-standard port in Paper URL: " + uri);
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (!APPROVED_HOSTS.contains(normalizedHost)) {
            throw new IOException("Refusing unapproved Paper host '" + host + "' in URL: " + uri);
        }
    }

    private static HttpResponse.BodyHandler<byte[]> boundedBytesHandler(long maxBytes) {
        return info -> {
            if (info.statusCode() != 200) {
                return HttpResponse.BodySubscribers.replacing(new byte[0]);
            }
            IOException lengthError = validateContentLength(info, maxBytes);
            if (lengthError != null) {
                return failedSubscriber(lengthError);
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            BoundedOutputStreamSubscriber delegate = new BoundedOutputStreamSubscriber(buffer, maxBytes, () -> { });
            return HttpResponse.BodySubscribers.mapping(delegate, ignored -> buffer.toByteArray());
        };
    }

    private static IOException validateContentLength(HttpResponse.ResponseInfo info, long maxBytes) {
        OptionalLong contentLength = info.headers().firstValueAsLong("Content-Length");
        if (contentLength.isPresent()) {
            long declared = contentLength.getAsLong();
            if (declared < 0 || declared > maxBytes) {
                return new IOException("Response Content-Length " + declared
                        + " exceeds limit of " + maxBytes + " bytes");
            }
        }
        return null;
    }

    private static <T> HttpResponse.BodySubscriber<T> failedSubscriber(IOException ex) {
        return new HttpResponse.BodySubscriber<>() {
            @Override
            public CompletionStage<T> getBody() {
                return CompletableFuture.failedFuture(ex);
            }

            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscription.cancel();
            }

            @Override
            public void onNext(List<ByteBuffer> item) {
            }

            @Override
            public void onError(Throwable throwable) {
            }

            @Override
            public void onComplete() {
            }
        };
    }

    private static void closeQuietly(OutputStream out) {
        if (out == null) {
            return;
        }
        try {
            out.close();
        } catch (IOException ignored) {
        }
    }

    /** Streams response bytes to an {@link OutputStream} and aborts immediately once {@code maxBytes} is exceeded. */
    private static final class BoundedOutputStreamSubscriber implements HttpResponse.BodySubscriber<Long> {
        private final OutputStream out;
        private final long maxBytes;
        private final Runnable onClosed;
        private final CompletableFuture<Long> result = new CompletableFuture<>();
        private Flow.Subscription subscription;
        private long received;
        private boolean done;

        BoundedOutputStreamSubscriber(OutputStream out, long maxBytes, Runnable onClosed) {
            this.out = out;
            this.maxBytes = maxBytes;
            this.onClosed = onClosed;
        }

        @Override
        public CompletionStage<Long> getBody() {
            return result;
        }

        @Override
        public void onSubscribe(Flow.Subscription subscription) {
            this.subscription = subscription;
            if (done) {
                subscription.cancel();
            } else {
                subscription.request(1);
            }
        }

        @Override
        public void onNext(List<ByteBuffer> item) {
            if (done) {
                return;
            }
            try {
                for (ByteBuffer buffer : item) {
                    int remaining = buffer.remaining();
                    if (remaining > maxBytes - received) {
                        fail(new IOException("Response body exceeds limit of " + maxBytes + " bytes"));
                        return;
                    }
                    received += remaining;
                    if (remaining > 0) {
                        byte[] bytes = new byte[remaining];
                        buffer.get(bytes);
                        out.write(bytes);
                    }
                }
                subscription.request(1);
            } catch (IOException ex) {
                fail(ex);
            }
        }

        @Override
        public void onError(Throwable throwable) {
            if (done) {
                return;
            }
            done = true;
            close();
            result.completeExceptionally(throwable);
        }

        @Override
        public void onComplete() {
            if (done) {
                return;
            }
            done = true;
            try {
                out.close();
                onClosed.run();
                result.complete(received);
            } catch (IOException ex) {
                onClosed.run();
                result.completeExceptionally(ex);
            }
        }

        private void fail(IOException ex) {
            done = true;
            if (subscription != null) {
                subscription.cancel();
            }
            close();
            result.completeExceptionally(ex);
        }

        private void close() {
            closeQuietly(out);
            onClosed.run();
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
