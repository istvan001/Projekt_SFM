package com.example.backend.controller;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.backend.service.*;
import com.example.backend.model.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

import com.example.backend.controller.*;

class AuthControllerTest {
 @Test void apiMuveletek() throws Exception {
 var s=mock(AuthService.class); var c=new AuthController(s); var r=new AuthService.LoginResult(1,false,"token"); when(s.login("A","B")).thenReturn(r); assertEquals(r,c.login(new AuthController.LoginRequest("A","B"))); c.logout("Bearer token"); verify(s).logout("Bearer token"); doThrow(new IllegalArgumentException()).when(s).register("A","x","B"); assertEquals(400,assertThrows(ResponseStatusException.class,()->c.register(new AuthController.RegisterRequest("A","x","B"))).getStatusCode().value());
 }
}