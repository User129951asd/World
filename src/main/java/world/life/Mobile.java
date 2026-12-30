package world.life;

public final class Mobile {
    public static final String[] TITLE={"Видео","Клипы","Чаты","Парные карты","Сигнал","По порядку"};
    public static final int[] SIZE={210,160,90,64,70,80};
    public static final int LIMIT=512;
    // Preserve access for existing saves. New characters start with system apps.
    public int installed=63;
    public boolean expanded=true;
    public String[] reviews=new String[6];
    public static int used(int mask){
        int size=0;
        for(int i=0;i<SIZE.length;i++)if((mask&(1<<i))!=0)size+=SIZE[i];
        return size;
    }
    public int capacity(){return expanded?1024:LIMIT;}
    public boolean has(int i){return i>=0&&i<SIZE.length&&(installed&(1<<i))!=0;}
    public String toggle(int i){
        if(i<0||i>=SIZE.length)return "Нет такого приложения";
        if(!has(i)&&used(installed)+SIZE[i]>capacity())return "Недостаточно памяти";
        installed^=1<<i;
        return has(i)?"Установлено":"Удалено. Данные сохранены";
    }
    public String expand(LifeState s){
        if(expanded)return "Карта памяти уже установлена";
        if(!s.debit(320))return "Недостаточно денег";
        expanded=true;return "Установлена карта памяти";
    }
}
