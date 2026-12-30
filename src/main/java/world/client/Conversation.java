package world.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import world.net.WorldPackets.Dialog;

final class Conversation extends Screen {
    private final Dialog d;
    Conversation(Dialog data){super(Text.literal(data.name()));d=data;}
    @Override protected void init(){
        String[] labels={"Как дела?","Пошутить","Обсудить хобби","Подарить яблоко","Извиниться","Поспорить",d.contact()?"Номер получен":"Попросить номер","Попрощаться"};
        int left=width/2-145,top=height/2-95;
        for(int i=0;i<labels.length;i++){
            int choice=i;
            var b=addDrawableChild(ButtonWidget.builder(Text.literal(labels[i]),btn->{
                if(choice==7){close();return;}
                client.getNetworkHandler().sendChatCommand("talk "+d.entity()+" "+choice);
            }).dimensions(left+10+i%2*137,top+83+i/2*25,133,21).build());
            if(i==6&&d.contact())b.active=false;
        }
    }
    @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
    @Override public boolean shouldPause(){return false;}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        int x=width/2-145,y=height/2-95;
        g.fill(x,y,x+290,y+190,0xf112202b);
        g.fill(x,y,x+290,y+3,0xff70c7af);
        g.drawText(textRenderer,textRenderer.trimToWidth(d.name(),145),x+12,y+12,-1,false);
        String rank=d.bond()<0?"Неприязнь":d.bond()>=60?"Близкий друг":d.bond()>=30?"Друг":"Знакомый";
        g.drawText(textRenderer,rank+"  "+d.bond(),x+168,y+12,0xffa7dccc,false);
        g.fill(x+12,y+29,x+278,y+32,0xff364652);
        g.fill(x+12,y+29,x+12+266*(d.bond()+100)/200,y+32,d.bond()<0?0xffec907a:0xff7ed1b3);
        int line=y+42;
        for(var t:textRenderer.wrapLines(Text.literal(d.phrase()),264)){
            g.drawText(textRenderer,t,x+12,line,0xffd8e3ec,false);line+=11;
        }
        super.render(g,mx,my,delta);
    }
}
