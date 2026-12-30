package world.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import world.net.WorldPackets;

public final class WorldClient implements ClientModInitializer {
    static WorldPackets.Status status;
    private static boolean firstStatus;
    private int phoneTicks;
    @Override public void onInitializeClient(){
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Catalog.ID,(packet,ctx)->ctx.client().execute(()->{
            if(ctx.client().currentScreen instanceof LifeScreen||ctx.client().currentScreen instanceof CatalogScreen)
                ctx.client().setScreen(new CatalogScreen(packet));
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.WorkOrder.ID,(packet,ctx)->ctx.client().execute(()->{
            var c=ctx.client();
            if(packet.data().isEmpty()){if(c.currentScreen instanceof OrderScreen)c.setScreen(null);return;}
            if(c.player!=null&&(c.currentScreen==null||c.currentScreen instanceof OrderScreen))c.setScreen(new OrderScreen(packet.data()));
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Contract.ID,(packet,ctx)->ctx.client().execute(()->{
            if(ctx.client().currentScreen instanceof LifeScreen||ctx.client().currentScreen instanceof JobScreen)
                ctx.client().setScreen(new JobScreen(packet));
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Skills.ID,(packet,ctx)->ctx.client().execute(()->{
            if(ctx.client().player!=null)ctx.client().setScreen(new SkillScreen(packet));
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Desktop.ID,(packet,ctx)->ctx.client().execute(()->{
            if(ctx.client().currentScreen instanceof DeskScreen screen)screen.update(packet);
            else if(ctx.client().currentScreen==null&&ctx.client().player!=null)ctx.client().setScreen(new DeskScreen(packet));
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Inbox.ID,(packet,ctx)->ctx.client().execute(()->{
            var current=ctx.client().currentScreen;
            if(current instanceof LifeScreen||current instanceof CatalogScreen||current instanceof ChatPhone||current instanceof DeskScreen)
                ctx.client().setScreen(new ChatPhone(packet,current instanceof DeskScreen desk?desk:current instanceof ChatPhone chat?chat.desk:null));
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Dialog.ID,(packet,ctx)->ctx.client().execute(()->{
            if(ctx.client().player!=null&&(ctx.client().currentScreen==null||ctx.client().currentScreen instanceof Conversation))
                ctx.client().setScreen(new Conversation(packet));
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Status.ID,(packet,ctx)->ctx.client().execute(()->{
            boolean newlyConfigured=status!=null&&!status.configured()&&packet.configured();
            status=packet;
            if(newlyConfigured&&ctx.client().currentScreen instanceof CharacterScreen)ctx.client().setScreen(null);
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.OpenPhone.ID,(packet,ctx)->ctx.client().execute(()->{
            if(status!=null&&status.configured())ctx.client().setScreen(new LifeScreen());
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{status=null;firstStatus=false;});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if((client.currentScreen instanceof LifeScreen||client.currentScreen instanceof CatalogScreen||client.currentScreen instanceof TransferScreen||client.currentScreen instanceof JobScreen||client.currentScreen instanceof ChatPhone phone&&phone.desk==null)&&client.player!=null){
                if(++phoneTicks>=20){
                    phoneTicks=0;
                    if(ClientPlayNetworking.canSend(WorldPackets.PhoneUse.ID))
                        ClientPlayNetworking.send(new WorldPackets.PhoneUse(client.currentScreen instanceof LifeScreen screen&&screen.isCharging()));
                }
            }else phoneTicks=0;
            if(status!=null&&!status.configured()&&client.player!=null&&client.world!=null&&client.currentScreen==null)
                client.setScreen(new CharacterScreen());
        });
        HudRenderCallback.EVENT.register((draw,counter)->renderHud(draw));
    }
    private static String money(long n){return String.format(java.util.Locale.ROOT,"%,d",n).replace(',',' ')+" ₴";}
    private void renderHud(DrawContext g){
        MinecraftClient mc=MinecraftClient.getInstance();
        var s=status;
        if(mc.currentScreen instanceof CatalogScreen||mc.currentScreen instanceof TransferScreen||mc.currentScreen instanceof OrderScreen||mc.currentScreen instanceof JobScreen||mc.currentScreen instanceof SkillScreen||mc.currentScreen instanceof DeskScreen||mc.currentScreen instanceof ChatPhone||mc.currentScreen instanceof LifeScreen||mc.currentScreen instanceof Arcade||s==null||!s.configured()||mc.player==null||mc.options.hudHidden)return;
        int w=145,h=78,x=mc.getWindow().getScaledWidth()-w-7,y=mc.getWindow().getScaledHeight()-h-7;
        if(x<0||y<0)return;
        g.fill(x,y,x+w,y+h,0xc910161e);
        g.fill(x,y,x+2,y+h,0xff5d9d91);
        int tx=x+8, right=x+w-8;
        row(g,mc,"Энергия",s.energy()+"/"+s.maxEnergy(),tx,right,y+7,0xffecd177);
        bar(g,tx,y+19,w-16,s.energy(),s.maxEnergy(),0xffe4bf54);
        row(g,mc,"Скука",s.boredom()+"/100",tx,right,y+26,0xffb8a5e4);
        bar(g,tx,y+38,w-16,s.boredom(),100,0xff9f83d2);
        g.fill(tx,y+46,right,y+47,0xff414b55);
        row(g,mc,"Наличные",money(s.cash()),tx,right,y+51,0xff8dcb9c);
        row(g,mc,"Карта",money(s.card()),tx,right,y+64,0xff90bce4);
    }
    private static void row(DrawContext g,MinecraftClient mc,String label,String value,int x,int right,int y,int color){
        g.drawText(mc.textRenderer,label,x,y,0xffe0e4e9,false);
        g.drawText(mc.textRenderer,value,right-mc.textRenderer.getWidth(value),y,color,false);
    }
    private static void bar(DrawContext g,int x,int y,int width,int val,int max,int color){
        g.fill(x,y,x+width,y+3,0xff343e4a);
        g.fill(x,y,x+(int)(width*(double)Math.clamp(val,0,Math.max(1,max))/Math.max(1,max)),y+3,color);
    }
}
