package world.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import world.net.WorldPackets;

import java.util.Locale;

final class LifeScreen extends Screen {
    enum Page{PROFILE,GUIDE,CALENDAR,FINANCE}
    private static final String[] DAYS={"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота","Воскресенье"};
    private Page page;
    private ButtonWidget pay,charge;
    private final boolean phone;
    private boolean charging;
    LifeScreen(Page page){this(page,false);}
    LifeScreen(Page page,boolean phone){super(Text.literal("World"));this.page=page;this.phone=phone;}
    boolean isPhone(){return phone;}
    boolean isCharging(){return charging;}
    int panelWidth(){return Math.min(370,width-16);}
    int panelHeight(){return Math.min(215,height-12);}
    int left(){return (width-panelWidth())/2;}
    int top(){return (height-panelHeight())/2;}
    @Override protected void init(){
        int x=left(),y=top(),w=panelWidth(),tabWidth=(w-20)/4;
        String[] names={"Персонаж","Гайды","Календарь","Финансы"};
        for(int i=0;i<4;i++){
            Page p=Page.values()[i];
            ButtonWidget b=addDrawableChild(ButtonWidget.builder(Text.literal(names[i]),button->{page=p;clearAndInit();})
                    .dimensions(x+10+i*tabWidth,y+27,tabWidth-3,20).build());
            b.active=page!=p;
        }
        if(page==Page.FINANCE){
            pay=addDrawableChild(ButtonWidget.builder(Text.literal("Погасить задолженность"),b->{
                var s=WorldClient.status;
                if(s!=null&&s.debt()>0&&ClientPlayNetworking.canSend(WorldPackets.Repay.ID))
                    ClientPlayNetworking.send(new WorldPackets.Repay(Math.min(s.debt(),s.cash()+s.card())));
            }).dimensions(x+12,y+panelHeight()-31,w-24,20).build());
        } else pay=null;
        if(phone&&page==Page.CALENDAR){
            charge=addDrawableChild(ButtonWidget.builder(Text.literal(charging?"Отключить зарядку":"Зарядить дома"),b->{
                charging=!charging;b.setMessage(Text.literal(charging?"Отключить зарядку":"Зарядить дома"));
            }).dimensions(x+w-139,y+panelHeight()-27,127,19).build());
        }else charge=null;
    }
    @Override public void render(DrawContext g,int mouseX,int mouseY,float delta){
        g.fill(0,0,width,height,0x8c0a1018);
        int x=left(),y=top(),w=panelWidth(),h=panelHeight();
        g.fill(x,y,x+w,y+h,0xff18242e);
        g.fill(x,y,x+w,y+3,0xff6cbaac);
        g.drawText(textRenderer,"WORLD",x+12,y+11,0xff80c7b7,false);
        var s=WorldClient.status;
        if(s!=null){
            if(phone){
                String battery="Телефон • "+Math.max(0,s.phoneCharge()*100/900)+"%";
                g.drawText(textRenderer,battery,x+w-12-textRenderer.getWidth(battery),y+11,0xff80c7b7,false);
            }
            int c=x+15, a=y+59;
            switch(page){
                case PROFILE->{
                    heading(g,s.name(),c,a);
                    line(g,"Возраст: "+s.age()+" лет   •   "+(s.sex().equals("male")?"Мужчина":"Женщина"),c,a+17);
                    line(g,"Энергия: "+s.energy()+"/"+s.maxEnergy(),c,a+34);
                    line(g,"Скука: "+s.boredom()+"/100",c,a+49);
                    line(g,s.homeOwned()?"Дом: "+s.homeX()+", "+s.homeY()+", "+s.homeZ():"Своего жилья нет",c,a+66);
                    line(g,"Баланс: "+money(s.cash()+s.card()),c,a+83);
                }
                case GUIDE->{
                    heading(g,"Первые шаги",c,a);
                    line(g,"Отдыхай на кровати для восстановления энергии.",c,a+18);
                    line(g,"Долгая ходьба понемногу расходует энергию.",c,a+33);
                    line(g,"Телефон открывается правой кнопкой мыши.",c,a+48);
                    line(g,"В календаре видны дата и время мира.",c,a+63);
                    line(g,"Налог на дом начисляется каждую неделю.",c,a+78);
                    line(g,"/world home — адрес дома или поиск участка.",c,a+93);
                    line(g,"F8 — меню. Остальные механики в разработке.",c,a+108);
                }
                case CALENDAR->{
                    if(phone&&s.phoneCharge()<=0){
                        heading(g,"Телефон разряжен",c,a);
                        line(g,"Вернись домой и подключи зарядку.",c,a+20);
                        break;
                    }
                    int weekday=(int)Math.floorMod(s.day(),7L);
                    heading(g,DAYS[weekday]+", день "+(s.day()+1),c,a);
                    String time=String.format(Locale.ROOT,"%02d:%02d",s.minute()/60,s.minute()%60);
                    g.drawText(textRenderer,time,c,a+18,0xff80c7b7,false);
                    int tw=(w-30)/7;
                    String[] shortNames={"Пн","Вт","Ср","Чт","Пт","Сб","Вс"};
                    long start=s.day()-weekday;
                    for(int i=0;i<7;i++){
                        int xx=c+i*tw;
                        g.fill(xx,a+44,xx+tw-3,a+86,i==weekday?0xff397d72:0xff263844);
                        g.drawCenteredTextWithShadow(textRenderer,shortNames[i],xx+(tw-3)/2,a+50,0xffe1e6ed);
                        g.drawCenteredTextWithShadow(textRenderer,Long.toString(start+i+1),xx+(tw-3)/2,a+66,0xffe1e6ed);
                    }
                    line(g,"Неделя "+(s.day()/7+1),c,a+100);
                }
                case FINANCE->{
                    heading(g,"Баланс и обязательства",c,a);
                    line(g,"Наличные: "+money(s.cash()),c,a+17);
                    line(g,"Карта: "+money(s.card()),c,a+32);
                    line(g,"Всего: "+money(s.cash()+s.card()),c,a+47);
                    g.drawText(textRenderer,"Долг: "+money(s.debt()),c,a+62,s.debt()>0?0xffffa881:0xff9bca97,false);
                    if(s.confiscationDay()>=0)line(g,"Конфискация после дня "+(s.confiscationDay()+1),c,a+77);
                    if(pay!=null)pay.active=s.debt()>0&&s.cash()+s.card()>0;
                }
            }
        }
        super.render(g,mouseX,mouseY,delta);
    }
    private void heading(DrawContext g,String t,int x,int y){g.drawText(textRenderer,t,x,y,0xfff3f5f8,false);}
    private void line(DrawContext g,String t,int x,int y){g.drawText(textRenderer,t,x,y,0xffb9c6d0,false);}
    private static String money(long x){return String.format(Locale.ROOT,"%,d",x).replace(',',' ')+" ₴";}
    @Override public boolean shouldPause(){return false;}
}
