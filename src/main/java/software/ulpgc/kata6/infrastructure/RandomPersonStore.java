package software.ulpgc.kata6.infrastructure;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import software.ulpgc.kata6.architecture.Person;
import software.ulpgc.kata6.architecture.PersonStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class RandomPersonStore implements PersonStore {
    private static final String API_URL = "https://randomuser.me/apì/";
    private static final int DEFAULT_BATCH_SIZE = 10;

    private final HttpClient client;
    private final Gson gson;
    private final AtomicInteger idSequence;

    public RandomPersonStore(int nextId) {
        this.client = HttpClient.newHttpClient();
        this.gson = new Gson();
        this.idSequence = new AtomicInteger(nextId);
    }


    @Override
    public Optional<Person> load(int id) {
        try {
            String json = fetchFromApi(API_URL);
            JsonArray results = parseResults(json);
            return results.isEmpty()
                    ? Optional.empty()
                    : Optional.of(toPerson(results.get(0).getAsJsonObject(), id));
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Error fetching random person from API", e);
        }
    }

    @Override
    public List<Person> loadAll() {
        return loadAll(DEFAULT_BATCH_SIZE);
    }


    public List<Person> loadAll(int count) {
        try {
            String json = fetchFromApi(API_URL + "?results=" + count);
            JsonArray results = parseResults(json);
            return results.asList().stream()
                    .map(JsonElement::getAsJsonObject)
                    .map(obj -> toPerson(obj, idSequence.getAndIncrement()))
                    .toList();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Error fetching random people batch from API", e);
        }
    }

    private String fetchFromApi(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private JsonArray parseResults(String json) {
        return gson.fromJson(json, JsonObject.class).get("results").getAsJsonArray();
    }

    private Person toPerson(JsonObject json, int id) {
        JsonObject nameObj = json.getAsJsonObject("name");
        String fullName = nameObj.get("first").getAsString() + " " + nameObj.get("last").getAsString();
        String dobString = json.getAsJsonObject("dob").get("date").getAsString();
        Instant birthday = Instant.parse(dobString);
        return new Person(id, fullName, birthday);
    }

    @Override
    public void add(Person person) {
        throw new UnsupportedOperationException("RandomPersonStore is read-only");


    }

    @Override
    public void add(List<Person> people) {
        throw new UnsupportedOperationException("RandomPersonStore is read-only");
    }

    @Override
    public void close() {

    }



}











































