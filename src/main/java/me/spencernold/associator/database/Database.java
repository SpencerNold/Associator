package me.spencernold.associator.database;

import me.spencernold.associator.association.Identifier;
import me.spencernold.associator.association.Target;

import java.io.Closeable;
import java.sql.*;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class Database<T> implements Closeable {

    private final Identifier<T> sid;
    private final Tag<?>[] targets;
    private Connection connection;

    public Database(String url, Target<T> target) throws DatabaseException {
        this.sid = target.getId();
        this.targets = target.getTargets();
        this.ensureDatabaseInitialized(url);
    }

    private void ensureDatabaseInitialized(String url) throws DatabaseException {
        checkTagNames();
        try {
            connection = DriverManager.getConnection(url);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
        validateConnection();
        createMainTable();
        for (Tag<?> tag : targets)
            createSubTable(tag);
    }

    private void checkTagNames() {
        Set<String> seen = new HashSet<>();
        seen.add("associator_" + sid.getTag().getName());
        for (Tag<?> tag : targets) {
            String name = tag.getName();
            if (seen.contains(name))
                throw new IllegalArgumentException("Duplicate tag found '" + name + "'");
            seen.add(name);
        }
    }

    private void createMainTable() throws DatabaseException {
        Tag<?> tag = sid.getTag();
        String query = """
                CREATE TABLE IF NOT EXISTS associator_%s (
                    id %s PRIMARY KEY
                )
                """;
        query = String.format(query, tag.getName(), tag.getType());
        try (Statement statement = connection.createStatement()) {
            statement.execute(query);
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    private void createSubTable(Tag<?> tag) throws DatabaseException {
        Tag<?> sidTag = sid.getTag();
        String query = """
                CREATE TABLE IF NOT EXISTS %s (
                    id %s PRIMARY KEY,
                    sid %s NOT NULL,
                    FOREIGN KEY(sid) REFERENCES associator_%s(id)
                )
                """;
        query = String.format(query, tag.getName(), tag.getType(), sidTag.getType(), sidTag.getName());
        try (Statement statement = connection.createStatement()) {
            statement.execute(query);
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    private void validateConnection() throws DatabaseException {
        if (connection == null)
            throw new DatabaseException("Database connection not in a valid state");
    }

    public void identity(T id) throws DatabaseException {
        validateConnection();
        String query = """
                INSERT OR IGNORE INTO associator_%s (id) VALUES (?)
                """;
        query = String.format(query, sid.getTag().getName());
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setObject(1, sid.encode(id));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    public <V> void insert(Tag<V> tag, T id, V value) throws DatabaseException {
        validateConnection();
        String query = """
                INSERT OR REPLACE INTO %s (id, sid) VALUES (?, ?)
                """;
        query = String.format(query, tag.getName());
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setObject(1, value);
            statement.setObject(2, sid.encode(id));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    public <V> Optional<T> query(Tag<V> tag, V value) throws DatabaseException {
        validateConnection();
        String query = """
                SELECT sid FROM %s WHERE id = ?
                """;
        query = String.format(query, tag.getName());
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setObject(1, value);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next())
                    return Optional.empty();
                Object object = result.getObject("sid");
                T id = sid.decode(object);
                return Optional.of(id);
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public void close() {
        try {
            if (connection == null)
                return;
            connection.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
