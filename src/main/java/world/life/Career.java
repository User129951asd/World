package world.life;

public final class Career {
    public int job=-1,worked,misses,steps,grade;
    public long firstDay=-1,lastDay=-1,shiftDay=-1,completed=-1,leave=-1,eligible,owed,payDay=-1,lastVacation=-10;
    public static int start(int job){return 7+job%5;}
    public static int end(int job){return start(job)+8;}
    public static int wage(int job,int grade){return 520+job*45+grade*120;}
    public static boolean weekday(long day){return Math.floorMod(day,7)<5;}
    public boolean scheduled(long day){return job>=0&&day>=firstDay&&weekday(day)&&leave!=day;}
    public boolean available(long day,int hour){
        return scheduled(day)&&completed!=day&&hour>=start(job)&&hour<end(job);
    }
    public String hire(int index,long day,int hour){
        if(index<0||index>=12||job>=0)return "Сначала закрой текущий договор";
        if(day<eligible)return "После увольнения нужно подождать два дня";
        job=index;firstDay=day+(hour>=end(job)-1?1:0);lastDay=day;steps=worked=grade=misses=0;
        return "Договор оформлен";
    }
    public String vacation(long day){
        if(job<0||!scheduled(day)||completed==day||shiftDay==day)return "Сегодня нет доступной смены";
        if(day-lastVacation<7)return "Выходной доступен раз в неделю";
        leave=lastVacation=day;return "Сегодня выходной";
    }
    public String quit(long day){
        job=-1;shiftDay=-1;steps=0;eligible=day+2;
        return "Договор закрыт. Новый найм через два дня";
    }
    public long settle(LifeState s,long day){
        if(owed<=0||day<payDay)return 0;
        long amount=owed;owed=0;payDay=-1;
        if(s.account)s.card+=amount;else s.cash+=amount;
        return amount;
    }
    /** Only a day seen online can count as missed. */
    public String advance(LifeState s,long day){
        long paid=settle(s,day);
        String report=paid==0?"":"Зарплата +"+paid+" ₴";
        if(lastDay>=0&&day>lastDay&&scheduled(lastDay)&&completed!=lastDay){
            misses++;
            if(misses>=3)report+=" Увольнение за пропуски. "+quit(day);
            else report+=" Пропуск смены "+misses+"/3";
        }
        if(day>lastDay){lastDay=day;steps=0;shiftDay=-1;}
        return report.trim();
    }
    public String credit(LifeState s,int profession,long day,int hour){
        if(job!=profession||!available(day,hour))return "";
        shiftDay=day;
        if(++steps<3)return "Смена "+steps+"/3";
        completed=day;misses=0;worked++;
        int amount=wage(job,grade);
        String result;
        if(job%2==0){
            if(s.account)s.card+=amount;else s.cash+=amount;
            result="Смена закрыта. +"+amount+" ₴";
        }else{
            owed+=amount;
            if(payDay<0)payDay=day+2;
            result="Начислено "+amount+" ₴. Выплата в день "+(payDay+1);
        }
        if(worked%4==0&&grade<5){grade++;result+=" • Повышение до "+(grade+1)+" уровня";}
        return result;
    }
}
