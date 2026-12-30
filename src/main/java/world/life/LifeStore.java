package world.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class LifeStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOG = LoggerFactory.getLogger("World/LifeStore");
    private final Path folder;
    private final Map<UUID,LifeState> cache = new HashMap<>();
    private final Set<UUID> invalid = new HashSet<>();
    final List<StarterHousing.District> districts=new ArrayList<>();
    void saveDistricts(){
        try{
            Files.createDirectories(folder);
            Path t=folder.resolve("districts.tmp");
            Files.writeString(t,GSON.toJson(districts));
            Files.move(t,folder.resolve("districts.json"),StandardCopyOption.REPLACE_EXISTING);
        }catch(IOException e){throw new IllegalStateException("Cannot save district ownership",e);}
    }
    public LifeStore(MinecraftServer server) {
        folder=server.getSavePath(WorldSavePath.ROOT).resolve("world-life");
        Path path=folder.resolve("districts.json");
        if(Files.exists(path))try{
            districts.addAll(Arrays.asList(GSON.fromJson(Files.readString(path),StarterHousing.District[].class)));
        }catch(IOException e){throw new IllegalStateException("Cannot load districts",e);}
    }
    public LifeState get(UUID uuid) {
        if(invalid.contains(uuid)) throw new IllegalStateException("Failed to read player data for "+uuid);
        LifeState record = cache.get(uuid);
        if(record!=null) return record;
        Path file=folder.resolve(uuid+".json");
        try {
            if(Files.exists(file)){
                record=GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8),LifeState.class);
                if(record==null) throw new IllegalStateException("Empty character save");
                record.maxEnergy=Math.clamp(record.maxEnergy,100,1000);
                record.energy=Math.clamp(record.energy,0,record.maxEnergy);
                record.boredom=Math.clamp(record.boredom,0,100);
                record.phoneChargeSeconds=Math.clamp(record.phoneChargeSeconds,0,900);
                record.cash=Math.max(0,record.cash); record.card=Math.max(0,record.card); record.debt=Math.max(0,record.debt);
            } else record=new LifeState();
            cache.put(uuid,record);
            return record;
        } catch(Exception e){
            invalid.add(uuid);
            LOG.error("Character save cannot be loaded; original untouched: {}",file,e);
            throw new IllegalStateException("Cannot read World character save",e);
        }
    }
    public Collection<LifeState> loaded() { return cache.values(); }
    public void save(UUID uuid) {
        LifeState record=cache.get(uuid);
        if(record==null) return;
        try {
            Files.createDirectories(folder);
            Path file=folder.resolve(uuid+".json"), temp=folder.resolve(uuid+".tmp");
            Files.writeString(temp,GSON.toJson(record),StandardCharsets.UTF_8);
            try { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(AtomicMoveNotSupportedException ex){ Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
        } catch(IOException e){ LOG.error("Unable to save World character {}",uuid,e); }
    }
    public void saveAll(){ for(UUID uuid: cache.keySet()) save(uuid); }
    public boolean hasHouseNear(int x,int z){
        for(LifeState p:cache.values()) if(p.housingAttempted && !p.homeDimension.isEmpty() &&
            Math.abs(p.homeX-x)<16 && Math.abs(p.homeZ-z)<16) return true;
        return false;
    }
}
