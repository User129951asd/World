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
    private ButtonWidget genderButton,submit;
    private TextFieldWidget years;
    private boolean pending;
    CharacterScreen(){super(Text.literal("Создание персонажа"));}
    private int panelWidth(){return Math.min(310,width-20);}
    private int panelHeight(){return 214;}
    private int left(){return (width-panelWidth())/2;}
    private int top(){return (height-panelHeight())/2;}
    @Override protected void init(){
        int x=left()+16,y=top(),w=panelWidth()-32;
        String existing=name==null?"":name.getText();
        name=new TextFieldWidget(textRenderer,x,y+51,w,20,Text.literal("Имя"));
        name.setMaxLength(24);
        name.setText(existing.isEmpty()&&client!=null?client.getSession().getUsername():existing);
        addDrawableChild(name);
        genderButton=addDrawableChild(ButtonWidget.builder(genderText(),b->{gender=gender.equals("male")?"female":"male";b.setMessage(genderText());}).dimensions(x,y+85,w/2-3,20).build());
        String value=years==null?"18":years.getText();
        years=new TextFieldWidget(textRenderer,x+w/2+4,y+85,w/2-5,20,Text.literal("Возраст"));
        years.setMaxLength(2);
        years.setTextPredicate(t->t.matches("[0-9]{0,2}"));
        years.setText(value);
        addDrawableChild(years);
        addDrawableChild(ButtonWidget.builder(Text.literal("Случайные настройки"),b->{
            gender=random.nextBoolean()?"male":"female";
            String[] list=gender.equals("male")?MALE:FEMALE;
            name.setText(list[random.nextInt(list.length)]);
            age=18+random.nextInt(23);
            genderButton.setMessage(genderText());years.setText(""+age);
        }).dimensions(x,y+134,w,20).build());
        submit=addDrawableChild(ButtonWidget.builder(Text.literal("Начать жизнь"),b->submit()).dimensions(x,y+162,w,22).build());
        setInitialFocus(name);
    }
    private Text genderText(){return Text.literal(gender.equals("male")?"Мужчина":"Женщина");}
    private Text ageText(){return Text.literal(age+" лет  +");}
    private void submit(){
        String n=name.getText().strip();
        if(n.isBlank()||pending||years.getText().isEmpty())return;
        age=Integer.parseInt(years.getText());if(age<18||age>40)return;
        if(!ClientPlayNetworking.canSend(WorldPackets.Create.ID))return;
        // Server validates every field and prevents duplicate initialization.
        ClientPlayNetworking.send(new WorldPackets.Create(n,gender,age,"skin"));
        pending=true;submit.active=false;submit.setMessage(Text.literal("Сохранение..."));
    }
    @Override public void render(DrawContext g,int mouseX,int mouseY,float delta){
        int v=years.getText().isEmpty()?0:Integer.parseInt(years.getText());
        submit.active=!pending&&!name.getText().isBlank()&&v>=18&&v<=40;
        g.fill(0,0,width,height,0xb0080d16);
        int x=left(),y=top(),w=panelWidth();
        g.fill(x,y,x+w,y+panelHeight(),0xff14212c);
        g.fill(x,y,x+w,y+3,0xff6cbaac);
        g.drawText(textRenderer,"WORLD",x+16,y+11,0xff80c7b7,false);
        g.drawText(textRenderer,"Создание персонажа",x+16,y+25,0xfff5f4f1,false);
        g.drawText(textRenderer,"Имя персонажа",x+16,y+40,0xffa6b3bf,false);
        g.drawText(textRenderer,"Внешность: текущий скин Minecraft",x+16,y+115,0xffa6b3bf,false);
        g.drawCenteredTextWithShadow(textRenderer,"Старт: 5 000 ₴ • свой дом • телефон",width/2,y+194,0xffb3bbc5);
        g.drawText(textRenderer,"Возраст 18-40",x+w/2+4,y+73,v>=18&&v<=40?0xff8cdbbb:0xffff8866,false);
        super.render(g,mouseX,mouseY,delta);
    }
    @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public boolean shouldPause(){return false;}
}
