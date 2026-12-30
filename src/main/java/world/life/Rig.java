package world.life;

import java.util.Arrays;

/** Persistent, per-character hardware locker. A terminal gives access to its user's build. */
public final class Rig {
    public static final String[] TYPES={"Плата","Процессор","Память","Видеокарта","Питание","Диск","Корпус","Кулер"};
    public static final String[][] PARTS={
        {"A520 • AM4","B550 • AM4","B650 • AM5"},
        {"Ryzen 3 3100","Ryzen 5 5600","Ryzen 5 7600"},
        {"8 ГБ DDR4","16 ГБ DDR4","32 ГБ DDR5"},
        {"GTX 1050 Ti","RTX 3060","RTX 4070 Ti"},
        {"400 Вт","550 Вт","750 Вт"},
        {"HDD 128 ГБ","SSD 256 ГБ","SSD 512 ГБ"},
        {"Mini Tower","Mid Tower","Full Tower"},
        {"Базовый","Башня","СЖО 240"}
    };
    public static final int[][] COST={{1800,3300,6200},{1700,4200,8100},{800,1600,3800},{2900,9400,26500},{850,1750,3400},{700,1000,1750},{900,1850,3600},{350,850,2400}};
    public static final String[] APPS={"Монтаж","Цепочка","Лампы","Сумма","Мессенджер"};
    public static final int[] SIZE={48,12,25,50,2};
    public int[] slots={-1,-1,-1,-1,-1,-1,-1,-1};
    public int owned,installed,exportQuality,experience;
    public long finish=-1;
    public boolean owns(int slot,int variant){return (owned&(1<<(slot*3+variant)))!=0;}
    public void starter(){
        for(int i=0;i<8;i++){owned|=1<<(3*i);slots[i]=0;}
    }
    public int capacity(){return slots[5]<0?0:128<<slots[5];}
    public int used(){
        int used=18;
        for(int i=0;i<SIZE.length;i++)if(has(i))used+=SIZE[i];
        return used;
    }
    public boolean has(int i){return (installed&(1<<i))!=0;}
    public int watts(){return 120+Math.max(0,slots[1])*30+new int[]{75,170,285}[Math.max(0,slots[3])];}
    public String fault(){
        for(int i=0;i<8;i++)if(slots[i]<0)return "Нужна деталь: "+TYPES[i];
        if((slots[0]==2)!=(slots[1]==2))return "Сокет процессора не подходит";
        if((slots[0]==2)!=(slots[2]==2))return "Проверь поколение DDR";
        if(slots[6]==0&&(slots[3]==2||slots[7]==2))return "Нужен корпус побольше";
        if(slots[1]==2&&slots[7]==0)return "Нужен более мощный кулер";
        if(watts()>new int[]{400,550,750}[slots[4]])return "Не хватает мощности БП";
        if(used()>capacity())return "Недостаточно места на диске";
        return "";
    }
    public int power(){return fault().isEmpty()?10+slots[1]*6+slots[3]*8+slots[2]*3+slots[5]*2:0;}
    public boolean running(long now){return finish>now;}
    public String buy(LifeState s,int code,long now){
        if(code<0||code>=24)return "Нет такой детали";
        int i=code/3,v=code%3;
        if(finish>=0)return "Сначала забери готовый ролик";
        if(slots[i]==v)return "Уже установлено";
        if(i==5&&used()>(128<<v))return "Сначала освободи место";
        if(!owns(i,v)&&!s.debit(COST[i][v]))return "Недостаточно денег";
        owned|=1<<code;slots[i]=v;
        if(power()>0)s.computer=true;
        return "Установлено: "+PARTS[i][v];
    }
    public String install(int i){
        if(i<0||i>=APPS.length||power()==0)return "Проверь сборку";
        if(i==0&&finish>=0)return "Идёт работа над видео";
        if(!has(i)&&used()+SIZE[i]>capacity())return "Мало места на диске";
        installed^=1<<i;
        return has(i)?"Установлено":"Удалено";
    }
    public String export(LifeState s,long now){
        if(power()==0||!has(0))return "Установи монтажную программу";
        if(exportQuality>0)return "Сначала опубликуй готовый материал";
        if(finish<0){
            if(s.energy<3)return "Нужно 3 энергии";
            s.energy-=3;finish=now+20L*Math.max(12,72-power()-Math.min(15,experience)-LifeState.rank(s.progress()[0]));
            return "Монтаж начат";
        }
        if(running(now))return "Осталось "+((finish-now+19)/20)+" с";
        finish=-1;exportQuality=25+power()+Math.min(20,experience++);
        return "Готово: +"+exportQuality+"% к следующему ролику";
    }
    public int apply(int views){
        int result=views+views*exportQuality/100;
        exportQuality=0;
        return result;
    }
}
