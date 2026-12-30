package world.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import world.net.WorldPackets;
import java.util.Random;

final class CharacterScreen extends Screen {
    private static final String[] MALE={"Алексей","Артём","Даниил","Максим","Иван","Владимир","Никита"};
    private static final String[] FEMALE={"Алина","Анна","Виктория","Дарья","Елена","София","Мария"};
    private final Random random=new Random();
    private String gender="male";
    private int age=18;
    private TextFieldWidget name;
    private ButtonWidget genderButton,ageButton,submit;
    private boolean pending;
    CharacterScreen(){super(Text.literal("Создание персонажа"));}
    private int panelWidth(){return Math.min(310,width-20);}
    private int panelHeight(){return 214;}
    private int left(){return (width-panelWidth())/2;}
    private int top(){return (height-panelHeight())/2;}
    @Override protected void init(){
        int x=left()+16,y=top(),w=panelWidth()-32;
        String existing=name==null?"":name.getText();
        name=new TextFieldWidget(textRenderer,x,y+53,w,20,Text.literal("Имя"));
        name.setMaxLength(24);
        name.setText(existing.isEmpty()&&client!=null?client.getSession().getUsername():existing);
        addDrawableChild(name);
        genderButton=addDrawableChild(ButtonWidget.builder(genderText(),b->{gender=gender.equals("male")?"female":"male";b.setMessage(genderText());}).dimensions(x,y+84,w/2-3,20).build());
        ageButton=addDrawableChild(ButtonWidget.builder(ageText(),b->{age=age==40?18:age+1;b.setMessage(ageText());}).dimensions(x+w/2+3,y+84,w/2-3,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Случайные настройки"),b->{
            gender=random.nextBoolean()?"male":"female";
            String[] list=gender.equals("male")?MALE:FEMALE;
            name.setText(list[random.nextInt(list.length)]);
            age=18+random.nextInt(23);
            genderButton.setMessage(genderText());ageButton.setMessage(ageText());
        }).dimensions(x,y+134,w,20).build());
        submit=addDrawableChild(ButtonWidget.builder(Text.literal("Начать жизнь"),b->submit()).dimensions(x,y+162,w,22).build());
        setInitialFocus(name);
    }
    private Text genderText(){return Text.literal(gender.equals("male")?"Мужчина":"Женщина");}
    private Text ageText(){return Text.literal(age+" лет  +");}
    private void submit(){
        String n=name.getText().strip();
        if(n.isBlank()||pending)return;
        if(!ClientPlayNetworking.canSend(WorldPackets.Create.ID))return;
        // Server validates every field and prevents duplicate initialization.
        ClientPlayNetworking.send(new WorldPackets.Create(n,gender,age,"skin"));
        pending=true;submit.active=false;submit.setMessage(Text.literal("Сохранение..."));
    }
    @Override public void render(DrawContext g,int mouseX,int mouseY,float delta){
        g.fill(0,0,width,height,0xb0080d16);
        int x=left(),y=top(),w=panelWidth();
        g.fill(x,y,x+w,y+panelHeight(),0xff14212c);
        g.fill(x,y,x+w,y+3,0xff6cbaac);
        g.drawText(textRenderer,"WORLD",x+16,y+11,0xff80c7b7,false);
        g.drawText(textRenderer,"Создание персонажа",x+16,y+25,0xfff5f4f1,false);
        g.drawText(textRenderer,"Имя персонажа",x+16,y+42,0xffa6b3bf,false);
        g.drawText(textRenderer,"Внешность: текущий скин Minecraft",x+16,y+115,0xffa6b3bf,false);
        g.drawCenteredTextWithShadow(textRenderer,"Старт: 5 000 ₴ • свой дом • телефон",width/2,y+194,0xffb3bbc5);
        super.render(g,mouseX,mouseY,delta);
    }
    @Override public boolean shouldPause(){return false;}
}
