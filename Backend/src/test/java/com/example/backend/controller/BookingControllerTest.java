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

class BookingControllerTest {
 @Test void apiMuveletek() throws Exception {
 var s=mock(BookingService.class); var a=mock(AuthService.class); var c=new BookingController(s,a); when(a.felhasznaloIdLekerdezese("token")).thenReturn(1); when(s.sajatFoglalasok(1)).thenReturn(List.of()); assertTrue(c.sajatFoglalasok("token").isEmpty()); assertThrows(ResponseStatusException.class,()->c.lemondas("token",99)); assertThrows(ResponseStatusException.class,()->c.torles("token",99));
 }
}