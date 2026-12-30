package world.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import world.net.WorldPackets;

public final class WorldClient implements ClientModInitializer {
    static WorldPackets.Status status;
    private static boolean firstStatus;
    private static KeyBinding menu;
    private int phoneTicks;
    @Override public void onInitializeClient(){
        menu=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.world.guide",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_F8,"key.categories.world"));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.Status.ID,(packet,ctx)->ctx.client().execute(()->{
            boolean newlyConfigured=status!=null&&!status.configured()&&packet.configured();
            status=packet;
            if(newlyConfigured&&ctx.client().currentScreen instanceof CharacterScreen)ctx.client().setScreen(null);
            if(!firstStatus){
                firstStatus=true;
                if(!packet.configured()&&ctx.client().currentScreen==null)ctx.client().setScreen(new CharacterScreen());
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(WorldPackets.OpenPhone.ID,(packet,ctx)->ctx.client().execute(()->{
            if(status!=null&&status.configured())ctx.client().setScreen(new LifeScreen(LifeScreen.Page.CALENDAR,true));
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{status=null;firstStatus=false;});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.currentScreen instanceof LifeScreen screen&&screen.isPhone()&&client.player!=null){
                if(++phoneTicks>=20){
                    phoneTicks=0;
                    if(ClientPlayNetworking.canSend(WorldPackets.PhoneUse.ID))
                        ClientPlayNetworking.send(new WorldPackets.PhoneUse(screen.isCharging()));
                }
            }else phoneTicks=0;
            while(menu.wasPressed()){
                if(client.player==null||status==null)continue;
                client.setScreen(status.configured()?new LifeScreen(LifeScreen.Page.PROFILE):new CharacterScreen());
            }
        });
        HudRenderCallback.EVENT.register((draw,counter)->renderHud(draw));
    }
    private static String money(long n){return String.format(java.util.Locale.ROOT,"%,d",n).replace(',',' ')+" ₴";}
    private void renderHud(DrawContext g){
        MinecraftClient mc=MinecraftClient.getInstance();
        var s=status;
        if(s==null||!s.configured()||mc.player==null||mc.options.hudHidden)return;
        int w=145,h=91,x=mc.getWindow().getScaledWidth()-w-7,y=mc.getWindow().getScaledHeight()-h-7;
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
        row(g,mc,"Всего",money(s.cash()+s.card()),tx,right,y+77,0xfff2f4f8);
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
