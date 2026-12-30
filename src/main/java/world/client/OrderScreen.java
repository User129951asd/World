package world.client;

import com.google.gson.Gson;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import world.life.ShiftGame.View;

final class OrderScreen extends Screen {
    private final View v;
    private int elapsed;
    private boolean sent;
    OrderScreen(String data){
        super(Text.literal("Подработка"));
        v=new Gson().fromJson(data,View.class);
    }
    @Override protected void init(){
        int x=width/2-148,y=height/2-105;
        int n=v.labels().length,cols=n==1?1:n==12?4:2;
        int span=276/cols;
        for(int i=0;i<n;i++){
            int idx=i;
            addDrawableChild(ButtonWidget.builder(Text.literal(v.labels()[i]),b->{
                if(!sent){
                    sent=true;
                    client.getNetworkHandler().sendChatCommand("jobstep "+v.nonce()+" "+idx);
                }
            }).dimensions(x+10+i%cols*span,y+92+i/cols*28,span-3,24).build());
        }
    }
    @Override public void tick(){elapsed++;}
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext g,int mx,int my,float delta){}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        int x=width/2-148,y=height/2-105;
        g.fill(0,0,width,height,0x77081623);
        g.fill(x,y,x+296,y+210,0xff122436);
        g.fill(x,y,x+296,y+3,0xff5bdabe);
        g.drawText(textRenderer,LifeScreen.jobs[v.job()],x+11,y+13,0xff8ce1c9,false);
        g.drawText(textRenderer,"Ошибки  "+v.errors()+" / 3",x+197,y+13,0xffffbf85,false);
        g.drawText(textRenderer,v.prompt(),x+11,y+36,-1,false);
        int line=y+54;
        for(var t:textRenderer.wrapLines(Text.literal(v.detail()),272)){
            g.drawText(textRenderer,t,x+11,line,0xffb4cadc,false);line+=11;
        }
        if(v.job()==5)g.drawCenteredTextWithShadow(textRenderer,"На огне   "+elapsed/20+" с",width/2,y+139,0xffefc465);
        g.drawText(textRenderer,"Готово "+v.done()+" / "+v.goal(),x+11,y+187,0xffc1cfdc,false);
        g.fill(x+104,y+189,x+282,y+193,0xff384f61);
        g.fill(x+104,y+189,x+104+178*v.done()/v.goal(),y+193,0xff5bdabe);
        super.render(g,mx,my,delta);
    }
}
