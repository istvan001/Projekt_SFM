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

class AllomasControllerTest {
 @Test void apiMuveletek() throws Exception {
 var s=mock(AllomasService.class); var a=mock(AuthService.class); var c=new AllomasController(s,a); var r=new AllomasController.AllomasRequest("A","A",null); c.hozzaadas("token",r); verify(a).adminEllenorzes("token"); verify(s).hozzaadas("A","A",null); assertThrows(ResponseStatusException.class,()->c.torles("token",99));
 }
}