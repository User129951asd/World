package world.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public final class WorldPackets {
    private WorldPackets() {}
    public static void register() {
        PayloadTypeRegistry.playS2C().register(Catalog.ID,Catalog.CODEC);
        PayloadTypeRegistry.playC2S().register(AppRequest.ID,AppRequest.CODEC);
        PayloadTypeRegistry.playS2C().register(WorkOrder.ID,WorkOrder.CODEC);
        PayloadTypeRegistry.playS2C().register(Contract.ID,Contract.CODEC);
        PayloadTypeRegistry.playS2C().register(Skills.ID,Skills.CODEC);
        PayloadTypeRegistry.playS2C().register(Desktop.ID,Desktop.CODEC);
        PayloadTypeRegistry.playS2C().register(Inbox.ID,Inbox.CODEC);
        PayloadTypeRegistry.playS2C().register(Dialog.ID,Dialog.CODEC);
        PayloadTypeRegistry.playS2C().register(Status.ID,Status.CODEC);
        PayloadTypeRegistry.playC2S().register(Create.ID,Create.CODEC);
        PayloadTypeRegistry.playC2S().register(Repay.ID,Repay.CODEC);
        PayloadTypeRegistry.playC2S().register(PhoneUse.ID,PhoneUse.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenPhone.ID,OpenPhone.CODEC);
    }
    private static <T extends CustomPayload> CustomPayload.Id<T> id(String path){
        return new CustomPayload.Id<>(Identifier.of("world",path));
    }
    public record Status(boolean configured, String name, String sex, int age, int energy, int maxEnergy,
                         int boredom, long cash, long card, long debt, long day, int minute,
                         boolean homeOwned, int homeX,int homeY,int homeZ, long confiscationDay, int phoneCharge, boolean computer,int installed,int capacity) implements CustomPayload {
        public static final CustomPayload.Id<Status> ID=id("status");
        public static final PacketCodec<RegistryByteBuf,Status> CODEC=new PacketCodec<>() {
            public Status decode(RegistryByteBuf b) {
                return new Status(b.readBoolean(),b.readString(48),b.readString(12),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),
                    b.readLong(),b.readLong(),b.readLong(),b.readLong(),b.readVarInt(),b.readBoolean(),b.readInt(),b.readInt(),b.readInt(),b.readLong(),b.readVarInt(),b.readBoolean(),b.readVarInt(),b.readVarInt());
            }
            public void encode(RegistryByteBuf b,Status v) {
                b.writeBoolean(v.configured);b.writeString(v.name,48);b.writeString(v.sex,12);
                b.writeVarInt(v.age);b.writeVarInt(v.energy);b.writeVarInt(v.maxEnergy);b.writeVarInt(v.boredom);
                b.writeLong(v.cash);b.writeLong(v.card);b.writeLong(v.debt);b.writeLong(v.day);b.writeVarInt(v.minute);
                b.writeBoolean(v.homeOwned);b.writeInt(v.homeX);b.writeInt(v.homeY);b.writeInt(v.homeZ);b.writeLong(v.confiscationDay);b.writeVarInt(v.phoneCharge);b.writeBoolean(v.computer);b.writeVarInt(v.installed);b.writeVarInt(v.capacity);
            }
        };
        @Override public Id<? extends CustomPayload> getId(){return ID;}
    }
    public record Create(String name,String sex,int age,String appearance) implements CustomPayload {
        public static final CustomPayload.Id<Create> ID=id("create_character");
        public static final PacketCodec<RegistryByteBuf,Create> CODEC=new PacketCodec<>() {
            public Create decode(RegistryByteBuf b){return new Create(b.readString(48),b.readString(12),b.readVarInt(),b.readString(16));}
            public void encode(RegistryByteBuf b,Create v){b.writeString(v.name,48);b.writeString(v.sex,12);b.writeVarInt(v.age);b.writeString(v.appearance,16);}
        };
        @Override public Id<? extends CustomPayload> getId(){return ID;}
    }
    public record Repay(long amount) implements CustomPayload {
        public static final CustomPayload.Id<Repay> ID=id("repay");
        public static final PacketCodec<RegistryByteBuf,Repay> CODEC=new PacketCodec<>(){
            public Repay decode(RegistryByteBuf b){return new Repay(b.readLong());}
            public void encode(RegistryByteBuf b,Repay v){b.writeLong(v.amount);}
        };
        @Override public Id<? extends CustomPayload> getId(){return ID;}
    }
    public record PhoneUse(boolean charge) implements CustomPayload{
        public static final CustomPayload.Id<PhoneUse> ID=id("phone_use");
        public static final PacketCodec<RegistryByteBuf,PhoneUse> CODEC=new PacketCodec<>(){
            public PhoneUse decode(RegistryByteBuf b){return new PhoneUse(b.readBoolean());}
            public void encode(RegistryByteBuf b,PhoneUse v){b.writeBoolean(v.charge);}
        };
        @Override public Id<? extends CustomPayload> getId(){return ID;}
    }
    public record OpenPhone() implements CustomPayload{
        public static final CustomPayload.Id<OpenPhone> ID=id("open_phone");
        public static final PacketCodec<RegistryByteBuf,OpenPhone> CODEC=new PacketCodec<>(){
            public OpenPhone decode(RegistryByteBuf b){return new OpenPhone();}
            public void encode(RegistryByteBuf b,OpenPhone v){}
        };
        @Override public Id<? extends CustomPayload> getId(){return ID;}
    }

    public record Dialog(int entity,String name,int bond,String phrase,boolean contact) implements CustomPayload {
        public static final CustomPayload.Id<Dialog> ID=id("dialog");
        public static final PacketCodec<RegistryByteBuf,Dialog> CODEC=new PacketCodec<>(){
            public Dialog decode(RegistryByteBuf b){return new Dialog(b.readVarInt(),b.readString(128),b.readInt(),b.readString(256),b.readBoolean());}
            public void encode(RegistryByteBuf b,Dialog d){
                b.writeVarInt(d.entity);b.writeString(d.name,128);b.writeInt(d.bond);b.writeString(d.phrase,256);b.writeBoolean(d.contact);
            }
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }

    public record Inbox(int index,int count,String name,String message) implements CustomPayload {
        public static final CustomPayload.Id<Inbox> ID=id("inbox");
        public static final PacketCodec<RegistryByteBuf,Inbox> CODEC=new PacketCodec<>(){
            public Inbox decode(RegistryByteBuf b){return new Inbox(b.readVarInt(),b.readVarInt(),b.readString(128),b.readString(512));}
            public void encode(RegistryByteBuf b,Inbox d){
                b.writeVarInt(d.index);b.writeVarInt(d.count);b.writeString(d.name,128);b.writeString(d.message,512);
            }
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }

    public record Desktop(String data,long balance,String message,long time) implements CustomPayload{
        public static final CustomPayload.Id<Desktop> ID=id("desktop");
        public static final PacketCodec<RegistryByteBuf,Desktop> CODEC=new PacketCodec<>(){
            public Desktop decode(RegistryByteBuf b){return new Desktop(b.readString(4096),b.readLong(),b.readString(256),b.readLong());}
            public void encode(RegistryByteBuf b,Desktop v){b.writeString(v.data,4096);b.writeLong(v.balance);b.writeString(v.message,256);b.writeLong(v.time);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }

    public record Skills(int[] xp,int[] jobs) implements CustomPayload {
        public static final CustomPayload.Id<Skills> ID=id("skills");
        public static final PacketCodec<RegistryByteBuf,Skills> CODEC=new PacketCodec<>(){
            public Skills decode(RegistryByteBuf b){return new Skills(b.readIntArray(6),b.readIntArray(12));}
            public void encode(RegistryByteBuf b,Skills v){b.writeIntArray(v.xp);b.writeIntArray(v.jobs);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }

    public record Contract(String data,String feedback,long day,int hour) implements CustomPayload{
        public static final CustomPayload.Id<Contract> ID=id("contract");
        public static final PacketCodec<RegistryByteBuf,Contract> CODEC=new PacketCodec<>(){
            public Contract decode(RegistryByteBuf b){return new Contract(b.readString(2048),b.readString(256),b.readLong(),b.readInt());}
            public void encode(RegistryByteBuf b,Contract v){b.writeString(v.data,2048);b.writeString(v.feedback,256);b.writeLong(v.day);b.writeInt(v.hour);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }

    public record WorkOrder(String data) implements CustomPayload {
        public static final CustomPayload.Id<WorkOrder> ID=id("order");
        public static final PacketCodec<RegistryByteBuf,WorkOrder> CODEC=new PacketCodec<>(){
            public WorkOrder decode(RegistryByteBuf b){return new WorkOrder(b.readString(4096));}
            public void encode(RegistryByteBuf b,WorkOrder v){b.writeString(v.data,4096);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }

    public record Catalog(int index,int mask,int capacity,String message,String review) implements CustomPayload{
        public static final CustomPayload.Id<Catalog> ID=id("catalog");
        public static final PacketCodec<RegistryByteBuf,Catalog> CODEC=new PacketCodec<>(){
            public Catalog decode(RegistryByteBuf b){return new Catalog(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readString(100),b.readString(120));}
            public void encode(RegistryByteBuf b,Catalog d){b.writeVarInt(d.index);b.writeVarInt(d.mask);b.writeVarInt(d.capacity);b.writeString(d.message,100);b.writeString(d.review,120);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }
    public record AppRequest(int index,int action,String review) implements CustomPayload{
        public static final CustomPayload.Id<AppRequest> ID=id("app_request");
        public static final PacketCodec<RegistryByteBuf,AppRequest> CODEC=new PacketCodec<>(){
            public AppRequest decode(RegistryByteBuf b){return new AppRequest(b.readVarInt(),b.readVarInt(),b.readString(120));}
            public void encode(RegistryByteBuf b,AppRequest d){b.writeVarInt(d.index);b.writeVarInt(d.action);b.writeString(d.review,120);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }
}
