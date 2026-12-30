package world.life;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TransferTest {
    @Test void transferConservesMoney(){
        LifeState a=new LifeState(),b=new LifeState();
        a.card=950;
        assertFalse(a.transferTo(b,300));
        a.account=b.account=true;
        assertFalse(a.transferTo(a,1));
        assertFalse(a.transferTo(b,-1));
        assertFalse(a.transferTo(b,951));
        assertTrue(a.transferTo(b,400));
        assertEquals(550,a.card);assertEquals(400,b.card);
        assertEquals(10950,a.balance()+b.balance());
        assertEquals(1,a.ledger.size());assertEquals(1,b.ledger.size());
    }
}
