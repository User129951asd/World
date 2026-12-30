package world.life;

/** Only the server mutates these records. World-specific durable character data. */
public final class LifeState {
    public static final int STARTING_MONEY = 5000;
    public static final int HOME_TAX = 300;
    public static final int CONFISCATION_LIMIT = 50000;
    public String name = "";
    public String sex = "";
    public String appearance = "skin";
    public int startAge = 18;
    public long birthGameDay;
    public int energy = 100;
    public int maxEnergy = 100;
    public int boredom = 0;
    public long cash = STARTING_MONEY;
    public long card = 0;
    public long debt = 0;
    public long lastTaxWeek = -1;
    public long confiscationDay = -1;
    public boolean configured;
    public boolean starterPhoneGiven;
    public boolean housingAttempted;
    public boolean homeOwned;
    public int homeX, homeY, homeZ;
    public String homeDimension = "";
    public int walkingSeconds, idleSeconds, activitySeconds;
    public int restingSeconds;
    public int phoneChargeSeconds=900;
    public boolean inside(int x,int y,int z){
        return homeOwned&&x>homeX&&x<homeX+7&&z>homeZ&&z<homeZ+7&&y>homeY&&y<homeY+4;
    }
    public java.util.Map<String,String> contacts=new java.util.LinkedHashMap<>();
    public java.util.Map<String,String> messages=new java.util.HashMap<>();
    public int[] skills=new int[12];
    public java.util.Map<String,Integer> bonds=new java.util.HashMap<>();
    public java.util.Map<String,Long> lastTalk=new java.util.HashMap<>();
    public int[] audience=new int[2];
    public int[] posts=new int[2];
    public boolean account,computer,editor;
    public Career career=new Career();
    public Mobile mobile=new Mobile();
    public Rig rig=new Rig();
    public boolean deskDelivered;
    public void migrateComputer(){
        if(computer&&rig.owned==0)rig.starter();
    }
    public int training,completedPayments,goodConversations;
    public int[] progress(){
        return new int[]{Integer.bitCount(rig.owned)+rig.experience,posts[0]+posts[1],goodConversations,
            training,java.util.Arrays.stream(skills).sum(),completedPayments};
    }
    public static int rank(int xp){return xp>=40?4:xp>=20?3:xp>=8?2:xp>=3?1:0;}
    public boolean exercise(){
        if(energy<8)return false;
        energy-=8;training++;boredom=Math.max(0,boredom-5);
        maxEnergy=Math.max(maxEnergy,100+rank(training)*10);
        return true;
    }
    public long lastVideo=-1;
    public boolean tickPhone(boolean active, boolean charging) {
        if(charging) { phoneChargeSeconds=Math.min(900,phoneChargeSeconds+10); return false; }
        if(!active||phoneChargeSeconds<=0)return false;
        phoneChargeSeconds--;return true;
    }

    public void configure(String displayName, String gender, int initialAge, long day) {
        if (configured) return;
        name = displayName;
        sex = gender;
        startAge = Math.clamp(initialAge, 18, 40);
        birthGameDay = Math.max(0, day);
        mobile.installed=0;mobile.expanded=false;
        configured = true;
    }
    public int age(long day) {
        return (int)Math.min(150L, startAge + Math.max(0L, day-birthGameDay)/15L);
    }
    public long balance() { return cash + card; }
    public void tickSecond(boolean walking, boolean resting, boolean entertained) {
        if (resting) {
            if (++restingSeconds >= 3) {
                energy = Math.min(maxEnergy, energy + 2);
                restingSeconds = 0;
            }
        } else restingSeconds = 0;
        if (walking && !resting) {
            if (++walkingSeconds >= 60) {
                energy = Math.max(0, energy-1);
                walkingSeconds = 0;
            }
        }
        if (entertained) {
            idleSeconds = 0;
            if (++activitySeconds >= 15) {
                boredom = Math.max(0,boredom-1);
                activitySeconds = 0;
            }
        } else {
            activitySeconds = 0;
            if (++idleSeconds >= 30) {
                boredom = Math.min(100,boredom+1);
                idleSeconds = 0;
            }
        }
    }
    public void restore(int amount) {
        energy = Math.clamp(energy+amount, 0, maxEnergy);
    }
    public boolean debit(long amount) {
        if (amount < 0 || amount > balance()) return false;
        long payment = Math.min(cash, amount);
        cash -= payment;
        card -= amount-payment;
        return true;
    }
    public java.util.List<String> ledger=new java.util.ArrayList<>();
    public void record(String line){
        ledger.add(0,line);
        while(ledger.size()>20)ledger.remove(ledger.size()-1);
    }
    public boolean transferTo(LifeState recipient,long amount){
        if(recipient==this||!account||!recipient.account||amount<=0||amount>card||amount>1000000)return false;
        if(recipient.card>Long.MAX_VALUE-amount)return false;
        card-=amount;recipient.card+=amount;
        record("−"+amount+" ₴   "+recipient.name);
        recipient.record("+"+amount+" ₴   "+name);
        return true;
    }
    public long repay(long requested) {
        long amount = Math.min(Math.min(Math.max(0, requested), debt), balance());
        if (debit(amount)){ debt -= amount;if(amount>0){record("−"+amount+" ₴   Погашение");if(debt==0)completedPayments++;} }
        if (debt < CONFISCATION_LIMIT) confiscationDay = -1;
        return amount;
    }
    public long accrueTax(long day) {
        long week = Math.max(0,day)/7;
        if(lastTaxWeek < 0) { lastTaxWeek=week; return 0; }
        if(week <= lastTaxWeek) return 0;
        long unpaid=homeOwned ? (week-lastTaxWeek)*HOME_TAX : 0;
        lastTaxWeek=week;
        debt+=unpaid;
        return unpaid;
    }
    /** Turns ownership off, not blocks in the world. */
    public boolean updateConfiscation(long day) {
        if (!homeOwned || debt < CONFISCATION_LIMIT) {
            confiscationDay=-1; return false;
        }
        if (confiscationDay < 0) { confiscationDay=day+3; return false; }
        if(day < confiscationDay) return false;
        homeOwned=false; debt=0; confiscationDay=-1;
        return true;
    }
}
