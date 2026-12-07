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

class MegalloControllerTest {
 @Test void apiMuveletek() throws Exception {
 var s=mock(MegalloService.class); var a=mock(AuthService.class); var c=new MegalloController(s,a); c.hozzaadas("token",1,new MegalloController.MegalloRequest(2,1,"09:00","09:02")); verify(s).hozzaadas(1,2,1,"09:00","09:02"); verify(a).adminEllenorzes("token"); assertThrows(ResponseStatusException.class,()->c.torles("token",1,99));
 }
}