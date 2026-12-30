package world.life;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class DistrictTest {
    @Test void persistedSlotsRemainDistinct(){
        var d=new StarterHousing.District(-80,70,16);
        UUID[] owners=new UUID[4];
        for(int i=0;i<4;i++){
            owners[i]=UUID.randomUUID();
            d.plots.put(owners[i],i);
        }
        Gson gson=new Gson();
        var saved=gson.fromJson(gson.toJson(d),StarterHousing.District.class);
        assertEquals(4,saved.plots.size());
        for(int i=0;i<4;i++)assertEquals(i,saved.plots.get(owners[i]).intValue());
        assertEquals(-80,saved.x);
        assertEquals(70,saved.y);
        assertEquals(16,saved.z);
    }
}
