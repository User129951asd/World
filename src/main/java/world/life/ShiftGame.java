package world.life;

import java.util.*;

/** One server-owned order. Client can only click a visible option with its current nonce. */
public final class ShiftGame {
    public record View(int job,int nonce,String prompt,String detail,String[] labels,int done,int goal,int errors){}
    private static final String[] INGREDIENTS={"Эспрессо","Молоко","Лёд","Сироп","Вода","Пена"};
    private static final String[] PARTS={"ОЗУ","Блок питания","SSD","Кулер","Монитор","Кабель"};
    private static final String[] SYMPTOMS={"Ошибки проверки памяти","Нет питания даже на стенде","Диск не виден в BIOS","Вентилятор ЦП заклинил","Матрица разбита","Перебит провод HDMI"};
    private static final String[] BINS={"Хрупкое","Холод","Обычное","Опасное"};
    private static final String[] LOADS={"Стекло","Молоко","Одежда","Растворитель","Посуда","Йогурт","Книги","Краска"};
    private static final String[] BOARD={"A520","B550","B650"};
    private static final int[] MONEY={1,2,5,10,20,50};
    private final Random r;
    public final int job;
    private final long expires;
    private int nonce,done,goal,errors,answer,target,value,position,phase;
    private long start;
    private boolean ended;
    private String prompt="",detail="";
    private String[] labels={};
    private final int[] tiles=new int[12];
    private int[] recipe;
    public ShiftGame(int job,long now,Random random){
        this.job=job;r=random;expires=now+1800;start=now;nonce=r.nextInt(1000000);
        goal=switch(job){case 0,5,7->3;case 1,10->6;case 2->3;case 4->4;default->5;};
        if(job==1||job==10){
            while(value<goal){int i=r.nextInt(12);if(tiles[i]==0){tiles[i]=1;value++;}}
        }
        if(job==4){
            recipe=new int[]{0,1,2,3,4,5};
            for(int i=5;i>0;i--){int j=r.nextInt(i+1),n=recipe[j];recipe[j]=recipe[i];recipe[i]=n;}
        }
        next(now);
    }
    public View view(){return new View(job,nonce,prompt,detail,labels.clone(),done,goal,errors);}
    private void next(long now){
        switch(job){
            case 0->{
                target=12+r.nextInt(75);value=0;
                prompt="Выдай сдачу с 100 ₴. Чек "+(100-target)+" ₴";
                labels=new String[]{"1","2","5","10","20","50"};detail="Выдано 0 ₴";
            }
            case 1,10->{
                labels=new String[12];
                prompt=job==1?"Убери мусор, сохрани цветы":"Полей только сухие грядки";
                detail="Выбери участок";
                for(int j=0;j<12;j++)labels[j]=tiles[j]==2?"Готово":job==1?(tiles[j]==1?"Мусор":"Цветы"):(tiles[j]==1?"Сухо":"Влажно");
            }
            case 2->{
                do{target=r.nextInt(12);}while(position==target);
                prompt="Доставь посылку к двери";
                detail="Переходи в соседнюю клетку по горизонтали или вертикали";
                route();
            }
            case 3->{answer=r.nextInt(8);prompt="Распредели груз • "+LOADS[answer];labels=BINS;answer%=4;detail="Выбери зону хранения";}
            case 4->{
                prompt="Приготовь заказ по порядку";labels=INGREDIENTS;
                detail=String.join(" › ",Arrays.stream(recipe).limit(4).mapToObj(i->INGREDIENTS[i]).toList());
                answer=recipe[done];
            }
            case 5->{start=now;target=3+r.nextInt(4);prompt="Сними блюдо через "+target+" с";labels=new String[]{"Снять с огня"};detail="Допуск от "+target+" до "+(target+2)+" с. Следи за таймером.";}
            case 6->{
                labels=new String[]{"Красный","Синий","Зелёный","Жёлтый","Белый","Чёрный"};
                List<String> colors=Arrays.asList(labels);Collections.shuffle(colors,r);
                answer=r.nextInt(6);prompt="Соедини контакт №"+(done+1);detail="Нужен провод: "+labels[answer];
            }
            case 7->{
                if(done==0)target=r.nextInt(3);
                prompt="Плата "+BOARD[target]+" • "+new String[]{"процессор","память","блок питания для 465 Вт"}[done];
                labels=switch(done){case 0->new String[]{"Ryzen 5600","Ryzen 7600"};case 1->new String[]{"DDR4","DDR5"};default->new String[]{"400 Вт","550 Вт"};};
                answer=done==2||target==2?1:0;detail="Подбери совместимую деталь";
            }
            case 8->{answer=r.nextInt(6);prompt=SYMPTOMS[answer];labels=PARTS;detail="Что нужно заменить?";}
            case 9->{
                answer=r.nextInt(12);labels=new String[12];
                for(int j=0;j<12;j++)labels[j]=""+(char)('A'+j/4)+(1+j%4);
                prompt="Найди ячейку "+labels[answer];detail="Отсканируй нужную полку";
                Collections.shuffle(Arrays.asList(labels),r);answer=Arrays.asList(labels).indexOf(prompt.substring(prompt.length()-2));
            }
            case 11->{
                int a=10000+r.nextInt(80000),b=r.nextBoolean()?a:a+1+r.nextInt(8);
                prompt="Сверь номер договора";detail="В реестре "+a+"    В заявке "+b;
                labels=new String[]{"Подтвердить","Вернуть на проверку"};answer=a==b?0:1;
            }
            default->throw new IllegalArgumentException("Unknown job");
        }
    }
    private void route(){
        labels=new String[12];Arrays.fill(labels,"·");labels[position]="Ты";labels[target]="Дверь";
    }
    public enum Outcome{IGNORE,CONTINUE,FAIL,PAID}
    public Outcome click(int token,int i,long now){
        if(ended||nonce!=token||i<0||i>=labels.length)return Outcome.IGNORE;
        nonce++;
        if(now>expires||now<start){ended=true;return Outcome.FAIL;}
        boolean ok;
        switch(job){
            case 0->{
                value+=MONEY[i];detail="Выдано "+value+" ₴";
                if(value<target)return Outcome.CONTINUE;
                ok=value==target;
                if(!ok){value=0;detail="Слишком много. Выдано 0 ₴";}
            }
            case 1,10->{ok=tiles[i]==1;if(ok)tiles[i]=2;}
            case 2->{
                ok=Math.abs(i%4-position%4)+Math.abs(i/4-position/4)==1;
                if(ok){position=i;route();if(position!=target)return Outcome.CONTINUE;}
            }
            case 5->{ok=now-start>=target*20&&now-start<=(target+2)*20;start=now;}
            default->ok=i==answer;
        }
        if(!ok){
            if(++errors>=3){ended=true;return Outcome.FAIL;}
            return Outcome.CONTINUE;
        }
        if(++done==goal){ended=true;return Outcome.PAID;}
        next(now);return Outcome.CONTINUE;
    }
}
