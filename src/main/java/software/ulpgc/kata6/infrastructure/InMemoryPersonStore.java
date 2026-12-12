package software.ulpgc.kata6.infrastructure;

import software.ulpgc.kata6.architecture.Person;
import software.ulpgc.kata6.architecture.PersonStore;

import java.time.Instant;
import java.util.*;

public class InMemoryPersonStore implements PersonStore {
    private final Map<Integer, Person> store = new LinkedHashMap<>();

    public InMemoryPersonStore() {
        add(List.of(
                new Person(1, "Ana Torres", Instant.parse("1995-03-12T10:00:00Z")),
                new Person(2, "Carlos Mendoza", Instant.parse("1988-07-24T15:30:00Z")),
                new Person(3, "Lucia Navarro", Instant.parse("2001-11-05T08:15:00Z")),
                new Person(4, "Javier Morales", Instant.parse("1992-01-19T18:45:00Z")),
                new Person(5, "Elena Santana", Instant.parse("1999-09-30T12:00:00Z"))
        ));
    }

    @Override
    public Optional<Person> load(int id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Person> loadAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void add(Person person) {
        store.put(person.id(), person);
    }

    @Override
    public void add(List<Person> people) {
        people.forEach(this::add);
    }

    @Override
    public void close() {
    }
}