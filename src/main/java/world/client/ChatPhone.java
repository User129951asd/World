package world.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import world.net.WorldPackets.Inbox;

final class ChatPhone extends Screen {
    private final Inbox entry;
    final DeskScreen desk;
    ChatPhone(Inbox e,DeskScreen desk){super(Text.literal("Чаты"));entry=e;this.desk=desk;}
    private void action(String label,int x,int y,int w,Runnable run){
        addDrawableChild(ButtonWidget.builder(Text.literal(label),b->run.run()).dimensions(x,y,w,18).build());
    }
    private void send(int index,int option){
        client.getNetworkHandler().sendChatCommand("inbox "+index+" "+option);
    }
    @Override protected void init(){
        int x=width-178,y=height-228;
        action("Домой",x+50,y+192,70,()->client.setScreen(desk==null?new LifeScreen():desk));
        if(entry.count()==0)return;
        action("<",x+9,y+192,35,()->send(Math.floorMod(entry.index()-1,entry.count()),0));
        action(">",x+126,y+192,35,()->send((entry.index()+1)%entry.count(),0));
        action("Как проходит день?",x+9,y+126,152,()->send(entry.index(),1));
        action("Поделиться новостями",x+9,y+147,152,()->send(entry.index(),2));
        action("Поддержать",x+9,y+168,152,()->send(entry.index(),3));
    }
    @Override public void tick(){if(desk!=null){desk.tick();return;}if(WorldClient.status==null||WorldClient.status.phoneCharge()<=0)close();}
    @Override public void renderBackground(DrawContext g,int x,int y,float dt){}
    @Override public boolean shouldPause(){return false;}
    @Override public void render(DrawContext g,int mx,int my,float dt){
        int x=width-178,y=height-228;
        g.fill(x,y,x+170,y+220,0xff0f1b28);
        g.fill(x+4,y+4,x+166,y+37,0xff285270);
        g.drawText(textRenderer,"Чаты  "+(entry.count()==0?0:entry.index()+1)+" / "+entry.count(),x+10,y+8,0xffa6d6e2,false);
        g.drawText(textRenderer,textRenderer.trimToWidth(entry.name(),149),x+10,y+22,-1,false);
        int line=y+48;
        for(var t:textRenderer.wrapLines(Text.literal(entry.message()),148)){
            if(line>=y+118)break;
            g.drawText(textRenderer,t,x+10,line,0xffc3e9dc,false);line+=11;
        }
        super.render(g,mx,my,dt);
    }
}
