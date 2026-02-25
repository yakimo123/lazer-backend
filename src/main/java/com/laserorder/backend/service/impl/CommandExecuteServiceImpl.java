package com.laserorder.backend.service.impl;

import com.laserorder.backend.service.CommandExecuteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
class CommandExecuteServiceImpl implements CommandExecuteService {

    private static final boolean IS_WINDOWS =
        System.getProperty("os.name", "").toLowerCase().contains("windows");

    @Override
    public boolean executeCommand(String[] command, File workingDir, int timeoutSeconds) {
        // On Windows, ProcessBuilder cannot resolve executables from PATH directly.
        // Wrapping with "cmd /c" delegates resolution to the Windows shell.
        String[] actualCommand = IS_WINDOWS ? buildWindowsCommand(command) : command;

        log.info("Executing command: {}", String.join(" ", actualCommand));
        ProcessBuilder pb = new ProcessBuilder(actualCommand);
        if (workingDir != null) {
            pb.directory(workingDir);
        }

        try {
            Process process = pb.start();
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                log.warn("Command timed out after {} seconds. Destroying process...", timeoutSeconds);
                process.destroyForcibly();
                return false;
            }
            int exitCode = process.exitValue();
            if (exitCode != 0) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                    String errorMsg = reader.lines().collect(Collectors.joining("\n"));
                    log.error("Command exited with code {}. Error: {}", exitCode, errorMsg);
                }
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("Failed to execute command: {}", e.getMessage(), e);
            return false;
        }
    }

    /** Prepends "cmd" "/c" so Windows shell resolves the executable from PATH. */
    private String[] buildWindowsCommand(String[] command) {
        String[] wrapped = new String[command.length + 2];
        wrapped[0] = "cmd";
        wrapped[1] = "/c";
        System.arraycopy(command, 0, wrapped, 2, command.length);
        return wrapped;
    }
}
