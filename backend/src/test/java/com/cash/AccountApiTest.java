package com.cash;

import com.cash.controller.AccountController;
import com.cash.exception.GlobalExceptionHandler;
import com.cash.interceptor.AuthInterceptor;
import com.cash.service.AuthService;
import com.cash.service.CashService;
import com.cash.store.DataStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountApiTest {

    @TempDir
    Path directory;

    private MockMvc mvc;
    private String authorization;

    @BeforeEach
    void setUp() throws Exception {
        DataStore store = new DataStore(directory.toString());
        store.init();
        AuthService authService = new AuthService(store, "", "");
        authorization = "Bearer " + authService.login("test").token();
        mvc = MockMvcBuilders.standaloneSetup(new AccountController(new CashService(store)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .addInterceptors(new AuthInterceptor(authService))
                .build();
    }

    @Test
    void malformedRequestBodyReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/accounts").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"type\":\"bank\",\"initDate\":\"invalid\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void outOfRangeStatusIsRejected() throws Exception {
        mvc.perform(put("/api/accounts/missing").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"type\":\"bank\",\"status\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.msg").value("status 账户状态只能为 0 或 1"));
    }
}
