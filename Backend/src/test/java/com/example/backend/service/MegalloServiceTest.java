package com.example.backend.service;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.backend.service.*;
import com.example.backend.model.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

class MegalloServiceTest extends TesztAdatbazis {
    final MegalloService s=new MegalloService();
    @Test void crud() throws Exception {
        var m=s.jaratMegalloi(1).getFirst(); assertEquals("B",m.getAllomasNev());
        assertTrue(s.modositas(m.getId(),1,2,1,"09:01","09:03"));
        assertTrue(s.torles(1,m.getId())); assertFalse(s.torles(1,m.getId()));
        s.hozzaadas(1,2,1,"09:00","09:02"); assertEquals(1,s.jaratMegalloi(1).size());
    }
    @Test void hibasAdatok() {
        assertThrows(IllegalArgumentException.class,()->s.hozzaadas(0,2,1,"09:00","09:02"));
        assertThrows(IllegalArgumentException.class,()->s.hozzaadas(1,2,0,"09:00","09:02"));
        assertThrows(IllegalArgumentException.class,()->s.hozzaadas(1,2,1,"x","09:02"));
    }
}