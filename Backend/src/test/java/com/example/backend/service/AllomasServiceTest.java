package com.example.backend.service;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.backend.service.*;
import com.example.backend.model.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

class AllomasServiceTest extends TesztAdatbazis {
    final AllomasService s = new AllomasService();
    @Test void crud() throws Exception {
        assertEquals(3,s.osszesAllomas().size());
        s.hozzaadas(" D "," D ",null);
        var a=s.osszesAllomas().stream().filter(x->x.getNev().equals("D")).findFirst().orElseThrow();
        assertTrue(s.modositas(a.getId(),"E","E","Teszt"));
        assertTrue(s.torles(a.getId())); assertFalse(s.torles(a.getId()));
        assertFalse(s.modositas(999,"E","E",null));
    }
    @Test void hibasAdatok() {
        assertThrows(IllegalArgumentException.class,()->s.hozzaadas(null,"A",null));
        assertThrows(IllegalArgumentException.class,()->s.hozzaadas("A"," ",null));
    }
}