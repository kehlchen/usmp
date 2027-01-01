package dev.kehlchen.ultimatesmp.it.harness;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Owns one server process: output capture, waiting for log lines, console input and shutdown.
 * Knows nothing about Paper or Ultimate SMP. Always use it in try-with-resources.
 */
public final class ServerProcess implements AutoCloseable {
    /** Result of a shutdown. {@code forced} means the polite console command was not enough. */
    public record Exit(int code, boolean forced) { }

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-?]*[ -/]*[@-~]");

    private final Process process;
    private final Duration shutdownTimeout;
    private final Duration killGrace;
    private final List<String> lines = new ArrayList<>();
    private final List<Thread> readers = new ArrayList<>();
    private final PrintWriter logWriter;
    private final Writer console;
    private final Thread shutdownHook;
    private int openStreams = 2;
    private boolean closed;

    private ServerProcess(Process process, PrintWriter logWriter, Duration shutdownTimeout, Duration killGrace) {
        this.process = process;
        this.logWriter = logWriter;
        this.shutdownTimeout = shutdownTimeout;
        this.killGrace = killGrace;
        this.console = process.outputWriter(StandardCharsets.UTF_8);
        // If the Gradle worker is terminated, do not leave an orphaned server behind.
        this.shutdownHook = new Thread(() -> destroyTree(process), "paper-it-shutdown-hook");
        Runtime.getRuntime().addShutdownHook(shutdownHook);
        readers.add(reader(process.getInputStream(), "stdout"));
        readers.add(reader(process.getErrorStream(), "stderr"));
        readers.forEach(Thread::start);
    }

    public static ServerProcess start(
            List<String> command, Path directory, Path logFile, Duration shutdownTimeout, Duration killGrace)
            throws IOException {
        Files.createDirectories(logFile.getParent());
        PrintWriter writer = new PrintWriter(Files.newBufferedWriter(logFile, StandardCharsets.UTF_8), true);
        try {
            Process process = new ProcessBuilder(command).directory(directory.toFile()).start();
            return new ServerProcess(process, writer, shutdownTimeout, killGrace);
        } catch (IOException ex) {
            writer.close();
            throw ex;
        }
    }

    private Thread reader(InputStream stream, String name) {
        Thread thread = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line = in.readLine(); line != null; line = in.readLine()) {
                    append(ANSI.matcher(line).replaceAll(""));
                }
            } catch (IOException ex) {
                append("[harness] " + name + " closed: " + ex.getMessage());
            } finally {
                synchronized (lines) {
                    openStreams--;
                    lines.notifyAll();
                }
            }
        }, "paper-it-" + name);
        thread.setDaemon(true);
        return thread;
    }

    private void append(String line) {
        synchronized (lines) {
            lines.add(line);
            logWriter.println(line);
            lines.notifyAll();
        }
    }

    /** Snapshot of all output captured so far (stdout and stderr in arrival order). */
    public List<String> lines() {
        synchronized (lines) {
            return List.copyOf(lines);
        }
    }

    public boolean isAlive() {
        return process.isAlive();
    }

    /**
     * Blocks until a line at or after index {@code from} matches. Fails fast if the server's
     * output ends first, and never waits longer than {@code timeout}.
     */
    public String awaitLine(Pattern pattern, int from, Duration timeout, String what) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        synchronized (lines) {
            int next = from;
            while (true) {
                for (; next < lines.size(); next++) {
                    if (pattern.matcher(lines.get(next)).find()) {
                        return lines.get(next);
                    }
                }
                if (openStreams == 0) {
                    String code = process.waitFor(5, TimeUnit.SECONDS)
                            ? "exit code " + process.exitValue() : "output closed, process still alive";
                    throw new ServerFailure("Server terminated (" + code + ") while waiting for " + what, lines);
                }
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    throw new ServerFailure("Timed out after " + timeout.toMillis() + " ms waiting for " + what, lines);
                }
                TimeUnit.NANOSECONDS.timedWait(lines, remaining);
            }
        }
    }

    public void send(String command) throws IOException {
        console.write(command + "\n");
        console.flush();
    }

    /** Proves the server's main loop executes console commands, independent of log layout. */
    public void roundTrip(Duration timeout) throws IOException, InterruptedException {
        String nonce = "usmp-it-" + UUID.randomUUID();
        int from = lines().size();
        send("say " + nonce);
        awaitLine(Pattern.compile(Pattern.quote(nonce)), from, timeout, "the console round trip");
    }

    /** Sends {@code stop}, then escalates to SIGTERM and finally SIGKILL. */
    public Exit stop() throws InterruptedException {
        boolean forced = false;
        if (process.isAlive()) {
            try {
                send("stop");
            } catch (IOException ex) {
                append("[harness] could not send stop: " + ex.getMessage());
            }
            if (!process.waitFor(shutdownTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                append("[harness] shutdown timeout after " + shutdownTimeout.toMillis() + " ms, forcing");
                forced = true;
                process.destroy();
                if (!process.waitFor(killGrace.toMillis(), TimeUnit.MILLISECONDS)) {
                    destroyTree(process);
                    process.waitFor(killGrace.toMillis(), TimeUnit.MILLISECONDS);
                }
            }
        }
        joinReaders();
        if (process.isAlive()) {
            throw new ServerFailure("Server process " + process.pid() + " survived a forced kill", lines());
        }
        append("[harness] server exit code " + process.exitValue());
        return new Exit(process.exitValue(), forced);
    }

    private void joinReaders() throws InterruptedException {
        for (Thread thread : readers) {
            thread.join(killGrace.toMillis());
        }
    }

    private static void destroyTree(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        boolean interrupted = false;
        try {
            if (process.isAlive()) {
                stop();
            } else {
                joinReaders();
            }
        } catch (InterruptedException ex) {
            interrupted = true;
        } finally {
            if (process.isAlive()) {
                destroyTree(process);
            }
            synchronized (lines) {
                logWriter.close();
            }
            try {
                Runtime.getRuntime().removeShutdownHook(shutdownHook);
            } catch (IllegalStateException ignored) {
                // JVM is already shutting down; the hook will run.
            }
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
