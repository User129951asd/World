package world.life;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ProgressTest {
    @Test void exerciseAndLevels(){
        LifeState p=new LifeState();
        for(int i=0;i<3;i++)assertTrue(p.exercise());
        assertEquals(110,p.maxEnergy);assertEquals(76,p.energy);
        p.energy=7;assertFalse(p.exercise());assertEquals(3,p.training);
        assertEquals(4,LifeState.rank(40));assertEquals(0,LifeState.rank(2));
    }
    @Test void repaymentOnlyCountsWhenDebtClears(){
        LifeState p=new LifeState();p.debt=500;p.repay(100);
        assertEquals(0,p.completedPayments);p.repay(400);p.repay(100);
        assertEquals(1,p.completedPayments);
    }
}
