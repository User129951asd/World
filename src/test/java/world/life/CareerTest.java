package world.life;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CareerTest {
    @Test void paymentAndPromotion(){
        LifeState s=new LifeState();Career c=s.career;
        c.hire(1,0,8);
        for(int d=0;d<4;d++){
            c.advance(s,d);
            c.credit(s,2,d,10);assertEquals(0,c.steps);
            for(int i=0;i<4;i++)c.credit(s,1,d,10);
            assertEquals(3,c.steps);
        }
        assertEquals(4,c.worked);assertEquals(1,c.grade);
        assertEquals(5000+2*565,s.balance());
        c.quit(4);c.advance(s,4);assertEquals(5000+4*565,s.balance());
        c.advance(s,4);assertEquals(5000+4*565,s.balance());
    }
    @Test void timeOffAndDismissal(){
        LifeState s=new LifeState();Career c=s.career;
        c.hire(0,0,9);c.vacation(0);c.advance(s,1);assertEquals(0,c.misses);
        c.advance(s,2);c.advance(s,3);c.advance(s,4);assertEquals(-1,c.job);
        c.hire(2,5,7);assertEquals(-1,c.job);
        c.hire(2,6,7);assertEquals(2,c.job);assertFalse(c.available(6,10));
    }
    @Test void offlineGap(){
        LifeState s=new LifeState();Career c=s.career;
        c.hire(0,0,9);c.advance(s,30);assertEquals(1,c.misses);
        assertFalse(c.available(30,22));
    }
}
