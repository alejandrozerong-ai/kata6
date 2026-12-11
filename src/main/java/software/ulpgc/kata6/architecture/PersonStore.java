package software.ulpgc.kata6.architecture;

import java.util.List;
import java.util.Optional;

public interface PersonStore extends Cloneable {
    Optional<Person> load(int id);
    List<Person> loadAll();
    void add(Person person);
    void add(List<Person> people);

}
