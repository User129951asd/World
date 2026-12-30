package world.life;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RigTest {
    @Test void migration(){
        LifeState s=new LifeState();s.computer=true;s.migrateComputer();
        assertEquals(10,s.rig.power());assertEquals(5000,s.balance());
        s.rig.buy(s,4,0);s.migrateComputer();
        assertEquals(1,s.rig.slots[1]);
        s.rig.buy(s,3,0);s.rig.buy(s,4,0);assertEquals(800,s.balance());
    }
    @Test void constraints(){
        LifeState s=new LifeState();s.cash=100000;
        Rig r=s.rig;r.starter();r.buy(s,2,0);
        assertTrue(r.fault().contains("Сокет"));
        r.buy(s,5,0);assertTrue(r.fault().contains("DDR"));
        r.buy(s,8,0);assertTrue(r.fault().contains("кулер"));
        r.buy(s,22,0);r.buy(s,11,0);assertTrue(r.fault().contains("корпус"));
        r.buy(s,19,0);assertTrue(r.fault().contains("БП"));
        r.buy(s,13,0);assertEquals("",r.fault());
    }
    @Test void storage(){
        LifeState s=new LifeState();Rig r=s.rig;r.starter();
        r.install(0);r.install(3);r.install(2);assertFalse(r.has(2));
        r.buy(s,16,0);r.install(2);assertTrue(r.has(2));
        r.buy(s,15,0);assertEquals(256,r.capacity());
    }
    @Test void exportOnce(){
        LifeState s=new LifeState();Rig r=s.rig;r.starter();r.install(0);
        r.export(s,0);assertEquals(97,s.energy);r.export(s,1);
        assertEquals(0,r.exportQuality);r.export(s,1200);
        assertEquals(135,r.apply(100));assertEquals(100,r.apply(100));
    }
    @Test void unaffordablePart(){
        LifeState s=new LifeState();s.rig.buy(s,11,0);
        assertEquals(5000,s.balance());assertFalse(s.rig.owns(3,2));
    }
}
