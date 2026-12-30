package world.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.text.Text;
import world.life.Mobile;
import world.net.WorldPackets.*;

final class CatalogScreen extends Screen {
    private static final String[] DESCRIPTION={
        "Снимай обзоры, уроки и влоги. Развивай свой канал и получай доход от просмотров.",
        "Смотри короткие ролики и публикуй свои. У клипов отдельные подписчики.",
        "Напиши знакомому, который дал тебе номер. История общая с мессенджером ПК.",
        "Открывай по две карточки. Собери восемь пар, запоминая расположение чисел.",
        "Найди подсвеченную клетку десять раз подряд. Промах обнулит серию.",
        "Нажимай числа по возрастанию от одного до шестнадцати."
    };
    private final int mask,capacity;
    private int index=-1;
    private boolean games;
    private String feedback="",review="";
    private TextFieldWidget entry;
    private int x,y;
    static void request(int i,int action,String text){
        ClientPlayNetworking.send(new AppRequest(i,action,text));
    }
    CatalogScreen(int mask,int capacity){super(Text.literal("Каталог"));this.mask=mask;this.capacity=capacity;}
    CatalogScreen(Catalog d){this(d.mask(),d.capacity());index=d.index();games=index>=3;feedback=d.message();review=d.review();}
    private void button(String title,int a,int b,int w,Runnable action){
        addDrawableChild(ButtonWidget.builder(Text.literal(title),btn->action.run()).dimensions(x+a,y+b,w,18).build());
    }
    private boolean installed(int i){return (mask&(1<<i))!=0;}
    private void list(boolean tab){index=-1;games=tab;feedback="";clearAndInit();}
    @Override protected void init(){
        x=width-224;y=height-233;
        if(index<0){
            button("Приложения",10,45,98,()->list(false));
            button("Игры",111,45,91,()->list(true));
            for(int j=0;j<3;j++){
                int i=j+(games?3:0);
                button("Детали",143,72+30*j,58,()->request(i,0,""));
            }
            button("Домой",10,200,192,()->client.setScreen(new LifeScreen()));
        }else{
            button(installed(index)?"Удалить":"Установить",10,90,94,()->request(index,1,""));
            if(installed(index)){
                button("Открыть",108,90,94,()->{
                    if(index<2)client.setScreen(new LifeScreen(6+index));
                    else if(index==2)client.getNetworkHandler().sendChatCommand("inbox 0 0");
                    else client.setScreen(new Arcade(index-3));
                });
                entry=addDrawableChild(new TextFieldWidget(textRenderer,x+10,y+128,192,17,Text.literal("Личный отзыв")));
                entry.setMaxLength(120);entry.setText(review);
                button("Сохранить отзыв",10,149,192,()->request(index,3,entry.getText()));
            }
            button("Назад",10,200,192,()->list(games));
        }
        if(capacity==512)button("Карта памяти +512 МБ • 320 ₴",10,178,192,()->request(index<0?(games?3:0):index,2,""));
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void tick(){if(WorldClient.status==null||WorldClient.status.phoneCharge()<=0)close();}
    @Override public void renderBackground(DrawContext g,int mx,int my,float d){}
    private void line(DrawContext g,String t,int a,int b,int color){g.drawText(textRenderer,textRenderer.trimToWidth(t,203-a),x+a,y+b,color,false);}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        g.fill(x-3,y-3,x+215,y+226,0xff080d15);
        g.fillGradient(x,y,x+212,y+223,0xff16324a,0xff111a2a);
        int accent=0xff8de5cb,muted=0xffafc6d6;
        line(g,index<0?"Каталог":Mobile.TITLE[index]+"  •  "+Mobile.SIZE[index]+" МБ",10,9,accent);
        int used=Mobile.used(mask);
        line(g,"Занято "+used+" / "+capacity+" МБ",10,23,muted);
        g.fill(x+10,y+35,x+202,y+38,0xff364c60);
        g.fill(x+10,y+35,x+10+192*used/capacity,y+38,accent);
        if(index<0){
            for(int j=0;j<3;j++){
                int i=j+(games?3:0),b=71+j*30;
                g.fill(x+10,y+b,x+30,y+b+20,LifeScreen.colors[i]);
                line(g,Mobile.TITLE[i].substring(0,1),17,b+6,-1);
                line(g,Mobile.TITLE[i],36,b,-1);
                line(g,installed(i)?"Установлено":Mobile.SIZE[i]+" МБ",36,b+11,muted);
            }
            line(g,games?"Игры для телефона":"Приложения для телефона",10,164,accent);
        }else{
            int row=46;
            for(var t:textRenderer.wrapLines(Text.literal(DESCRIPTION[index]),190)){
                g.drawText(textRenderer,t,x+10,y+row,-1,false);row+=10;
            }
            if(installed(index))line(g,"Мой отзыв • хранится в профиле",10,115,muted);
            else line(g,"Данные сохранятся при удалении",10,119,muted);
            line(g,feedback,10,168,0xffffcd84);
        }
        super.render(g,mx,my,delta);
    }
}
