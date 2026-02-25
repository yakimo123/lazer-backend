package com.laserorder.backend.service;

import java.io.File;

public interface CommandExecuteService {
    boolean executeCommand(String[] command, File workingDir, int timeoutSeconds);
}
