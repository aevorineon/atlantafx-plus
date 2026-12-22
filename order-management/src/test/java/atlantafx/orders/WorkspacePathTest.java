package atlantafx.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorkspacePathTest {
    @TempDir Path home;

    @Test void reusesLegacyDataWithoutMovingIt() throws Exception {
        Path legacy = home.resolve(".atlantafx-puls/orders/workspace.dat");
        Path current = home.resolve(".atlantafx-plus/orders/workspace.dat");
        assertEquals(current, OrderManagementApp.workspacePath(home, null));
        Files.createDirectories(legacy.getParent());
        Files.writeString(legacy, "legacy");
        assertEquals(legacy, OrderManagementApp.workspacePath(home, null));
        assertEquals("legacy", Files.readString(legacy));
        Files.createDirectories(current.getParent());
        Files.writeString(current, "new");
        assertEquals(current, OrderManagementApp.workspacePath(home, null));
        assertEquals(legacy, OrderManagementApp.workspacePath(home, legacy.toString()));
    }
}
