package world.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.text.Text;

final class TransferScreen extends Screen {
    private TextFieldWidget name,amount;
    private ButtonWidget pay;
    private boolean confirming;
    TransferScreen(){super(Text.literal("Перевод"));}
    @Override protected void init(){
        int x=width/2-116,y=height/2-90;
        confirming=false;
        name=addDrawableChild(new TextFieldWidget(textRenderer,x+12,y+48,208,20,Text.literal("Ник")));
        name.setMaxLength(16);name.setTextPredicate(v->v.matches("[A-Za-z0-9_]*"));
        amount=addDrawableChild(new TextFieldWidget(textRenderer,x+12,y+90,208,20,Text.literal("Сумма")));
        amount.setMaxLength(7);amount.setTextPredicate(v->v.matches("[0-9]*"));
        pay=addDrawableChild(ButtonWidget.builder(Text.literal("Далее"),b->{
            if(!confirming){
                confirming=true;name.setEditable(false);amount.setEditable(false);
                b.setMessage(Text.literal("Подтвердить"));return;
            }
            client.getNetworkHandler().sendChatCommand("worldbank send "+name.getText()+" "+amount.getText());
            close();
        }).dimensions(x+12,y+147,116,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Отмена"),b->client.setScreen(new LifeScreen())).dimensions(x+135,y+147,85,20).build());
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void tick(){if(WorldClient.status==null||WorldClient.status.phoneCharge()<=0)close();}
    @Override public void renderBackground(DrawContext g,int mx,int my,float delta){}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        int x=width/2-116,y=height/2-90;
        long balance=WorldClient.status==null?0:WorldClient.status.card();
        int sum=amount.getText().isEmpty()?0:Integer.parseInt(amount.getText());
        pay.active=sum>0&&sum<=balance&&sum<=1000000&&!name.getText().isBlank();
        g.fill(x,y,x+232,y+180,0xff152a39);
        g.drawText(textRenderer,"На карте  "+balance+" ₴",x+12,y+12,0xff87ded2,false);
        g.drawText(textRenderer,"Ник игрока в сети",x+12,y+34,-1,false);
        g.drawText(textRenderer,"Сумма в гривнах",x+12,y+76,-1,false);
        g.drawText(textRenderer,confirming?"Проверь получателя и сумму":sum>balance?"Недостаточно средств":"Лимит перевода 1 000 000 ₴",x+12,y+122,0xfff6c187,false);
        super.render(g,mx,my,delta);
    }
}
