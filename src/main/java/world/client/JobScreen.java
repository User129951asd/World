package world.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import world.life.Career;
import world.net.WorldPackets.Contract;
import com.google.gson.Gson;

final class JobScreen extends Screen {
    private final Career c;
    private final Contract info;
    private int selected;
    private boolean confirm;
    JobScreen(Contract info){
        super(Text.literal("Работа"));this.info=info;
        c=new Gson().fromJson(info.data(),Career.class);selected=Math.max(c.job,0);
    }
    private void action(int x,int y,int w,String text,Runnable run){
        addDrawableChild(ButtonWidget.builder(Text.literal(text),b->run.run()).dimensions(x,y,w,18).build());
    }
    private void send(int code){client.getNetworkHandler().sendChatCommand("employment "+code);}
    @Override protected void init(){
        int x=width/2-149,y=height/2-110;
        if(c.job<0){
            action(x+12,y+32,30,"<",()->selected=(selected+11)%12);
            action(x+256,y+32,30,">",()->selected=(selected+1)%12);
            action(x+12,y+145,274,"Устроиться на работу",()->send(selected+1));
        }else{
            action(x+12,y+145,132,"Взять выходной",()->send(13));
            action(x+150,y+145,136,confirm?"Подтвердить уход":"Уволиться",()->{
                if(confirm)send(14);else{confirm=true;clearAndInit();}
            });
        }
        action(x+12,y+169,132,"К телефону",()->client.setScreen(new LifeScreen()));
        action(x+150,y+169,136,"Взять задание",()->{client.getNetworkHandler().sendChatCommand("life 4 "+selected);close();});
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void tick(){if(WorldClient.status==null||WorldClient.status.phoneCharge()<=0)close();}
    @Override public void renderBackground(DrawContext g,int mx,int my,float delta){}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        int x=width/2-149,y=height/2-110;
        g.fill(x,y,x+298,y+220,0xfa142534);
        g.drawText(textRenderer,c.job<0?"Вакансии":"Договор • уровень "+(c.grade+1),x+12,y+12,0xff8bdbbf,false);
        g.drawCenteredTextWithShadow(textRenderer,LifeScreen.jobs[selected],width/2,y+37,-1);
        int start=Career.start(selected);
        String[] lines={
            "Пн - Пт   "+start+":00 - "+(start+8)+":00   •   3 задания за смену",
            "Премия "+Career.wage(selected,c.grade)+" ₴  •  "+(selected%2==0?"после смены":"раз в два дня"),
            c.job<0?"Три пропуска подряд ведут к увольнению.":"Сегодня "+c.steps+"/3    Пропуски "+c.misses+"/3    Смен "+c.worked,
            c.owed>0?"К выплате "+c.owed+" ₴ в день "+(c.payDay+1):"Каждые 4 смены дают повышение до ур. 6.",
            c.job<0?(info.day()<c.eligible?"Доступно с дня "+(c.eligible+1):"Можно работать и без договора."):c.available(info.day(),info.hour())?"Смена открыта":"Сейчас доступны только подработки"
        };
        for(int i=0;i<lines.length;i++)g.drawText(textRenderer,textRenderer.trimToWidth(lines[i],274),x+12,y+59+i*16,0xffcee1e9,false);
        g.drawText(textRenderer,textRenderer.trimToWidth(info.feedback(),274),x+12,y+198,0xffebc98f,false);
        super.render(g,mx,my,delta);
    }
}
