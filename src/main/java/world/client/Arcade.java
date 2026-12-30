package world.client;

import java.util.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

final class Arcade extends Screen {
    static final String[] titles={"Парные карты","Сигнал","По порядку","Цепочка","Лампы","Сумма"};
    final int game;
    final Random rng=new Random();
    int[] board=new int[16];
    int left,top,first=-1,second=-1,wait,progress,target;
    String result="";
    Arcade(int game){
        super(Text.literal(titles[game]));
        this.game=game;
        reset();
    }
    void reset(){
        first=second=-1;wait=progress=0;result="";
        List<Integer> deck=new ArrayList<>();
        for(int i=0;i<16;i++)deck.add(game==0?i/2+1:i+1);
        Collections.shuffle(deck,rng);
        for(int i=0;i<16;i++)board[i]=deck.get(i);
        target=rng.nextInt(16);
        if(game==3)wait=80;
        if(game==4){
            Arrays.fill(board,0);
            for(int i=0;i<5;i++)toggle(rng.nextInt(16));
        }
        if(game==5)target=17;
    }
    void toggle(int i){
        for(int j=0;j<16;j++)if(Math.abs(j%4-i%4)+Math.abs(j/4-i/4)<=1)board[j]^=1;
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext g,int mx,int my,float d){}
    @Override public void tick(){
        if(wait>0&&--wait==0&&game==0)first=second=-1;
        if(game>=3&&client.player!=null&&client.player.age%20==0)client.getNetworkHandler().sendChatCommand("workstation 1");
        if(game<3&&client.player!=null&&client.player.age%20==0){
            if(WorldClient.status==null||WorldClient.status.phoneCharge()<=0){close();return;}
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new world.net.WorldPackets.PhoneUse(false));
        }
    }
    @Override public void render(DrawContext g,int mx,int my,float delta){
        left=width-180;top=height-207;
        g.fill(left,top,left+174,top+201,0xff112134);
        g.drawCenteredTextWithShadow(textRenderer,titles[game],left+87,top+10,0xff95dbcb);
        String tip=switch(game){
            case 0->"Открой одинаковые";
            case 1->"Поймай 10 огней";
            case 2->"Найди "+(progress+1);
            case 3->wait>0?"Запомни числа":"Где "+(progress+1)+"?";
            case 4->"Погаси все лампы";
            default->"Выбери пару на 17";
        };
        g.drawCenteredTextWithShadow(textRenderer,tip,left+87,top+26,-1);
        for(int i=0;i<16;i++){
            int x=left+23+i%4*33,y=top+44+i/4*33;
            boolean lit=game==1?i==target:game==4?board[i]==1:first==i||second==i;
            g.fill(x,y,x+30,y+30,lit?0xff258b82:0xff33435d);
            String n=game==1||game==4||board[i]==0?"":game==0&&!lit||game==3&&wait==0?"?":""+board[i];
            g.drawCenteredTextWithShadow(textRenderer,n,x+15,y+11,-1);
        }
        g.drawCenteredTextWithShadow(textRenderer,result.isEmpty()?"Счёт "+progress:result+" • ещё раз",left+87,top+181,-1);
    }
    @Override public boolean mouseClicked(double mx,double my,int key){
        if(!result.isEmpty()){reset();return true;}
        int a=(int)mx-left-23,b=(int)my-top-44;
        if(wait>0||a<0||a>=132||b<0||b>=132)return false;
        int i=a/33+b/33*4;
        if(game==4){toggle(i);progress++;if(Arrays.stream(board).sum()==0)result="Победа";}
        else if(game==1){
            if(i==target){progress++;target=(target+1+rng.nextInt(15))%16;}else progress=0;
            if(progress==10)result="Победа";
        }else if(board[i]!=0){
            if(game==2||game==3){
                if(board[i]==progress+1){board[i]=0;if(++progress==16)result="Победа";}
                else if(game==3)result="Ошибка";
            }else if(first<0)first=i;
            else if(i!=first){
                if(game==0?board[i]==board[first]:board[i]+board[first]==17){
                    board[i]=board[first]=0;first=-1;if(++progress==8)result="Победа";
                }else{second=i;wait=14;}
            }
        }
        return true;
    }
}
