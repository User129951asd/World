package world.life;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import static world.life.ShiftGame.Outcome.*;

class ShiftTest {
    @Test void allProfessions(){
        for(int job=0;job<12;job++)for(int seed=0;seed<20;seed++){
            ShiftGame game=new ShiftGame(job,0,new Random(seed));
            long now=0;
            for(int step=0;step<300;step++){
                var v=game.view();
                List<String> options=Arrays.asList(v.labels());
                String prompt=v.prompt(),detail=v.detail();
                int i=switch(job){
                    case 0->{
                        int amount=100-Integer.parseInt(prompt.split("Чек ")[1].split(" ")[0])-Integer.parseInt(detail.split(" ")[1]);
                        int k=5;while(Integer.parseInt(options.get(k))>amount)k--;yield k;
                    }
                    case 1->options.indexOf("Мусор");
                    case 2->{int p=options.indexOf("Ты"),t=options.indexOf("Дверь");yield p/4!=t/4?p+4*Integer.signum(t-p):p+Integer.signum(t-p);}
                    case 3->List.of("Стекло","Молоко","Одежда","Растворитель","Посуда","Йогурт","Книги","Краска").indexOf(prompt.split(" • ")[1])%4;
                    case 4->options.indexOf(detail.split(" › ")[v.done()]);
                    case 5->{now+=20*Integer.parseInt(prompt.split(" ")[3]);yield 0;}
                    case 6->options.indexOf(detail.split(": ")[1]);
                    case 7->v.done()==2||prompt.contains("B650")?1:0;
                    case 8->List.of("Ошибки","Нет","Диск","Вентилятор","Матрица","Перебит").indexOf(prompt.split(" ")[0]);
                    case 9->options.indexOf(prompt.substring(prompt.length()-2));
                    case 10->options.indexOf("Сухо");
                    default->detail.split(" ")[2].equals(detail.substring(detail.length()-5))?0:1;
                };
                var outcome=game.click(v.nonce(),i,now);
                assertEquals(IGNORE,game.click(v.nonce(),i,now));
                if(outcome==PAID)break;
                assertEquals(CONTINUE,outcome,"job "+job+" seed "+seed);
                assertTrue(step<299);
            }
        }
    }
    @Test void expirationAndErrors(){
        var game=new ShiftGame(5,0,new Random(1));
        assertEquals(FAIL,game.click(game.view().nonce(),0,1801));
        var other=new ShiftGame(5,0,new Random(2));
        for(int i=0;i<3;i++)assertEquals(i==2?FAIL:CONTINUE,other.click(other.view().nonce(),0,0));
    }
}
