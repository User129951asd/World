package world.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import world.net.WorldPackets.Status;
import java.util.Locale;

final class LifeScreen extends Screen {
    static final String[] apps={"Профиль","Календарь","Банк","Гайды","Работа","Магазин","Видео","Клипы","Навыки"};
    static final String[] days={"Пн","Вт","Ср","Чт","Пт","Сб","Вс"};
    static final String[] jobs={"Кассир","Дворник","Курьер","Грузчик","Бариста","Повар","Электрик","Сборщик","Мастер","Кладовщик","Садовник","Офис"};
    static final int[] colors={0xff4169ae,0xffb6535b,0xff23876d,0xff9564ad,0xffb47736,0xff34809d,0xffbd4251,0xff565396,0xff3b897a};
    private int page=-1,x,y,h;
    private boolean charging;
    LifeScreen(int page){this();this.page=page;}
    LifeScreen(){super(Text.literal("Телефон"));}
    boolean isPhone(){return true;}
    boolean isCharging(){return charging;}
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext g,int mx,int my,float d){}
    @Override protected void init(){h=Math.min(254,height-8);x=width-164;y=height-h-4;}
    private void label(DrawContext g,String s,int a,int b,int c){g.drawText(textRenderer,s,x+a,y+b,c,false);}
    private void line(DrawContext g,String s,int i){label(g,s,10,45+i*14,0xffd6e4ef);}
    private void button(DrawContext g,String s,int i){
        int top=y+44+21*i;
        g.fill(x+8,top,x+148,top+19,0xff29526a);
        label(g,s,12,top-y+5,-1);
    }
    private boolean inside(Status s){
        var p=client.player;
        return p!=null&&p.getWorld().getRegistryKey().equals(net.minecraft.world.World.OVERWORLD)&&s.homeOwned()
            &&p.getBlockX()>s.homeX()&&p.getBlockX()<s.homeX()+7&&p.getBlockZ()>s.homeZ()&&p.getBlockZ()<s.homeZ()+7
            &&p.getBlockY()>s.homeY()&&p.getBlockY()<s.homeY()+4;
    }
    @Override public void render(DrawContext g,int mx,int my,float delta){
        var s=WorldClient.status;if(s==null)return;
        if(!inside(s))charging=false;
        g.fill(x+4,y,x+152,y+h,0xff080d14);
        g.fill(x,y+5,x+156,y+h-5,0xff080d14);
        g.fillGradient(x+4,y+5,x+152,y+h-5,0xff11293f,0xff43355e);
        String time=String.format(Locale.ROOT,"%02d:%02d",s.minute()/60,s.minute()%60);
        label(g,time,10,10,-1);
        label(g,(charging?"+ ":"")+(s.phoneCharge()+8)/9+"%",110,10,0xff97dfc5);
        if(s.phoneCharge()==0){line(g,"Телефон разряжен",1);line(g,"Заряди его дома",3);}
        else if(page<0){
            label(g,days[(int)(s.day()%7)]+"  /  День "+(s.day()+1),10,27,0xffbcd5df);
            label(g,"Каталог",104,27,-1);
            
            for(int i=0;i<9;i++){
                int a=x+26+i%3*51,b=y+47+i/3*43;
                if((i==6||i==7)&&(s.installed()&(1<<(i-6)))==0){
                    g.drawCenteredTextWithShadow(textRenderer,"+",a,b+8,0xff97dfc5);
                    g.drawCenteredTextWithShadow(textRenderer,apps[i],a,b+27,0xffbcc9d8);
                    continue;
                }
                g.fill(a-11,b,a+11,b+24,colors[i]);
                g.fill(a-13,b+2,a+13,b+22,colors[i]);
                g.drawCenteredTextWithShadow(textRenderer,apps[i].substring(0,1),a,b+8,-1);
                g.drawCenteredTextWithShadow(textRenderer,apps[i],a,b+27,-1);
            }
        }else{
            label(g,page==9?"Игры":page==10?"Дом и мебель":apps[page],10,27,0xffa6f2d6);
            switch(page){
                case 0->{line(g,s.name(),0);line(g,"Возраст "+s.age(),1);line(g,"Энергия "+s.energy(),3);line(g,"Скука "+s.boredom(),4);
                    line(g,s.homeOwned()?"Дом  "+s.homeX()+" / "+s.homeZ():"Нет жилья",6);button(g,"Дом и мебель",5);}
                case 1->{for(int i=0;i<7;i++)line(g,days[i]+"   "+(s.day()/7*7+i+1)+(i==s.day()%7?"   Сегодня":""),i);}
                case 2->{button(g,"Открыть счёт",0);button(g,"Внести 500",1);button(g,"Снять 500",2);button(g,"Оплатить долг",3);
                    button(g,"Перевести игроку",4);button(g,"История операций",5);line(g,"Карта "+s.card()+" ₴",9);line(g,"Долг "+s.debt()+" ₴",10);}
                case 3->{String[] tips={"ПКМ по жителю для","знакомства. Работа","доступна в телефоне.","На задание 90 секунд.","Допустимы 2 ошибки.","Сон вернёт энергию.","Налог раз в неделю.","Зарядка только дома."};
                    for(int i=0;i<tips.length;i++)line(g,tips[i],i);}
                case 4->{button(g,"Трудовой договор",6);for(int i=0;i<12;i++){int a=x+6+i/6*73,b=y+44+i%6*21;g.fill(a,b,a+71,b+19,0xff29526a);g.drawCenteredTextWithShadow(textRenderer,jobs[i],a+35,b+5,-1);}}
                case 5->{String[] items={"Хлеб 35","Кофе 65","Батончик 45","Энергетик 80","ПК 12000","Редактор 400"};
                    for(int i=0;i<6;i++)button(g,items[i]+" ₴",i);button(g,"Стол ПК 350 ₴",6);button(g,"Тренажёр 900 ₴",7);}
                case 6,7->{button(g,"Смотреть ленту",0);button(g,"Снять обзор",1);button(g,"Снять влог",2);button(g,"Снять урок",3);button(g,"Мой канал",4);}
                case 8->button(g,"Древо навыков",0);
                case 10->{String[] lines={"Окна 160","Пол 380","Стены 520","Крыша 420","Кресло 650","Стол 900","Лампа 450"};for(int j=0;j<7;j++)button(g,lines[j]+" ₴",j);}
                case 9->{for(int i=0;i<3;i++)button(g,Arcade.titles[i],i);}
            }
        }
        if(page<0&&s.phoneCharge()>0)label(g,"Чаты",116,h-36,-1);
        if(page!=5||s.phoneCharge()==0)label(g,charging?"Отключить":inside(s)?"Зарядить":"Зарядка дома",10,h-36,inside(s)?0xff99eacf:0xffa1aaba);
        label(g,"Назад",10,h-19,-1);label(g,"Домой",105,h-19,-1);
    }
    @Override public boolean mouseClicked(double mx,double my,int key){
        int a=(int)mx-x,b=(int)my-y;
        var s=WorldClient.status;
        if(s==null||a<0||a>=156||b<0||b>=h)return false;
        if(page==5&&b>=191&&b<210&&s.phoneCharge()>0){client.getNetworkHandler().sendChatCommand("life 5 7");close();return true;}
        if(b>=h-24){if(page<0&&a<78)close();else page=-1;return true;}
        if(b>=h-41){if(page<0&&a>=108&&s.phoneCharge()>0){if((s.installed()&4)==0)CatalogScreen.request(2,0,"");
            else client.getNetworkHandler().sendChatCommand("inbox 0 0");return true;}if(inside(s))charging=!charging;return true;}
        if(page<0&&b>=22&&b<44&&s.phoneCharge()>0){
            if(a>=93)client.setScreen(new CatalogScreen(s.installed(),s.capacity()));
            return true;
        }
        if(s.phoneCharge()==0||b<44)return true;
        if(page<0){int i=(b-44)/43*3+Math.min(a/51,2);if((i==6||i==7)&&(s.installed()&(1<<(i-6)))==0)CatalogScreen.request(i-6,0,"");else if(i<9)page=i;return true;}
        int i=(b-44)/21;
        if(page==0&&i==5){page=10;return true;}
        if(page==10){if(i<7){client.getNetworkHandler().sendChatCommand("homecare "+i);close();}return true;}
        if(page>=9){
            if(i<3&&page==9)CatalogScreen.request(i+3,0,"");
            return true;
        }
        if(page==2&&i==4){client.setScreen(new TransferScreen());return true;}
        if(page==2&&i==5){client.getNetworkHandler().sendChatCommand("worldbank history");close();return true;}
        if(page==2&&i>5)return true;
        if(page==2&&i==3){
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new world.net.WorldPackets.Repay(Long.MAX_VALUE));return true;
        }
        if(page==4&&i==6){client.getNetworkHandler().sendChatCommand("employment 0");return true;}
        if(page==4&&i>=6)return true;
        if(page==4&&a>=78)i+=6;
        if(page==2||page>=4){
            client.getNetworkHandler().sendChatCommand("life "+page+" "+i);
            close();
        }
        return true;
    }
}
