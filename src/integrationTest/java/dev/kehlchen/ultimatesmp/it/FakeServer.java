package dev.kehlchen.ultimatesmp.it;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Stand-in process for testing the harness itself. It is NOT a model of Paper's behaviour. */
public final class FakeServer {
    private FakeServer() {
    }

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        System.out.println("booting");
        System.err.println("diagnostic on stderr");
        if (mode.equals("crash")) {
            System.out.println("java.lang.IllegalStateException: boom");
            System.exit(3);
        }
        if (mode.equals("hang-startup")) {
            Thread.sleep(Long.MAX_VALUE);
        }
        if (mode.equals("ignore-stop")) {
            // Also ignore SIGTERM, so only a forced kill can end this process.
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    Thread.sleep(Long.MAX_VALUE);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        System.out.println("\u001B[32mDone (0.1s)! For help, type \"help\"\u001B[0m");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        for (String line = in.readLine(); line != null; line = in.readLine()) {
            if (line.startsWith("say ")) {
                System.out.println("[Server] " + line.substring(4));
            } else if (line.equals("stop") && !mode.equals("ignore-stop")) {
                System.out.println("Stopping server");
                return;
            }
        }
        if (mode.equals("ignore-stop")) {
            Thread.sleep(Long.MAX_VALUE);
        }
    }
}
