package world.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import world.life.LifeState;
import world.net.WorldPackets.Skills;

final class SkillScreen extends Screen {
    private static final String[] names={"Технологии","Творчество","Общение","Подготовка","Профессии","Финансы"};
    private static final String[] deeds={"Покупай детали и завершай монтаж","Публикуй видео и клипы","Улучшай отношения в разговорах","Завершай подходы на тренажёре","Завершай подработки","Полностью погашай задолженность"};
    private static final String[] rewards={"с быстрее монтаж","% просмотров"," к снижению скуки"," к запасу энергии"," ₴ за подработку","% скидки в телефоне"};
    private static final int[] steps={3,8,20,40},amounts={1,3,1,10,10,2};
    private static final int[] colors={0xff67c1ee,0xffca97f9,0xfff08d9c,0xff7bdeb5,0xffefc474,0xffaabbe4};
    private final Skills data;
    private int branch=0,level=0;
    SkillScreen(Skills data){super(Text.literal("Навыки"));this.data=data;}
    private int span(){return Math.min(width-20,400);}
    private int left(){return (width-span())/2;}
    private int top(){return (height-224)/2;}
    private int column(int i){return left()+100+(span()-126)*i/3;}
    private void circle(DrawContext g,int a,int b,int r,int color){
        for(int i=-r;i<=r;i++){
            int dx=(int)Math.sqrt(r*r-i*i);
            g.fill(a-dx,b+i,a+dx+1,b+i+1,color);
        }
    }
    @Override public boolean mouseClicked(double x,double y,int key){
        for(int i=0;i<6;i++)if(Math.abs(y-top()-36-i*23)<=10){
            branch=i;level=Math.min(3,LifeState.rank(data.xp()[i]));
            for(int j=0;j<4;j++)if(Math.abs(x-column(j))<=14)level=j;
            return true;
        }
        return false;
    }
    @Override public void renderBackground(DrawContext g,int mx,int my,float delta){}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        int x=left(),y=top(),w=span();
        g.fill(0,0,width,height,0xbd06111c);
        g.fill(x,y,x+w,y+224,0xff13202e);
        g.drawText(textRenderer,"Навыки   /   Выбери ступень",x+10,y+9,0xffd8e9ef,false);
        for(int i=0;i<6;i++){
            int a=y+36+i*23,c=colors[i],rank=LifeState.rank(data.xp()[i]);
            if(i==branch)g.fill(x+4,a-11,x+w-4,a+11,0xff203447);
            g.drawText(textRenderer,names[i],x+10,a-4,c,false);
            g.fill(column(0),a-1,column(3),a+1,0xff475768);
            if(rank>1)g.fill(column(0),a-1,column(rank-1),a+1,c);
            for(int j=0;j<4;j++){
                int b=column(j);
                if(i==branch&&j==level)circle(g,b,a,11,-1);
                circle(g,b,a,9,j<rank?c:0xff43536a);
                circle(g,b,a,7,0xff182639);
                g.drawCenteredTextWithShadow(textRenderer,""+(j+1),b,a-4,j<rank?c:0xffabb8c4);
            }
        }
        int xp=data.xp()[branch];
        g.drawText(textRenderer,deeds[branch],x+10,y+168,-1,false);
        g.drawText(textRenderer,"Опыт "+xp+" / "+steps[level]+"    "+(xp>=steps[level]?"Открыто":"Закрыто"),x+10,y+182,colors[branch],false);
        g.drawText(textRenderer,"+"+(level+1)*amounts[branch]+rewards[branch],x+10,y+196,0xffbbd6e4,false);
        if(branch==4){
            int job=(int)((System.currentTimeMillis()/2500)%12);
            g.drawText(textRenderer,LifeScreen.jobs[job]+" • "+data.jobs()[job],x+10,y+209,0xffabc1cb,false);
        }
    }
}
