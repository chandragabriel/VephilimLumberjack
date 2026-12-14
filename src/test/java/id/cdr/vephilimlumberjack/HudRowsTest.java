package id.cdr.vephilimlumberjack;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class HudRowsTest {
    @Test void spaceContract(){
        assertEquals((char)0xE300,HudRows.advance(-128));
        assertEquals((char)0xE400,HudRows.advance(128));
        assertThrows(IllegalArgumentException.class,()->HudRows.advance(129));
    }
    @Test void textGlyphs(){
        assertEquals(""+(char)(0xE400+'A')+HudRows.advance(4)+(char)(0xE400+'1'),HudRows.text("A 1"));
        assertEquals(16,HudRows.textWidth("A 1"));
    }
    @Test void processingResetsToBarStartAndCenters(){
        for(var stage:TimingEngine.Stage.values())for(int p=0;p<=100;p++){
            String row=HudRows.processing(stage,p);
            assertTrue(row.startsWith(HudLayout.processing(p)+HudRows.advance(-128)));
        }
    }
    @Test void lowerRowRejectsOverflow(){
        assertThrows(IllegalArgumentException.class,()->HudRows.center("bar","row",129));
    }
    @Test void centeredRowHasFixedWidth(){
        assertEquals("bar"+HudRows.advance(-128)+HudRows.advance(61)+"X"+HudRows.advance(61),HudRows.center("bar","X",6));
    }
}
