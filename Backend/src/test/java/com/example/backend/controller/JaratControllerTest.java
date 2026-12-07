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

class JaratControllerTest {
 @Test void apiMuveletek() throws Exception {
 var s=mock(JaratService.class); var a=mock(AuthService.class); var c=new JaratController(s,a); when(s.jaratKeresese(1,2)).thenReturn(List.of()); assertTrue(c.jaratKeresese(1,2).isEmpty()); when(s.jaratKeresese(0,2)).thenThrow(new IllegalArgumentException()); assertEquals(400,assertThrows(ResponseStatusException.class,()->c.jaratKeresese(0,2)).getStatusCode().value()); assertThrows(ResponseStatusException.class,()->c.torles("token",99));
 }
}