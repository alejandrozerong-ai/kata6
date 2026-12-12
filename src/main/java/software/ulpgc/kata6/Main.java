package software.ulpgc.kata6;

import software.ulpgc.kata6.architecture.Person;
import software.ulpgc.kata6.architecture.PersonStore;
import software.ulpgc.kata6.infrastructure.InMemoryPersonStore;
import software.ulpgc.kata6.infrastructure.MySqlPersonStore;
import software.ulpgc.kata6.infrastructure.RandomPersonStore;
import software.ulpgc.kata6.infrastructure.SqlitePersonStore;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        File sqliteFile = new File("db/sqlite/people.db");

        System.out.println("=== 1. PERSISTENCE AND QUERY IN SQLITE ===");
        try (PersonStore source = new InMemoryPersonStore();
            PersonStore sqliteStore = SqlitePersonStore.createWith(sqliteFile)) {

            List<Person> fetched = source.loadAll();
            sqliteStore.add(fetched);

            System.out.println("Total records in SQLite: " + sqliteStore.loadAll().size());
            sqliteStore.loadAll().forEach(System.out::println);

            System.out.println("\n=== 2. PARAMETERIZED QUERY BY ID (id=1) ===");
            sqliteStore.load(1).ifPresentOrElse(
                    p -> System.out.println("Found: " + p),
                    () -> System.out.println("Record with id=1 not found")

            );

        } catch (SQLException | IOException e)  {
            System.err.println("[SQLite ERROR]: " + e.getMessage());
        }

        System.out.println("\n=== 3. CONTROLLED FAILURE TEST (NON-EXISTENT PATH) ===");
        File invalidFile = new File("non_existent_folder/people.db");
        try (PersonStore brokenStore = SqlitePersonStore.createWith(invalidFile)){
            brokenStore.loadAll();

        } catch (SQLException | IOException e) {
            System.out.println("Connection failure caught properly -> " + e.getMessage());
        }

        System.out.println("\n=== 4. ADAPTER SWAP TO MYSQL (DOCKER) ===");
        try (PersonStore source = new InMemoryPersonStore();
            PersonStore mysqlStore = new MySqlPersonStore("//localhost:3306/people", "user", "1234")){
            mysqlStore.add(source.loadAll());
            System.out.println("Total records in MySQL: " + mysqlStore.loadAll().size());

        } catch (SQLException | IOException e) {
            System.out.println("MySQL unavailable or controlled failure -> " + e.getMessage());
        }
    }
}
