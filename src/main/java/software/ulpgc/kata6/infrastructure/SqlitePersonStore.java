package software.ulpgc.kata6.infrastructure;

import software.ulpgc.kata6.architecture.Person;
import software.ulpgc.kata6.architecture.PersonStore;

import java.io.File;
import java.io.IOException;
import java.net.ConnectException;
import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlitePersonStore implements PersonStore {
    private static final String INIT_SQL = """
            CREATE TABLE IF NOT EXISTS people (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                birthday INTEGER NOT NULL
            )
            """;

    private static final String UPSERT_SQL = """
            INSERT INTO people (id, name, birthday)
            VALUES (?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                name = excluded.name,
                birthday = excluded.birthday
            """;

    private final Connection connection;

    public static PersonStore createWith(File file) throws SQLException {
        return new SqlitePersonStore(file);

    }

    private SqlitePersonStore(File file) throws SQLException {
        this.connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        this.connection.setAutoCommit(true);
        initTables();
    }

    private void initTables() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(INIT_SQL);

        }

    }


    @Override
    public Optional<Person> load(int id) {
        String query = "SELECT id,  name, birthday FROM people WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)){
            statement.setInt(1, id);
            try (ResultSet cursor = statement.executeQuery()){
                return cursor.next() ? Optional.of(personFrom(cursor)) : Optional.empty();

            }

        } catch (SQLException e) {
            throw new RuntimeException("SQLite error loading person with id " + id, e);
        }
    }

    @Override
    public List<Person> loadAll() {
        String query = "SELECT id, name, birthday FROM people";
        try (Statement statement = connection.createStatement();
            ResultSet cursor = statement.executeQuery(query)){
            List<Person> people = new ArrayList<>();
            while (cursor.next()) {
                people.add(personFrom(cursor));
            }
            return people;
        } catch (SQLException e) {
            throw new RuntimeException("SQLite error loading all people", e);
        }
    }

    @Override
    public void add(Person person) {
        add(List.of(person));
    }

    @Override
    public void add(List<Person> people) {
        if (people.isEmpty()) return;
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(UPSERT_SQL)){
                for (Person person : people) {
                    bind(statement, person);
                    statement.addBatch();
                }
                statement.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            rollback();
            throw new RuntimeException("SQLite error inserting people batch", e);
        } finally {
            resetAutoCommit();
        }
    }

    private void bind(PreparedStatement statement, Person person) throws SQLException {
        statement.setInt(1, person.id());
        statement.setString(2, person.name());
        statement.setLong(3, person.birthday().getEpochSecond());

    }

    private Person personFrom(ResultSet cursor) throws SQLException {
        return new Person(
                cursor.getInt("id"),
                cursor.getString("name"),
                Instant.ofEpochSecond(cursor.getLong("birthday"))
        );

    }

    private void rollback() {
        try {
            connection.rollback();

        } catch (SQLException e) {
            throw new RuntimeException("SQLite rollback failed", e);
        }
    }


    private void resetAutoCommit() {
        try {
            connection.setAutoCommit(true);
        }        catch (SQLException e) {
            throw new RuntimeException("SQLite resetAutoCommit failed", e);
        }
    }

    @Override
    public void close() throws IOException {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQLite error closing connection", e);
        }
    }


}

