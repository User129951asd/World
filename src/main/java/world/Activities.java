package world;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.*;
import net.minecraft.util.*;
import world.life.*;
import java.util.*;
import java.util.function.Supplier;
import static net.minecraft.server.command.CommandManager.*;

final class Activities {
    private final Supplier<LifeStore> store;
    private final Map<UUID,ShiftGame> tasks=new HashMap<>();
    private final Random rand=new Random();
    private static final String[] jobs={"Кассир","Дворник","Курьер","Грузчик","Бариста","Повар","Электрик","Сборщик ПК","Мастер","Кладовщик","Садовник","Офис"};
    private static final String[] names={"Виктор","Лена","Аня","Лев","Ира","Саша","Никита","София","Марк","Олег","Лиза","Артём","Даша","Яна","Роман","Люба","Илья","Максим","Алина","Вероника"};
    private static final String[] moods={"Обожаю прогулки.","Сегодня много работы.","Люблю снимать видео.","Думаю обновить ПК."};
    private final Workstations workstations;
    Activities(Supplier<LifeStore> store,Workstations workstations){this.store=store;this.workstations=workstations;}
    private void say(ServerPlayerEntity p,String s){p.sendMessage(Text.literal(s),false);}
    void register(){
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("life")
            .then(argument("app",IntegerArgumentType.integer(2,8)).then(argument("slot",IntegerArgumentType.integer(0,11)).executes(ctx->{
                var p=ctx.getSource().getPlayerOrThrow();
                var s=store.get().get(p.getUuid());
                int app=IntegerArgumentType.getInteger(ctx,"app"),i=IntegerArgumentType.getInteger(ctx,"slot");
                if(!s.configured)return 0;
                if((!p.getMainHandStack().isOf(WorldMod.PHONE)&&!p.getOffHandStack().isOf(WorldMod.PHONE)||s.phoneChargeSeconds<=0))return 0;
                if((app==6||app==7)&&!s.mobile.has(app-6))return 0;
                run(p,s,app,i);
                store.get().save(p.getUuid());return 1;
            })))));
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("groceries")
            .then(argument("product",IntegerArgumentType.integer(0,3)).executes(ctx->{
                var p=ctx.getSource().getPlayerOrThrow();
                var s=store.get().get(p.getUuid());
                long hour=(p.getWorld().getTimeOfDay()/1000+6)%24;
                if(!s.configured||hour<7||hour>=22||p.getWorld().getEntitiesByClass(VillagerEntity.class,p.getBoundingBox().expand(5),
                    v->v.isAlive()&&v.getCommandTags().contains("world_grocer")&&p.canSee(v)).isEmpty())return 0;
                int i=IntegerArgumentType.getInteger(ctx,"product");
                if(!s.debit(new int[]{30,40,20,25}[i])){say(p,"Недостаточно средств.");return 0;}
                p.giveItemStack(new ItemStack(new Item[]{Items.BREAD,Items.APPLE,Items.POTATO,Items.CARROT}[i]));
                store.get().save(p.getUuid());return 1;
            }))));
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("talk")
            .then(argument("target",IntegerArgumentType.integer()).then(argument("choice",IntegerArgumentType.integer(0,6))
                .executes(ctx->talk(ctx.getSource().getPlayerOrThrow(),IntegerArgumentType.getInteger(ctx,"target"),IntegerArgumentType.getInteger(ctx,"choice")))))));
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("inbox")
            .then(argument("index",IntegerArgumentType.integer(0)).then(argument("reply",IntegerArgumentType.integer(0,3))
                .executes(ctx->inbox(ctx.getSource().getPlayerOrThrow(),IntegerArgumentType.getInteger(ctx,"index"),IntegerArgumentType.getInteger(ctx,"reply")))))));
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("employment")
            .then(argument("action",IntegerArgumentType.integer(0,14)).executes(ctx->employment(ctx.getSource().getPlayerOrThrow(),IntegerArgumentType.getInteger(ctx,"action"))))));
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h,server)->tasks.remove(h.player.getUuid()));
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("jobstep")
            .then(argument("token",IntegerArgumentType.integer(0)).then(argument("button",IntegerArgumentType.integer(0,11))
                .executes(ctx->step(ctx.getSource().getPlayerOrThrow(),IntegerArgumentType.getInteger(ctx,"token"),IntegerArgumentType.getInteger(ctx,"button")))))));
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("worldbank")
            .then(literal("history").executes(ctx->{
                var p=ctx.getSource().getPlayerOrThrow();
                var s=store.get().get(p.getUuid());
                if(!bankAccess(p,s))return 0;
                say(p,"Карта № "+Integer.toUnsignedString(p.getUuid().hashCode())+" • "+s.card+" ₴");
                s.ledger.forEach(line->say(p,line));return 1;
            }))
            .then(literal("send").then(argument("player",com.mojang.brigadier.arguments.StringArgumentType.word())
                .then(argument("amount",IntegerArgumentType.integer(1,1000000)).executes(ctx->{
                    var p=ctx.getSource().getPlayerOrThrow();
                    var s=store.get().get(p.getUuid());
                    if(!bankAccess(p,s))return 0;
                    String username=com.mojang.brigadier.arguments.StringArgumentType.getString(ctx,"player");
                    var other=ctx.getSource().getServer().getPlayerManager().getPlayer(username);
                    if(other==null||other==p){say(p,"Выбери другого игрока в сети.");return 0;}
                    LifeState target=store.get().get(other.getUuid());
                    int amount=IntegerArgumentType.getInteger(ctx,"amount");
                    if(!target.configured||!s.transferTo(target,amount)){say(p,"Проверь баланс и наличие счёта у получателя.");return 0;}
                    store.get().save(p.getUuid());store.get().save(other.getUuid());
                    say(p,"Отправлено "+amount+" ₴ игроку "+other.getGameProfile().getName());
                    say(other,"Перевод от "+p.getGameProfile().getName()+" • +"+amount+" ₴");return 1;
                }))))));
        UseEntityCallback.EVENT.register((player,w,hand,entity,hit)->{
            if(!(entity instanceof VillagerEntity v)||player.isSneaking()||hand!=Hand.MAIN_HAND)return ActionResult.PASS;
            if(player instanceof ServerPlayerEntity p){
                var s=store.get().get(p.getUuid());
                if(!s.configured)return ActionResult.PASS;
                String id=v.getUuidAsString();
                int n=Math.floorMod(id.hashCode(),names.length);
                String name=v.hasCustomName()?v.getName().getString():names[n];
                if(v.getCommandTags().contains("world_grocer")){
                    long hour=(w.getTimeOfDay()/1000+6)%24;
                    if(hour<7||hour>=22){say(p,"Магазин открыт с 07:00 до 22:00.");return ActionResult.SUCCESS;}
                    MutableText sale=Text.literal("Надежда • Продукты  ");
                    String[] labels={"Хлеб 30","Яблоки 40","Картофель 20","Морковь 25"};
                    for(int j=0;j<4;j++){
                        int choice=j;
                        sale.append(Text.literal("["+labels[j]+" ₴] ").styled(style->style.withColor(Formatting.GREEN)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/groceries "+choice))));
                    }
                    p.sendMessage(sale,false);return ActionResult.SUCCESS;
                }
                dialog(p,v,s,name,moods[n%4]);
            }
            return ActionResult.SUCCESS;
        });
    }
    private int inbox(ServerPlayerEntity p,int index,int reply){
        LifeState s=store.get().get(p.getUuid());
        boolean pc=workstations.active(p)&&s.rig.has(4)&&s.rig.power()>0;
        if(!s.configured||!pc&&(!s.mobile.has(2)||s.phoneChargeSeconds<=0||(!p.getMainHandStack().isOf(WorldMod.PHONE)&&!p.getOffHandStack().isOf(WorldMod.PHONE))))return 0;
        int count=s.contacts.size();
        String name="Нет контактов",message="Познакомься с жителем и попроси его номер.";
        if(count>0){
            if(index>=count)return 0;
            String id=new ArrayList<>(s.contacts.keySet()).get(index);
            name=s.contacts.get(id);
            long now=p.getServer().getOverworld().getTime();
            int bond=s.bonds.getOrDefault(id,0);
            if(reply>0&&now-s.lastTalk.getOrDefault(id,-1000L)>=100){
                String outgoing=new String[]{"","Как проходит день?","Есть новости!","Я рядом, если нужно."}[reply];
                String answer=bond<0?"Не хочу сейчас общаться.":switch(reply){
                    case 1->moods[Math.floorMod(id.hashCode(),names.length)%4];
                    case 2->bond>=30?"Давай встретимся, расскажешь подробнее!":"Интересно, что у тебя нового?";
                    default->"Спасибо, мне очень приятно это слышать.";
                };
                s.messages.put(id,"Ты: "+outgoing+"\n\n"+answer);
                if(bond>=0&&bond<40)s.bonds.put(id,bond+1);
                s.lastTalk.put(id,now);s.boredom=Math.max(0,s.boredom-1);
                store.get().save(p.getUuid());
            }
            message=s.messages.getOrDefault(id,"Номер "+Integer.toUnsignedString(id.hashCode())+"\nНапиши первым.");
            if(reply>0&&now-s.lastTalk.getOrDefault(id,-1000L)<100)message+="\n\nПауза между сообщениями 5 с.";
        }
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new world.net.WorldPackets.Inbox(index,count,name.substring(0,Math.min(100,name.length())),message));
        return 1;
    }
    private void dialog(ServerPlayerEntity p,VillagerEntity v,LifeState s,String name,String phrase){
        String id=v.getUuidAsString();
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new world.net.WorldPackets.Dialog(
            v.getId(),name.substring(0,Math.min(100,name.length())),s.bonds.getOrDefault(id,0),phrase,s.contacts.containsKey(id)));
    }
    private int talk(ServerPlayerEntity p,int entity,int choice){
        if(!(p.getWorld().getEntityById(entity) instanceof VillagerEntity v)||!v.isAlive()||p.squaredDistanceTo(v)>36||!p.canSee(v))return 0;
        LifeState s=store.get().get(p.getUuid());
        if(!s.configured||v.getCommandTags().contains("world_grocer"))return 0;
        String id=v.getUuidAsString();
        int n=Math.floorMod(id.hashCode(),names.length),m=n%4;
        String name=v.hasCustomName()?v.getName().getString():names[n];
        int bond=s.bonds.getOrDefault(id,0),gain=0;
        long now=p.getWorld().getTime();
        if(now-s.lastTalk.getOrDefault(id,-1000L)<80){
            dialog(p,v,s,name,"Дай мне секунду подумать.");return 0;
        }
        String phrase;
        switch(choice){
            case 0->{gain=2;phrase=bond<0?"Пока не хочется говорить об этом.":"Спасибо, что спросил. "+moods[m];}
            case 1->{gain=m==1?-1:3;phrase=m==1?"Извини, сейчас совсем не до шуток.":"Ха! Вот это я завтра расскажу друзьям.";}
            case 2->{gain=3;phrase=new String[]{"Знаю тропу к воде. Там особенно тихо на закате.","Я люблю мастерить мебель по выходным.","Хочу снять ролик про нашу улицу.","Выбираю видеокарту. Люблю собирать компьютеры."}[m];}
            case 3->{
                if(!p.getMainHandStack().isOf(Items.APPLE)){dialog(p,v,s,name,"Возьми яблоко в основную руку перед разговором.");return 0;}
                p.getMainHandStack().decrement(1);gain=5;phrase="Спасибо! Как раз собираюсь перекусить.";
            }
            case 4->{gain=bond<0?Math.min(5,-bond):0;phrase=bond<0?"Спасибо, что признал ошибку.":"Всё хорошо, мы ведь не ссорились.";}
            case 5->{gain=-6;phrase="Зачем так грубо? Мне это неприятно.";}
            default->{
                if(bond>=15){s.contacts.put(id,name);phrase="Запиши мой номер: "+Integer.toUnsignedString(id.hashCode());}
                else phrase="Давай сначала познакомимся поближе.";
            }
        }
        s.lastTalk.put(id,now);s.bonds.put(id,Math.clamp(bond+gain,-100,100));
        if(gain>0){s.goodConversations++;s.boredom=Math.max(0,s.boredom-2-LifeState.rank(s.goodConversations));}
        store.get().save(p.getUuid());dialog(p,v,s,name,phrase);return 1;
    }
    private boolean bankAccess(ServerPlayerEntity p,LifeState s){
        if(!s.configured||s.phoneChargeSeconds<=0||(!p.getMainHandStack().isOf(WorldMod.PHONE)&&!p.getOffHandStack().isOf(WorldMod.PHONE)))return false;
        if(!s.account){say(p,"Сначала открой счёт.");return false;}
        return true;
    }
    private int employment(ServerPlayerEntity p,int code){
        LifeState s=store.get().get(p.getUuid());
        if(!s.configured||s.phoneChargeSeconds<=0||(!p.getMainHandStack().isOf(WorldMod.PHONE)&&!p.getOffHandStack().isOf(WorldMod.PHONE)))return 0;
        long time=p.getServer().getOverworld().getTimeOfDay(),day=time/24000;
        int hour=(int)((time/1000+6)%24);
        Career c=s.career;
        String note=c.advance(s,day);
        if(!note.isEmpty())say(p,note);
        String feedback=switch(code){
            case 0->"";
            case 13->c.vacation(day);
            case 14->c.job<0?"Нет договора":c.quit(day);
            default->c.hire(code-1,day,hour);
        };
        if(code!=0||!note.isEmpty())store.get().save(p.getUuid());
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new world.net.WorldPackets.Contract(new com.google.gson.Gson().toJson(c),feedback,day,hour));
        return 1;
    }
    private void run(ServerPlayerEntity p,LifeState s,int app,int i){
        long now=p.getServer().getOverworld().getTime();
        switch(app){
            case 2->{
                if(i==0){s.account=true;say(p,"Счёт открыт. Карта № "+Integer.toUnsignedString(p.getUuid().hashCode()));}
                else if(!s.account)say(p,"Сначала открой счёт.");
                else if(i==1&&s.cash>=500){s.cash-=500;s.card+=500;s.record("+500 ₴   Пополнение");say(p,"На карту внесено 500 ₴");}
                else if(i==2&&s.card>=500){s.card-=500;s.cash+=500;s.record("−500 ₴   Снятие");say(p,"Снято 500 ₴");}
                else say(p,"Недостаточно средств.");
            }
            case 4->{
                if(s.energy<4){say(p,"Нужно отдохнуть.");return;}
                ShiftGame game=new ShiftGame(i,now,rand);
                tasks.put(p.getUuid(),game);show(p,game);
            }
            case 5->{
                int[] cost={35,65,45,80,12000,400,350,900};
                if(i>=cost.length)return;
                if(i==4&&(s.computer||s.rig.owned!=0)||i==5&&s.editor){say(p,"Уже куплено.");return;}
                int price=cost[i]*(100-2*LifeState.rank(s.completedPayments))/100;
                if(!s.debit(price)){say(p,"Недостаточно средств.");return;}
                switch(i){
                    case 0->p.giveItemStack(new ItemStack(Items.BREAD));
                    case 1,2,3->s.restore(new int[]{0,15,10,25}[i]);
                    case 4->{s.computer=true;s.rig.starter();}
                    case 7->p.giveItemStack(new ItemStack(Fitness.ITEM));
                    case 6->{p.giveItemStack(new ItemStack(Workstations.ITEM));s.deskDelivered=true;}
                    case 5->s.editor=true;
                }
                say(p,"Покупка оплачена. −"+price+" ₴");
            }
            case 6,7->{
                int k=app-6;
                if(i==0){
                    if(s.energy<1){say(p,"Нужно отдохнуть.");return;}
                    s.boredom=Math.max(0,s.boredom-6);s.energy--;
                    say(p,names[rand.nextInt(names.length)]+" • "+new String[]{"Ремонт комнаты","Обзор телефона","Прогулка по посёлку","Первый рабочий день"}[rand.nextInt(4)]+" • "+rand.nextInt(50,5000)+" просмотров");return;
                }
                if(i==4){say(p,"Публикаций "+s.posts[k]+" • Подписчиков "+s.audience[k]+" • Для монетизации нужны счёт и 1000 подписчиков.");return;}
                if(i>3)return;
                if(s.energy<5||s.lastVideo>=0&&now-s.lastVideo<1200){say(p,"Для съёмки нужно 5 энергии и минута после предыдущего ролика.");return;}
                s.energy-=5;s.lastVideo=now;s.posts[k]++;
                int views=rand.nextInt(30,250+i*50)+s.audience[k]/3;
                views+=views*LifeState.rank(s.posts[0]+s.posts[1])*3/100;
                if(s.editor)views+=views/2;
                views=s.rig.apply(views);
                int income=s.account&&s.audience[k]>=1000&&views>=500?views/(k==0?10:20):0;
                s.card+=income;s.audience[k]+=views/20;
                say(p,"Ролик опубликован • "+views+" просмотров • +"+views/20+" подписчиков • "+income+" ₴");
            }
            case 8->net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new world.net.WorldPackets.Skills(s.progress(),s.skills));
        }
    }
    private void show(ServerPlayerEntity p,ShiftGame game){
        String data=game==null?"":new com.google.gson.Gson().toJson(game.view());
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new world.net.WorldPackets.WorkOrder(data));
    }
    private int step(ServerPlayerEntity p,int token,int button){
        UUID id=p.getUuid();
        ShiftGame t=tasks.get(id);
        if(t==null||!p.isAlive()||p.isSpectator())return 0;
        LifeState s=store.get().get(id);
        switch(t.click(token,button,p.getServer().getOverworld().getTime())){
            case IGNORE->{return 0;}
            case CONTINUE->{show(p,t);return 1;}
            case FAIL->{tasks.remove(id);show(p,null);say(p,"Лимит времени или ошибок исчерпан.");return 0;}
            case PAID->{
                tasks.remove(id);show(p,null);
                if(s.energy<4){say(p,"Недостаточно энергии.");return 0;}
                int pay=150+t.job*12+Math.min(300,s.skills[t.job]*5);
                pay+=10*LifeState.rank(s.progress()[4]);
                s.skills[t.job]++;s.cash+=pay;s.energy-=4;
                say(p,jobs[t.job]+" • Задание завершено. +"+pay+" ₴");
                long calendar=p.getServer().getOverworld().getTimeOfDay();
                String progress=s.career.credit(s,t.job,calendar/24000,(int)((calendar/1000+6)%24));
                if(!progress.isEmpty())say(p,progress);

                store.get().save(id);
            }
        }
        return 1;
    }
}
