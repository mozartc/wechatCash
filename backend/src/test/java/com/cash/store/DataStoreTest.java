package com.cash.store;

import com.cash.model.User;
import com.cash.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DataStoreTest {

    @TempDir
    Path directory;

    @Test
    void failedWriteDoesNotPublishTheNewUsers() throws Exception {
        DataStore store = new DataStore(directory.toString());
        store.init();
        User original = user("original");
        store.saveUsers(List.of(original));

        Path usersFile = directory.resolve("users.csv");
        Files.delete(usersFile);
        Files.createDirectory(usersFile);
        Files.createFile(usersFile.resolve("existing"));

        assertThatThrownBy(() -> store.saveUsers(List.of(user("new"))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(store.getUsers()).containsExactly(original);
        try (var files = Files.list(directory)) {
            assertThat(files).containsExactly(usersFile);
        }
    }

    @Test
    void savedUsersCanBeReloadedAfterReplacement() throws Exception {
        DataStore store = new DataStore(directory.toString());
        store.init();
        store.saveUsers(List.of(user("first")));
        store.saveUsers(List.of(user("second")));

        DataStore reloaded = new DataStore(directory.toString());
        reloaded.init();
        assertThat(reloaded.getUsers()).extracting(User::getId).containsExactly("second");
    }

    @Test
    void failedLoginKeepsThePreviouslyIssuedTokenValid() throws Exception {
        DataStore store = new DataStore(directory.toString());
        store.init();
        AuthService auth = new AuthService(store, "", "");
        String token = auth.login("first").token();

        Path usersFile = directory.resolve("users.csv");
        Files.delete(usersFile);
        Files.createDirectory(usersFile);
        Files.createFile(usersFile.resolve("existing"));

        assertThatThrownBy(() -> auth.login("retry")).isInstanceOf(IllegalStateException.class);
        assertThat(auth.byToken(token)).isNotNull();
    }

    private User user(String id) {
        return new User(id, id, "昵称,带逗号", null, null, LocalDateTime.now());
    }
}
