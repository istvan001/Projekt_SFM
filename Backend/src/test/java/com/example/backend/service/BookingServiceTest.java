package com.example.backend.service;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.backend.service.*;
import com.example.backend.model.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

class BookingServiceTest extends TesztAdatbazis {
    final BookingService s=new BookingService(new JaratService());
    final String datum=LocalDate.now().plusDays(2).toString();
    @Test void foglalasLemondasTorles() throws Exception {
        var b=s.foglalasLetrehozasa(1,1,2,3,1,2,datum,"DIAK","NEM_IC",2);
        assertEquals(1000,b.getVegosszeg()); assertEquals("B",b.getIndulas());
        assertEquals(1,s.sajatFoglalasok(1).size()); assertTrue(s.sajatFoglalasok(999).isEmpty());
        assertFalse(s.lemondas(b.getId(),999)); assertFalse(s.torles(b.getId(),1));
        assertTrue(s.lemondas(b.getId(),1)); assertFalse(s.lemondas(b.getId(),1));
        assertTrue(s.torles(b.getId(),1)); assertTrue(s.sajatFoglalasok(1).isEmpty());
    }
    @Test void intercityHelyfoglalas() throws Exception {
        try(var c=kapcsolat();var st=c.createStatement()){st.execute("UPDATE jaratok SET vonat_megnevezes='InterCity' WHERE id=1");}
        var b=s.foglalasLetrehozasa(1,1,1,3,0,2,datum,"TELJES_ARU","PREMIUM",2);
        assertEquals(8000,b.getVegosszeg()); assertEquals(2,b.getHelyek().size());
        assertTrue(s.lemondas(b.getId(),1));
    }
    @Test void hibasFoglalas() {
        assertThrows(IllegalArgumentException.class,()->s.foglalasLetrehozasa(0,1,1,3,0,2,datum,"TELJES_ARU",null,1));
        assertThrows(IllegalArgumentException.class,()->s.foglalasLetrehozasa(1,1,1,3,0,2,datum,"TELJES_ARU",null,7));
        assertThrows(IllegalArgumentException.class,()->s.foglalasLetrehozasa(1,1,1,3,0,2,"2000-01-01","TELJES_ARU",null,1));
        assertThrows(IllegalArgumentException.class,()->s.foglalasLetrehozasa(1,1,1,3,0,2,datum,"X",null,1));
    }
}