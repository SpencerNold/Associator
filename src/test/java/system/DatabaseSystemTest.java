package system;

import me.spencernold.associator.association.Identifier;
import me.spencernold.associator.association.Target;
import me.spencernold.associator.database.Database;
import me.spencernold.associator.database.DatabaseException;
import me.spencernold.associator.database.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.*;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseSystemTest {

    private static final Tag<String> USERNAME_TAG = new Tag<>("username", Tag.Type.TEXT);
    private static final Tag<String> IP_TAG = new Tag<>("ip", Tag.Type.TEXT);

    @TempDir
    Path tempDir;

    private String getDatabaseURL() {
        return "jdbc:sqlite:" + tempDir.resolve("test.db");
    }

    @Test
    void createsMainAndSubTables() throws Exception {
        String url = getDatabaseURL();
        Database<Integer> db = new Database<>(url, getUserTarget());
        db.close();
        try (Connection conn = DriverManager.getConnection(url)) {
            assertTrue(tableExists(conn, "associator_identity"));
            assertTrue(tableExists(conn, "username"));
            assertTrue(tableExists(conn, "ip"));
        }
    }

    @Test
    void identityInsertsStrongId() throws Exception {
        String url = getDatabaseURL();
        try (Database<Integer> db = new Database<>(url, getUserTarget())) {
            db.identity(123);
        }
        try (Connection connection = DriverManager.getConnection(url)) {
            try (PreparedStatement statement = connection.prepareStatement("SELECT id FROM associator_identity WHERE id = ?")) {
                statement.setInt(1, 123);
                try (ResultSet rs = statement.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals(123, rs.getInt("id"));
                }
            }
        }
    }

    @Test
    void identityIgnoresDuplicates() throws Exception {
        try (Database<Integer> db = new Database<>(getDatabaseURL(), getUserTarget())) {
            assertDoesNotThrow(() -> db.identity(123));
            assertDoesNotThrow(() -> db.identity(123));
        }
    }

    @Test
    void insertAndQueryUsername() throws Exception {
        try (Database<Integer> db = new Database<>(getDatabaseURL(), getUserTarget())) {
            db.identity(123);
            db.insert(USERNAME_TAG, 123, "Skywalker");
            Optional<Integer> result = db.query(USERNAME_TAG, "Skywalker");
            assertTrue(result.isPresent());
            assertEquals(123, result.get());
        }
    }

    @Test
    void queryReturnsEmptyWhenValueDoesNotExist() throws Exception {
        try (Database<Integer> db = new Database<>(getDatabaseURL(), getUserTarget())) {
            Optional<Integer> result = db.query(USERNAME_TAG, "Nobody");
            assertTrue(result.isEmpty());
        }
    }

    @Test
    void insertOrReplaceReassignsIdentifier() throws Exception {
        try (Database<Integer> db = new Database<>(getDatabaseURL(), getUserTarget())) {
            db.identity(1);
            db.identity(2);

            db.insert(USERNAME_TAG, 1, "Kenobi");
            assertEquals(Optional.of(1), db.query(USERNAME_TAG, "Kenobi"));

            db.insert(USERNAME_TAG, 2, "Kenobi");
            assertEquals(Optional.of(2), db.query(USERNAME_TAG, "Kenobi"));
        }
    }

    @Test
    void insertFailsIfIdentityDoesNotExist() throws Exception {
        try (Database<Integer> db = new Database<>(getDatabaseURL(), getUserTarget())) {
            assertThrows(DatabaseException.class, () -> {
                db.insert(USERNAME_TAG, 999, "Skywalker");
            });
        }
    }

    @Test
    void supportsMultipleTargetTables() throws Exception {
        try (Database<Integer> db = new Database<>(getDatabaseURL(), getUserTarget())) {
            db.identity(42);

            db.insert(USERNAME_TAG, 42, "Skywalker");
            db.insert(IP_TAG, 42, "127.0.0.1");

            assertEquals(Optional.of(42), db.query(USERNAME_TAG, "Skywalker"));
            assertEquals(Optional.of(42), db.query(IP_TAG, "127.0.0.1"));
        }
    }

    @Test
    void duplicateTargetTagsThrowException() {
        Target<Integer> target = new Target<>(getUserId(), new Tag<?>[]{USERNAME_TAG, USERNAME_TAG});
        assertThrows(IllegalArgumentException.class, () -> {
            Database<Integer> db = new Database<>(getDatabaseURL(), target);
            db.close();
        });
    }

    @Test
    void targetCannotCollideWithMainTableName() {
        Tag<String> badTag = new Tag<>("associator_identity", Tag.Type.TEXT);
        Target<Integer> target = new Target<>(getUserId(), new Tag<?>[]{badTag});
        assertThrows(IllegalArgumentException.class, () -> {
            Database<Integer> db = new Database<>(getDatabaseURL(), target);
            db.close();
        });
    }

    private static boolean tableExists(Connection conn, String tableName) throws SQLException {
        String sql = """
                SELECT name
                FROM sqlite_master
                WHERE type = 'table'
                AND name = ?
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, tableName);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Target<Integer> getUserTarget() {
        return new Target<>(getUserId(), USERNAME_TAG, IP_TAG);
    }

    private static Identifier<Integer> getUserId() {
        return new Identifier<>(new Tag<>("identity", Tag.Type.INTEGER)) {
            @Override
            public Integer decode(Object object) {
                return ((Number) object).intValue();
            }

            @Override
            public Object encode(Integer value) {
                return value;
            }
        };
    }
}