package de.newtox.warpcompass;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;

final class BrokenFile {

    private BrokenFile() {
    }

    /**
     * Copies a file that can't be read, e.g. after a typo, to a .broken file next to it.
     * The plugin starts empty then, and the next save would overwrite everything in it.
     */
    static void keep(File file, Logger log, Exception reason) {
        Path copy = file.toPath().resolveSibling(file.getName() + ".broken");
        log.severe("Could not read " + file.getName() + ": " + reason.getMessage());
        try {
            Files.copy(file.toPath(), copy, StandardCopyOption.REPLACE_EXISTING);
            log.severe("Its content is kept in " + copy.getFileName() + ". Fix it there, stop the server and rename it back.");
        } catch (IOException e) {
            log.severe("Could not copy it to " + copy.getFileName() + ": " + e.getMessage());
        }
    }
}
