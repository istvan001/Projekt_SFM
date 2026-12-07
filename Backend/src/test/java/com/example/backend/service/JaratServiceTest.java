package com.example.backend.service;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.backend.service.*;
import com.example.backend.model.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

class JaratServiceTest extends TesztAdatbazis {
    final JaratService s=new JaratService();
    @Test void szakaszKereses() throws Exception {
        var t=s.jaratKeresese(2,3).getFirst();
        assertEquals(1000,t.szakaszAr()); assertEquals("09:02",t.indulasIdo());
        assertEquals(2000,s.jaratKeresese(1,3).getFirst().szakaszAr());
        assertTrue(s.jaratKeresese(3,1).isEmpty());
        assertEquals(2,s.indulasiAllomasok().size()); assertEquals(2,s.celallomasok(1).size());
    }
    @Test void crud() throws Exception {
        s.hozzaadas(3,1,"11:00","12:00",500);
        var j=s.osszesJarat().stream().filter(x->x.getIndulasId()==3).findFirst().orElseThrow();
        assertTrue(s.modositas(j.getId(),3,1,"11:00","12:30",600));
        assertTrue(s.torles(j.getId())); assertFalse(s.torles(j.getId()));
    }
    @Test void hibasAdatok() {
        assertThrows(IllegalArgumentException.class,()->s.jaratKeresese(0,1));
        assertThrows(IllegalArgumentException.class,()->s.jaratKeresese(1,1));
        assertThrows(IllegalArgumentException.class,()->s.celallomasok(0));
        assertThrows(IllegalArgumentException.class,()->s.hozzaadas(1,3,"rossz","10:00",100));
        assertThrows(IllegalArgumentException.class,()->s.hozzaadas(1,3,"08:00","10:00",0));
    }
}