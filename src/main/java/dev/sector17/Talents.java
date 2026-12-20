package dev.sector17;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import static dev.sector17.Profile.*;

final class Talents {
    record Node(int parent,int branch,int x,int y,String key,String title,String effect){}
    static final List<Node> NODES=new ArrayList<>();
    static final String[][][] forks={
        {{"might","Натиск","+1 урон"},{"care","Хирург","+1 к лечению бинтом"},{"armor","Сталь","+1 броня"},{"anchor","Опора","+5% устойчивости к отбрасыванию"}},
        {{"dash","Рывок","R · бросок по направлению движения"},{"roll","Акробат","V · перекат даёт 10 выносливости и уклонение"},{"reach","Разгон","+0,12 к импульсу рывка"},{"parry","Парирование","Шанс автоматически отбить ближний удар"}},
        {{"pulse","Импульс","H · подсветить и отбросить врагов"},{"study","Эрудиция","+10% опыта"},{"frequency","Резонанс","−0,6 с ожидания импульса"},{"range","Радар","+2 м радиуса импульса"}}
    };
    static {
        NODES.add(new Node(-1,-1,0,0,"root","Пробуждение","Открывает три пути"));
        for(int b=0;b<3;b++){
            double angle=b*Math.PI*2/3-Math.PI/2;
            int last=0;
            for(int rank=1;rank<=5;rank++){
                last=node(last,b,angle,rank*32+5,0,STATS[b],TALENTS[b]+" "+rank,
                    new String[]{"+2 здоровья и усиление регенерации","+5 выносливости и скорость","+15 энергии и ускорение взлома"}[b]);
                if(rank==1||rank==3)for(int side=0;side<2;side++){
                    int k=rank-1+side;
                    var info=forks[b][k];
                    int sign=side==0?-1:1;
                    int child=node(last,b,angle,rank*32+20,sign*34,info[0],info[1],info[2]);
                    if(b==1 && (k==0||k==1))
                        node(child,b,angle,rank*32+38,sign*65,"economy","Темп","Рывок дешевле на 3 и быстрее на 0,2 с");
                    else if(b!=1 || k==2)
                        node(child,b,angle,rank*32+38,sign*(rank==1?65:72),info[0],info[1]+" II",info[2]);
                }
            }
        }
    }
    static int node(int parent,int b,double a,int d,int side,String key,String title,String bonus){
        NODES.add(new Node(parent,b,(int)Math.round(Math.cos(a)*d-Math.sin(a)*side),
            (int)Math.round(Math.sin(a)*d+Math.cos(a)*side),key,title,bonus));
        return NODES.size()-1;
    }
    static boolean has(CompoundTag n,int i){return i<0||n.getBooleanOr("node"+i,false);}
    static int level(CompoundTag n,String key){return n.getIntOr("perk_"+key,0);}
    static void buy(ServerPlayer p,int id){
        var n=of(p);
        var t=NODES.get(id);
        if(has(n,id)||!has(n,t.parent())||id>0&&n.getIntOr("points",0)<1)return;
        if(id>0)add(n,"points",-1);
        n.putBoolean("node"+id,true);
        switch(t.key()){
            case "str","agi","int" -> add(n,t.key(),1);
            case "roll","dash","parry","pulse" -> n.putBoolean(t.key(),true);
            default -> add(n,"perk_"+t.key(),1);
        }
        updateStats(p,n);
        tip(p,"§6"+t.title());
    }
    static void apply(ServerPlayer p,CompoundTag n){
        modifier(p,Attributes.ATTACK_DAMAGE,"assault",level(n,"might"));
        modifier(p,Attributes.ARMOR,"shell",level(n,"armor"));
        modifier(p,Attributes.KNOCKBACK_RESISTANCE,"balance",level(n,"anchor")*.05);
        modifier(p,Attributes.MOVEMENT_SPEED,"fracture",(n.getIntOr("fractures",0)&240)!=0?-.015:0);
        modifier(p,Attributes.ATTACK_SPEED,"arm_fracture",(n.getIntOr("fractures",0)&12)!=0?-1:0);
    }
}
