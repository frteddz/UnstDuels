package net.unstpvp.duels.kit;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface KitRepository {
    CompletableFuture<List<Kit>> findAll();

    CompletableFuture<Optional<Kit>> find(String name);

    CompletableFuture<Void> save(Kit kit);

    CompletableFuture<Void> delete(String name);
}
