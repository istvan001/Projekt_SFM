package com.example.backend.service;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.backend.service.*;
import com.example.backend.model.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceRegisterTest extends TesztAdatbazis {
    final AuthService s=new AuthService();
    @Test void regisztracioEsBelepes() throws Exception {
        s.register(" Uj "," UJ@example.com ","Teszt1234");
        var r=s.login("uj@example.com","Teszt1234"); assertFalse(r.admin()); assertTrue(r.userId()>1);
        assertThrows(java.sql.SQLException.class,()->s.register("Mas","uj@example.com","Teszt1234"));
    }
    @Test void hibasAdatok() {
        assertThrows(IllegalArgumentException.class,()->s.register("","a@b.hu","Teszt1234"));
        assertThrows(IllegalArgumentException.class,()->s.register("A","rossz","Teszt1234"));
        assertThrows(IllegalArgumentException.class,()->s.register("A","a@b.hu","abc"));
    }
}