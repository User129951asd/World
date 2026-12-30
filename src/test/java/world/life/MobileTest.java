package world.life;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MobileTest {
    @Test void newCharacterAndUpgrade(){
        LifeState s=new LifeState();s.configure("Аня","female",22,1);
        Mobile m=s.mobile;assertEquals(0,m.installed);
        m.toggle(0);m.toggle(1);m.toggle(2);m.toggle(3);
        assertFalse(m.has(3));assertEquals(460,Mobile.used(m.installed));
        m.expand(s);m.expand(s);assertEquals(4680,s.balance());
        m.toggle(3);assertTrue(m.has(3));m.reviews[3]="Хорошо";
        m.toggle(3);assertEquals("Хорошо",m.reviews[3]);
    }
    @Test void legacyAndInvalidIndex(){
        Mobile m=new Mobile();assertTrue(m.has(5));assertTrue(m.capacity()>=Mobile.used(m.installed));
        m.toggle(-1);m.toggle(6);assertEquals(63,m.installed);
    }
}
