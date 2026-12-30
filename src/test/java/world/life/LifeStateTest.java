package world.life;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LifeStateTest {
    @Test void firstCharacterAndAge(){
        LifeState p=new LifeState();p.configure("Иван","male",25,10);
        assertEquals(5000,p.balance());assertEquals(25,p.age(24));assertEquals(26,p.age(25));
        assertEquals(150,p.age(100000));p.configure("Второй","female",40,0);assertEquals("Иван",p.name);
    }
    @Test void boredomExactIntervals(){
        LifeState p=new LifeState();
        for(int i=0;i<29;i++)p.tickSecond(false,false,false);
        assertEquals(0,p.boredom);p.tickSecond(false,false,false);assertEquals(1,p.boredom);
        for(int i=0;i<15;i++)p.tickSecond(false,false,true);
        assertEquals(0,p.boredom);
    }
    @Test void energyAndRest(){
        LifeState p=new LifeState();
        for(int i=0;i<60;i++)p.tickSecond(true,false,false);
        assertEquals(99,p.energy);for(int i=0;i<3;i++)p.tickSecond(false,true,false);
        assertEquals(100,p.energy);
    }
    @Test void debtSeparateFromBalance(){
        LifeState p=new LifeState();p.homeOwned=true;
        assertEquals(0,p.accrueTax(0));assertEquals(300,p.accrueTax(7));
        assertEquals(5000,p.balance());assertEquals(300,p.debt);
        assertFalse(p.debit(6000));assertEquals(5000,p.balance());
        assertEquals(300,p.repay(10000));assertEquals(4700,p.balance());assertEquals(0,p.debt);
    }
    @Test void canAvoidConfiscationByPaying(){
        LifeState p=new LifeState();p.homeOwned=true;p.debt=50000;
        assertFalse(p.updateConfiscation(5));assertEquals(8,p.confiscationDay);
        p.repay(1);assertFalse(p.updateConfiscation(8));assertTrue(p.homeOwned);
    }
    @Test void debtClearedAfterDeadline(){
        LifeState p=new LifeState();p.homeOwned=true;p.debt=50000;
        assertFalse(p.updateConfiscation(10));assertFalse(p.updateConfiscation(12));assertTrue(p.updateConfiscation(13));
        assertFalse(p.homeOwned);assertEquals(0,p.debt);
    }

    @Test void chargingBounds(){
        LifeState s=new LifeState();s.homeOwned=true;
        assertTrue(s.inside(1,1,6));assertFalse(s.inside(0,1,6));
        assertFalse(s.inside(1,4,1));assertFalse(s.inside(1,1,7));
        s.homeOwned=false;assertFalse(s.inside(1,1,1));
        for(int i=0;i<900;i++)assertTrue(s.tickPhone(true,false));
        assertFalse(s.tickPhone(true,false));
        for(int i=0;i<90;i++)s.tickPhone(false,true);
        assertEquals(900,s.phoneChargeSeconds);
    }
}
