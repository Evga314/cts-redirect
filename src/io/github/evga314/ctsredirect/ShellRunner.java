package io.github.evga314.ctsredirect;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

public final class ShellRunner {
    public static String run(String cmd, boolean useRoot) {
        if (cmd == null || cmd.trim().isEmpty()) return "Empty command";
        Process p = null;
        try {
            ProcessBuilder pb = useRoot
                ? new ProcessBuilder("su", "-c", cmd)
                : new ProcessBuilder("sh", "-c", cmd);
            pb.redirectErrorStream(true);
            p = pb.start();

            final Process proc = p;
            final StringBuilder out = new StringBuilder();
            Thread reader = new Thread(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        if (out.length() < 400) {
                            if (out.length() > 0) out.append('\n');
                            out.append(line);
                        }
                    }
                } catch (Throwable ignored) {
                }
            });
            reader.start();

            if (!p.waitFor(15, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return "Timeout (15s)";
            }
            reader.join(1000);
            int code = p.exitValue();
            return "Exit: " + code + (out.length() > 0 ? "\n" + out : "");
        } catch (Throwable t) {
            if (p != null) p.destroyForcibly();
            return "Error: " + t.getMessage();
        }
    }
}
