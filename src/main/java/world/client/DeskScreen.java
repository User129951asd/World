package world.client;

import com.google.gson.Gson;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import world.life.Rig;
import world.net.WorldPackets.Desktop;
import java.util.*;

final class DeskScreen extends Screen {
    private record Hit(int x,int y,int w,int h,Runnable action){}
    private final List<Hit> hits=new ArrayList<>();
    private Rig rig;
    private long balance,now;
    private String note;
    private int page,slot,x,y,w,ticks;
    private final String[] tabs={"Сборка","Браузер","Игры","Монтаж","Чаты"};
    DeskScreen(Desktop d){super(Text.literal("Станция"));update(d);}
    void update(Desktop d){
        rig=new Gson().fromJson(d.data(),Rig.class);balance=d.balance();now=d.time();note=d.message();
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext g,int a,int b,float delta){}
    @Override public void tick(){
        now++;
        if(++ticks%20==0)send(1);
    }
    void send(int code){client.getNetworkHandler().sendChatCommand("workstation "+code);}
    private void label(DrawContext g,int a,int b,String t,int color,int width){
        g.drawText(textRenderer,textRenderer.trimToWidth(t,width),x+a,y+b,color,false);
    }
    private void button(DrawContext g,int a,int b,int width,String t,boolean on,Runnable click){
        g.fill(x+a,y+b,x+a+width,y+b+17,on?0xff21796d:0xff294057);
        label(g,a+4,b+5,t,-1,width-7);
        hits.add(new Hit(x+a,y+b,width,17,click));
    }
    @Override public boolean mouseClicked(double a,double b,int key){
        if(key!=0)return false;
        for(Hit hit:hits)if(a>=hit.x&&a<hit.x+hit.w&&b>=hit.y&&b<hit.y+hit.h){hit.action.run();return true;}
        return false;
    }
    @Override public void render(DrawContext g,int mx,int my,float delta){
        hits.clear();w=Math.min(width-10,460);x=(width-w)/2;y=(height-228)/2;
        g.fill(0,0,width,height,0x99040d14);
        g.fillGradient(x,y,x+w,y+228,0xff132937,0xff101a2b);
        g.fill(x,y,x+w,y+2,0xff73d9b8);
        int white=0xffedf5fc,muted=0xffa4becd,green=0xff86e0c3;
        label(g,9,10,"СТАНЦИЯ   /   "+balance+" ₴",green,w/2);
        label(g,w/2+5,10,"Диск "+rig.used()+" / "+rig.capacity()+" ГБ",muted,w/2-10);
        int tw=(w-14)/5;
        for(int j=0;j<5;j++){
            int tab=j;
            button(g,7+j*tw,26,tw-2,tabs[j],page==j,()->{page=tab;note="";});
        }
        if(page==0){
            int split=w*36/100;
            for(int j=0;j<8;j++){
                int i=j;
                button(g,8,49+j*19,split-12,(rig.slots[i]<0?"- ":"+ ")+Rig.TYPES[i],i==slot,()->{slot=i;note="";});
            }
            label(g,split+6,54,"Выбери деталь для установки",muted,w-split-12);
            for(int j=0;j<3;j++){
                int variant=j;
                boolean current=rig.slots[slot]==j;
                String price=current?"✓":rig.owns(slot,j)?"В наличии":Rig.COST[slot][j]+" ₴";
                button(g,split+6,70+22*j,w-split-15,Rig.PARTS[slot][j]+"  "+price,current,()->send(10+slot*3+variant));
            }
            if(rig.owned==0)button(g,split+6,144,w-split-15,"Готовый ПК • 12 000 ₴",false,()->send(51));
            else{
                label(g,split+6,145,"Потребление "+rig.watts()+" Вт",muted,w-split-12);
                label(g,split+6,162,"Мощность "+rig.power()+" / 48",green,w-split-12);
            }
            label(g,split+6,185,rig.fault().isEmpty()?"Система готова":rig.fault(),rig.power()>0?green:0xfff8b571,w-split-12);
        }else if(rig.power()==0){
            label(g,12,69,rig.fault(),white,w-24);
            label(g,12,88,"Проверь вкладку сборки.",muted,w-24);
        }else if(page==1){
            label(g,12,56,"Каталог программ",green,w-24);
            for(int j=0;j<5;j++){
                int i=j;
                label(g,12,81+23*i,Rig.APPS[i]+"   "+Rig.SIZE[i]+" ГБ",white,w-122);
                button(g,w-103,76+23*i,94,rig.has(i)?"Удалить":"Установить",rig.has(i),()->send(40+i));
            }
        }else if(page==2){
            for(int j=1;j<=3;j++){
                int i=j;
                button(g,12,65+30*i,w-24,Rig.APPS[i]+(rig.has(i)?"   /   Запустить":"   /   Установить"),rig.has(i),()->{
                    if(rig.has(i))client.setScreen(new Arcade(i+2));else send(40+i);
                });
            }
        }else if(page==3){
            label(g,12,63,"Видеостудия   /   Опыт "+rig.experience,green,w-24);
            label(g,12,86,"Улучшает следующий ролик на любом канале.",muted,w-24);
            if(rig.exportQuality>0)label(g,12,115,"Материал готов   +"+rig.exportQuality+"% просмотров",green,w-24);
            else if(!rig.has(0))button(g,12,111,w-24,"Установить видеостудию",false,()->send(40));
            else if(rig.running(now))label(g,12,115,"Обработка   "+((rig.finish-now+19)/20)+" с",white,w-24);
            else button(g,12,111,w-24,rig.finish<0?"Начать монтаж   /   3 энергии":"Забрать результат",true,()->send(50));
        }else{
            button(g,12,80,w-24,rig.has(4)?"Открыть переписку":"Установить мессенджер",true,()->{
                if(rig.has(4))client.getNetworkHandler().sendChatCommand("inbox 0 0");else send(44);
            });
        }
        label(g,9,211,note.isEmpty()?"Esc   /   Выйти":note,muted,w-18);
    }
}
