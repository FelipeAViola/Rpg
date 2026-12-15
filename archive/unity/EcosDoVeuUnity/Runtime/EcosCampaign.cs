using System;
using System.Collections.Generic;
using System.Linq;

namespace EcosDoVeu
{
    // Adaptacao do modo lateral de MundoAcao.java. Regras separadas de entrada e desenho.
    public sealed class Campaign
    {
        public readonly Map[] maps;
        public Map map;public readonly Body hero=new Body(150,420,30,54);
        public readonly Commands input=new Commands();
        public readonly List<Enemy> enemies=new List<Enemy>();
        public readonly List<Projectile> projectiles=new List<Projectile>();
        public readonly List<Hazard> hazards=new List<Hazard>();
        public readonly List<Effect> effects=new List<Effect>();
        public readonly HashSet<string> facts=new HashSet<string>(),defeated=new HashSet<string>();
        private readonly HashSet<string> hits=new HashSet<string>();
        public readonly List<Item> items=new List<Item>();
        public bool mage,hard,victory,intro=true;
        public string name,message="Os sinos tocaram treze vezes. Encontre Lia, a cronista de Eldoria.",dialog="";
        public int hp,maxHP,attack,defense,resource,xp,level=1,coins=35,deaths,equipped=0,direction=1,combo;
        public int checkpoint;public double checkpointX=1550,checkpointY=440;
        public double energy=100,invulnerable,dash,dashCooldown,attackTime=-1,meditationVisual,knockback,shake,hitstop;
        public bool special,heavy,ice;private bool fired;
        private double comboTime,meditation,aiReservation,knockVelocity,pending,accumulator;
        private int pendingType,attackDamage;
        public Action RequestSave;
        public string sound="";
        public bool Alive { get { return hp>0; } }
        public bool DecidedGrom { get { return facts.Contains("restaurou")||facts.Contains("libertou"); } }
        public double Preparation { get { return heavy?.30:mage?.14:.12; } }
        public double ActiveEnd { get { return heavy?.43:.30; } }
        public double Duration { get { return heavy?.83:special?.62:combo==3?.50:.42; } }
        public bool ActiveAttack { get { return attackTime>=Preparation&&attackTime<=ActiveEnd; } }
        public string Element { get { return ice?"gelo":special?"fogo":"arcano"; } }
        public int WeaponBonus { get { return equipped>=0&&equipped<items.Count?items[equipped].value:0; } }
        public Campaign(Map[] maps,bool mage,string name,bool hard=false)
        {
            this.maps=maps;this.mage=mage;this.name=string.IsNullOrWhiteSpace(name)?"Herói":name.Trim();
            if(this.name.Length>40)this.name=this.name.Substring(0,40);
            this.hard=hard;maxHP=mage?100:120;hp=maxHP;attack=mage?22:28;defense=mage?6:10;resource=mage?60:0;
            items.Add(new Item(mage?"Cajado de aprendiz":"Espada de viajante","Arma inicial","arma",4));
            AddPotion();AddPotion();LoadMap(0,150,440);
        }
        public void ClearInput(){input.Clear();pending=0;hero.vx=0;hero.ReleaseJump();}
        public void Advance(double dt)
        {
            if(double.IsNaN(dt)||double.IsInfinity(dt)||dt<=0)return;
            accumulator+=Math.Min(dt,.1);
            while(accumulator+1e-10>=1.0/120){Step(1.0/120);accumulator=Math.Max(0,accumulator-1.0/120);}
        }
        private void Step(double dt)
        {
            if(intro||dialog!=""||victory){input.ClearEvents();return;}
            if(input.light||input.heavy||input.special||input.ice)
            {if(pending<=0){pendingType=input.ice?4:input.special?3:input.heavy?2:1;pending=.10;}input.light=input.heavy=input.special=input.ice=false;}
            shake=Math.Max(0,shake-dt);meditationVisual=Math.Max(0,meditationVisual-dt);
            if(hitstop>0){hitstop=Math.Max(0,hitstop-dt);return;}
            invulnerable=Math.Max(0,invulnerable-dt);dash=Math.Max(0,dash-dt);dashCooldown=Math.Max(0,dashCooldown-dt);
            aiReservation=Math.Max(0,aiReservation-dt);energy=Math.Min(100,energy+dt*(input.defend?6:22));comboTime-=dt;
            if(!Alive){input.ClearEvents();return;}
            if(input.dash&&knockback<=0&&dashCooldown<=0&&energy>=25)
            {energy-=25;dash=.17;invulnerable=Math.Max(invulnerable,.07);dashCooldown=.55;attackTime=-1;pending=0;sound="dash";}
            if(input.jump&&knockback<=0){if(input.down)hero.Drop();else hero.Jump();}
            if(input.releaseJump)hero.ReleaseJump();
            int axis=(input.right?1:0)-(input.left?1:0);
            if(axis!=0&&dash<=0&&attackTime<0)direction=axis;
            double speed=input.run&&energy>10?290:205;
            if(input.run&&axis!=0)energy=Math.Max(0,energy-12*dt);
            hero.Move(axis*speed*(input.defend?.4:1)*(attackTime>=0?.66:1),dt);
            if(dash>0)hero.vx=direction*(mage?720:640);
            if(knockback>0){knockback-=dt;hero.vx=knockVelocity;}
            hero.Step(dt,map.blocks);hero.x=Math.Max(0,Math.Min(map.width-hero.w,hero.x));
            if(hero.y>660){Hurt(30,hero.Center,true);hero.Position(Math.Max(100,hero.x-200),300);invulnerable=1.4;}
            if(pending>0&&attackTime<0&&dash<=0&&knockback<=0){int t=pendingType;pending=0;StartAttack(t>=3,t==4,t==2);}
            pending=Math.Max(0,pending-dt);UpdateAttack(dt);
            if(input.potion)UsePotion();
            if(input.meditate&&mage&&meditation<=0){meditationVisual=.65;meditation=1.2;resource=Math.Min(60,resource+30);message="Meditação: +30 mana. Você continua vulnerável.";AddEffect(hero.Center,hero.y,"+MANA","cura");}
            meditation=Math.Max(0,meditation-dt);
            foreach(Enemy e in enemies)UpdateAI(e,dt);
            UpdateProjectiles(dt);
            foreach(Hazard h in hazards){h.wait-=dt;if(h.wait<=0){h.life-=dt;double top=h.type=="tinta"?375:430;if(hero.Overlap(h.x-h.width/2,top,h.width,500-top))Hurt(32,h.x,false);}}
            hazards.RemoveAll(h=>h.life<=0);
            foreach(Effect e in effects)e.life-=dt;
            effects.RemoveAll(e=>e.life<=0);
            if(input.interact)Interact();input.ClearEvents();
        }
        private void StartAttack(bool special,bool freeze,bool heavy)
        {
            if(special&&(mage?resource<30:resource<100)){message=mage?"Precisa de 30 mana. R medita.":"Fúria insuficiente. Ataques geram fúria.";return;}
            attackDamage=attack+(special?(mage?25:15):0)+WeaponBonus;
            if(special)resource-=mage?30:100;else if(!mage)resource=Math.Min(100,resource+20);
            combo=!special&&!heavy&&comboTime>0?(combo%3)+1:1;comboTime=.75;
            if(combo==3&&!special)attackDamage=(int)(attackDamage*1.3);
            if(heavy)attackDamage=(int)(attackDamage*1.75);
            attackTime=0;this.special=special;this.heavy=heavy;ice=freeze;fired=false;hits.Clear();sound=mage?"magia":"espada";
        }
        private void UpdateAttack(double dt)
        {
            if(attackTime<0)return;attackTime+=dt;
            if(mage)
            {
                if(attackTime>=Preparation&&!fired)
                {fired=true;var p=new Projectile(hero.Center+direction*24,hero.y+21,direction*(special?440:530),0,attackDamage,false,Element);p.life=.9;if(ClearLine(hero.Center,hero.y+21,p.x,p.y))projectiles.Add(p);}
            }
            else if(ActiveAttack)
            {
                double reach=special?145:heavy?112:84,start=direction<0?hero.Center-reach:hero.Center;
                foreach(Enemy e in enemies)if(e.Alive&&e.body.Overlap(start,hero.y-12,reach,hero.h+24)&&ClearLine(hero.Center,hero.y+24,e.body.Center,e.body.y+e.body.h/2)&&hits.Add(e.id))Hit(e,attackDamage,"fisico");
            }
            if(attackTime>=Duration){attackTime=-1;comboTime=.75;}
        }
        public void Reward(int amount)
        {
            xp+=amount;int desired=xp>=130?4:xp>=80?3:xp>=30?2:1;
            while(level<desired){level++;attack+=8;defense+=3;maxHP+=20;hp=maxHP;AddEffect(hero.Center,hero.y,"NÍVEL "+level,"cura");}
        }
        private void Hit(Enemy e,int damage,string element)
        {
            if(!e.Alive)return;
            if(e.type=="escudo"&&e.state!=AIState.Recover&&Math.Sign(hero.Center-e.body.Center)==e.direction)damage=(int)(damage*.45);
            int loss=Math.Min(e.hp,Math.Max(1,damage-e.defense));e.hp-=loss;e.flash=.12;
            bool strong=heavy||special||combo==3;
            if(element!="queimadura"&&e.stunProtection<=0)
            {e.state=AIState.Stunned;e.time=strong?.23:.14;e.stunProtection=e.time+.65;e.knockback=e.time;e.charge=0;e.impulse=Math.Sign(e.body.Center-hero.Center)*(strong?260:150)*(e.Boss?.25:1);}
            if(element!="queimadura"){hitstop=strong?.045:.016;shake=strong?.16:.065;}
            if(element=="gelo")e.slow=3;if(element=="fogo")e.burn=2;
            AddEffect(e.body.Center,e.body.y,"-"+loss,element);sound="impacto";
            if(!e.Alive&&!e.rewarded)
            {
                e.rewarded=true;e.state=AIState.Dead;e.death=0;defeated.Add(e.id);Reward(e.xp);coins+=e.Boss?90:e.type=="miniboss"?45:10;
                AddEffect(e.body.Center,e.body.y,"+"+e.xp+" XP","cura",1.4);
                if(e.Boss)
                {
                    if(e.id=="grom")facts.Add("grom");hazards.Clear();foreach(Projectile p in projectiles)if(p.hostile)p.life=0;
                    message=e.id=="grom"?"Grom: os selos eram fechaduras. O que fizemos com as chaves?":e.id=="vespera"?"Véspera: cada vez que o sino tocava, alguém perdia um nome. Escute o selo.":"Arquivista: o livro está aberto. Escolha quem terá o direito de lembrar.";Save();
                }
                else if(e.type=="miniboss")message="A Sentinela caiu! A memória no fundo da caverna está livre.";
            }
        }
        private void UpdateAI(Enemy e,double dt)
        {
            e.flash=Math.Max(0,e.flash-dt);if(!e.Alive){e.death+=dt;return;}
            e.time-=dt;e.slow=Math.Max(0,e.slow-dt);e.stunProtection=Math.Max(0,e.stunProtection-dt);e.jumpCooldown=Math.Max(0,e.jumpCooldown-dt);
            if(e.burn>0){double before=e.burn;e.burn-=dt;if((int)(before*2)!=(int)(Math.Max(0,e.burn)*2))Hit(e,e.defense+2,"queimadura");}
            if(!e.Alive)return;
            if(e.state==AIState.Stunned){e.body.vx=e.impulse;MoveEnemy(e,dt);e.knockback=Math.Max(0,e.time);if(e.time<=0){e.state=AIState.Recover;e.time=.12;}return;}
            if(e.charge>0){e.charge-=dt;e.body.vx=e.direction*(e.type=="vespera"?625:460);MoveEnemy(e,dt);if(e.body.Overlap(hero.x,hero.y,hero.w,hero.h))Hurt(28,e.body.Center,false);if(e.charge<=0){e.state=AIState.Recover;e.time=.68;}return;}
            double distance=hero.Center-e.body.Center;bool far=Math.Abs(distance)>620;
            if(e.state==AIState.Prepare){e.body.vx=0;if(e.time<=0){e.state=AIState.Attack;e.time=.16;EnemyAttack(e);}}
            else if(e.state==AIState.Attack){e.body.vx=0;if(e.time<=0){e.state=AIState.Recover;e.time=e.Boss?1.1:.68;}}
            else if(e.state==AIState.Recover){e.body.vx=0;if(e.time<=0)e.state=AIState.Chase;}
            else
            {
                e.state=far?AIState.Patrol:AIState.Chase;
                if(!far&&Math.Abs(distance)>8)e.direction=distance>=0?1:-1;else if(Math.Abs(e.body.x-e.origin)>115)e.direction=e.body.x>e.origin?-1:1;
                double reach=e.Boss?440:e.type=="arqueiro"||e.type=="mago"||e.type=="voador"?390:84;
                bool aligned=Math.Abs(hero.y-e.body.y)<(e.Boss||reach>100?190:60);
                if(Math.Abs(distance)<reach&&aligned)e.waiting=true;
                if(Math.Abs(distance)>reach+24||!aligned)e.waiting=false;
                bool clear=ClearLine(e.body.Center,e.body.y+e.body.h/2,hero.Center,hero.y+24);
                if(e.waiting&&aligned&&clear&&aiReservation<=0&&e.time<=0)
                {
                    e.body.vx=0;e.state=AIState.Prepare;e.time=e.Boss?(hard?.61:.8):hard?.40:.65;aiReservation=hard?.32:.65;e.pattern++;e.target=hero.Center;
                    if(e.Boss)message=e.type=="vespera"?(e.pattern%2==0?"Véspera ergue o sino. Salte sobre o repique!":"Véspera baixa a lança. Saia da trajetória!"):e.type=="arquivista"?(e.pattern%2==0?"A tinta marca o chão. Mude de posição!":"O Arquivista abre o livro. Observe os projéteis!"):(e.pattern%2==0?"Grom prepara RAÍZES. Observe o chão e pule!":"Grom prepara INVESTIDA. Salte ou esquive!");
                }
                else
                {
                    double speed=e.type=="veloz"?145:e.Boss?75:84;if(far)speed=100;if(e.slow>0)speed*=.4;
                    double desired=e.waiting&&clear?0:e.direction*speed;
                    double supportX=e.body.Center+e.direction*30,supportY=e.body.Bottom+8;
                    bool supported=map.blocks.Any(b=>supportX>=b.x&&supportX<b.x+b.w&&supportY>=b.y&&supportY<b.y+b.h);
                    double front=e.direction>0?e.body.x+e.body.w:e.body.x-8;
                    bool wall=map.blocks.Any(b=>!b.oneWay&&b.Intersects(front,e.body.y,8,e.body.h-3));
                    bool climb=hero.Bottom<e.body.Bottom-35&&Math.Abs(distance)<300;
                    if(e.body.grounded&&desired!=0&&(wall||!supported||!far&&climb))
                    {
                        double velocity=e.direction*205,target=far?e.body.Center+e.direction*200:hero.Center;
                        if(e.jumpCooldown<=0&&e.body.CanJump(velocity,target,map)){e.body.Jump();e.jumpCooldown=.6;desired=velocity;}
                        else if(wall||!supported){desired=0;if(far){e.direction*=-1;e.jumpCooldown=.6;}}
                    }
                    if(!e.body.grounded&&e.jumpCooldown>0)desired=e.direction*205;e.body.Move(desired,dt);
                }
            }
            MoveEnemy(e,dt);
        }
        private void MoveEnemy(Enemy e,double dt)
        {e.body.Step(dt,map.blocks);e.body.x=Math.Max(0,Math.Min(map.width-e.body.w,e.body.x));if(e.body.y>660)Hit(e,e.hp+e.defense+1,"queda");}
        public bool ClearLine(double x1,double y1,double x2,double y2)
        {return !map.blocks.Any(b=>!b.oneWay&&b.CutsLine(x1,y1,x2,y2));}
        private void EnemyAttack(Enemy e)
        {
            bool phase2=e.hp*2<e.maxHP;double x=e.body.Center;
            if(e.type=="vespera")
            {
                if(e.pattern%2==0)for(int d=-1;d<=1;d+=2){projectiles.Add(new Projectile(x,477,d*350,0,30,true,"onda"));if(phase2)projectiles.Add(new Projectile(x,477,d*210,0,27,true,"onda"));}
                else e.charge=phase2?.56:.37;
            }
            else if(e.type=="arquivista")
            {
                if(e.pattern%2==0){for(int offset=phase2?-2:-1;offset<=(phase2?2:1);offset++)hazards.Add(new Hazard(Math.Max(90,Math.Min(map.width-90,e.target+offset*150)),74,.52+Math.Abs(offset)*.16,"tinta"));}
                else for(int k=0;k<(phase2?5:3);k++)projectiles.Add(new Projectile(x,e.body.Bottom-42,e.direction*(285+k*24),-160+k*55,25,true,"sombra"));
            }
            else if(e.type=="chefe")
            {
                if(e.pattern%2==0){int count=phase2?5:3;for(int k=0;k<count;k++)hazards.Add(new Hazard(Math.Max(150,Math.Min(1370,hero.Center+(k-count/2)*140)),48,.7+k*.13,"raiz"));}
                else{for(int d=-1;d<=1;d+=2)projectiles.Add(new Projectile(x,477,d*(phase2?370:290),0,30,true,"onda"));if(phase2)projectiles.Add(new Projectile(x,400,e.direction*300,0,24,true,"espinho"));e.charge=phase2?.42:.28;}
            }
            else if(e.type=="arqueiro"||e.type=="mago"||e.type=="voador")
            {
                if(Math.Abs(hero.Center-x)>414||Math.Sign(hero.Center-x)!=e.direction||!ClearLine(x,e.body.y+20,hero.Center,hero.y+24))return;
                double dx=hero.Center-x,dy=hero.y+24-e.body.y-20,distance=Math.Max(1,Math.Sqrt(dx*dx+dy*dy));
                projectiles.Add(new Projectile(x,e.body.y+20,dx/distance*260,dy/distance*260,e.attack+10,true,e.type=="mago"?"sombra":"osso"));
            }
            else if(Math.Sign(hero.Center-x)==e.direction&&hero.Overlap(e.direction>0?x:x-84,e.body.y-8,84,e.body.h+16)&&ClearLine(x,e.body.y+24,hero.Center,hero.y+24))
                Hurt(e.attack+(e.pattern%3==0?(e.type=="miniboss"?20:4):0)+9,x,false);
        }
        private void UpdateProjectiles(double dt)
        {
            // Indice preserva a lista durante efeitos de morte de chefe.
            for(int index=0;index<projectiles.Count;index++)
            {
                Projectile p=projectiles[index];if(p.life<=0)continue;
                double oldX=p.x,oldY=p.y;p.x+=p.vx*dt;p.y+=p.vy*dt;p.life-=dt;
                double x=p.x-9,y=p.y-9,h=p.element=="onda"?23:18;
                if(!ClearLine(oldX,oldY,p.x,p.y)||map.blocks.Any(b=>!b.oneWay&&b.Intersects(x,y,18,h))){p.life=0;continue;}
                if(p.hostile&&hero.Overlap(x,y,18,h)){Hurt(p.damage,p.x,false);p.life=0;}
                if(!p.hostile)foreach(Enemy e in enemies)if(e.Alive&&e.body.Overlap(x,y,18,h))
                {Hit(e,p.damage,p.element);p.life=0;if(p.element=="fogo")foreach(Enemy other in enemies)if(other!=e&&other.Alive&&Math.Abs(other.body.Center-p.x)<110&&ClearLine(p.x,p.y,other.body.Center,other.body.y+24))Hit(other,p.damage/2,"fogo");break;}
            }
            projectiles.RemoveAll(p=>p.life<=0||p.x<0||p.x>map.width);
        }
        private void Hurt(int damage,double origin,bool fall)
        {
            if(invulnerable>0&&!fall||!Alive)return;
            bool protects=input.defend&&(mage||Math.Sign(origin-hero.Center)==direction);
            if(protects&&energy>=15&&!fall){energy-=15;damage=(int)(damage*.35);AddEffect(hero.Center,hero.y+25,"DEFESA","gelo");}
            int loss=Math.Min(hp,Math.Max(1,damage-defense));hp-=loss;if(!mage)resource=Math.Min(100,resource+10);
            invulnerable=.85;shake=.14;if(!protects){attackTime=-1;pending=0;}
            AddEffect(hero.Center,hero.y,"-"+loss,"dano");sound="dano";
            if(!input.defend){knockback=.13;knockVelocity=Math.Sign(hero.Center-origin)*150;hero.vy=-140;}
            if(!Alive){deaths++;message="O Véu recolheu parte de suas moedas. Enter retorna ao último descanso.";}
        }
        private void AddEffect(double x,double y,string text,string element,double life=.7){effects.Add(new Effect(x,y,text,element,life));}
        public void AddPotion(){if(items.Count>=62){coins+=10;return;}items.Add(new Item("Poção de vida","Recupera 40 de vida","pocao",40));}
        public void UsePotion(){int i=items.FindIndex(a=>a.type=="pocao");if(i<0){message="Sem poções. Visite Mira.";return;}UseItem(i);}
        public void UseItem(int index)
        {
            if(index<0||index>=items.Count)return;Item item=items[index];
            if(item.type=="arma"){equipped=index;message=item.name+" equipada (+"+item.value+").";}
            else if(hp<maxHP){hp=Math.Min(maxHP,hp+item.value);items.RemoveAt(index);if(equipped>index)equipped--;AddEffect(hero.Center,hero.y,"+VIDA","cura");sound="cura";}
            else message="Vida cheia. A poção foi preservada.";
        }
        public void LoadMap(int id,double x,double y)
        {
            map=maps[id];hero.Position(x,y);attackTime=-1;dash=pending=knockback=0;hits.Clear();
            enemies.Clear();projectiles.Clear();hazards.Clear();effects.Clear();
            foreach(Spawn spawn in map.enemies)if(!defeated.Contains(spawn.id))enemies.Add(new Enemy(spawn));
        }
        public Point Nearby()
        {
            Point closest=null;double best=85;
            foreach(Point p in map.points){double d=Math.Abs(p.x-hero.Center);if(d>=best||Math.Abs(p.y-hero.Bottom)>=75||p.id=="irmao"&&facts.Contains("tomas"))continue;best=d;closest=p;}return closest;
        }
        public void Interact()
        {
            Point p=Nearby();if(p==null){message="Aproxime-se de alguém ou de um objeto e pressione E.";return;}
            switch(p.type)
            {
                case "saida":
                    if(map.id==4&&!facts.Contains("grom")){message="A arena está selada. Derrote Grom.";return;}
                    if(p.destination==5&&map.id==4&&!DecidedGrom){message="Examine o primeiro selo para abrir a passagem aos canais.";return;}
                    if(p.destination==7&&!facts.Contains("seloSino")){message="Escute o segundo selo antes de seguir.";return;}
                    int previous=map.id;Point back=maps[p.destination].points.FirstOrDefault(q=>q.type=="saida"&&q.destination==previous);
                    LoadMap(p.destination,Math.Max(35,back==null?150:back.x+(p.destination<previous?-115:100)),440);
                    if(p.destination==4&&!facts.Contains("grom")){dialog="entradaGrom";message="GROM: Vocês quebraram o juramento. Agora as raízes cobrarão a dívida.";}
                    if(p.destination==6&&!defeated.Contains("vespera")){dialog="entradaVespera";message="Véspera: quando ouvir o sino, conte os nomes dos vivos. Não deixe que contem por você.";}Save();break;
                case "descanso":
                    if(enemies.Any(e=>e.Alive&&Math.Abs(e.body.x-hero.x)<350)){message="Inimigos próximos. Afaste-os para descansar.";return;}
                    checkpoint=map.id;checkpointX=p.x-15;checkpointY=p.y-54;hp=maxHP;if(mage)resource=60;energy=100;message="Descanso: vida e recursos restaurados. Progresso salvo.";Save();break;
                case "inscricao":dialog="inscricao";message=p.id=="placaSino"?"O repique varre as pedras. Quando a lança baixar, o ataque cruza o salão. A inscrição termina com o nome Véspera.":"Registro de Malachar: todas as noites retiro um nome do livro. À décima terceira noite, nem a morte saberá a quem procurar.";break;
                case "coleta":case "bau":case "runa":case "reliquia":case "atalho":case "selo":case "seloMaior":Collect(p);break;
                default:
                    dialog=p.id;
                    message=p.id=="lia"?(DecidedGrom?"Lia: onde o sino toca, alguém esquece um nome.":"Lia: o sino tocou treze vezes e meu irmão ainda não voltou da caverna. Você pode trazer Tomas de volta?"):p.id=="irmao"?"Tomas: a Sentinela guarda a noite em que Grom entregou a chave. Quem a recebeu tinha uma marca na mão, igual à sua.":p.id=="ferreiro"?"Borin: já forjei para os guardiões. Posso temperar sua arma ou contar o que ouvi no santuário.":"Mira: traga duas ervas lunares ou pergunte o que se ouve perto dos selos.";break;
            }
        }
        private void Collect(Point p)
        {
            if(facts.Contains(p.id))
            {
                if(p.type=="atalho"){LoadMap(0,2100,440);message="A ponte antiga levou você de volta a Eldoria.";Save();}
                else if(p.type=="selo"&&!DecidedGrom){dialog="final";message="Restaurar o primeiro selo ou libertar a memória de Grom?";}
                else message="Você já recolheu esta descoberta.";return;
            }
            if(p.id=="reliquia"&&!defeated.Contains("sentinela")){message="A Sentinela do Eco protege a memória.";return;}
            if(p.type=="selo"&&!facts.Contains("grom")){message="Derrote o guardião para alcançar o selo.";return;}
            if(p.id=="seloSino"&&!defeated.Contains("vespera")){message="Véspera guarda o segundo selo.";return;}
            if(p.id=="seloArquivo")
            {if(!defeated.Contains("arquivista")){message="O Arquivista protege o registro dos nomes.";return;}dialog="desfecho";message="O livro guarda os nomes roubados. Confie-os às famílias de Eldoria ou devolva-os ao Véu para que cada espírito encontre o caminho.";return;}
            facts.Add(p.id);message="Encontrado: "+p.name+". Consulte o diário (O).";
            switch(p.type)
            {
                case "bau":if(p.id=="bau2")EquipNew(mage?"Cajado do Eco":"Lâmina do Eco",12);else{coins+=25;AddPotion();}break;
                case "selo":dialog="final";message="Grom se lembra da sua mão na pedra. Você ajudou a fechar o Véu. Vai restaurar o selo ou libertar a memória dele?";break;
                case "seloMaior":dialog="memoriaSino";message="Véspera repete os nomes das famílias. Na lembrança, vê Malachar raspar o próprio nome e o Arquivista fechar o livro antes que outras páginas se apaguem.";break;
                case "reliquia":dialog="memoriaCaverna";message=mage?"Na lembrança, você grava o juramento na pedra. Grom entrega a chave à mesma mão que segura o cinzel.":"Na lembrança, você molda o fecho na forja de Borin. A fuligem se desfaz e revela a marca na sua mão.";break;
                case "atalho":message="Atalho desbloqueado: E na ponte retorna a Eldoria.";break;
            }
            Save();
        }
        private void EquipNew(string itemName,int bonus)
        {int index=items.FindIndex(a=>a.type=="arma"&&a.name==itemName);if(index<0){items.Add(new Item(itemName,"Arma da jornada","arma",bonus));index=items.Count-1;}equipped=index;}
        public string[] Options()
        {
            switch(dialog)
            {
                case "lia":return new[]{"Aceitar: procurar Tomas","Entregar resgate / receber recompensa","Voltar"};
                case "mercador":return new[]{"Comprar poção (15 moedas)","Curar (10 moedas)","Entregar duas ervas (+35 moedas)","Pedir uma dica","Ouvir a história das fitas"};
                case "ferreiro":return new[]{"Forjar arma (+9 ataque / 40 moedas)","Pedir uma dica","Ouvir a história do primeiro fecho"};
                case "final":return new[]{"Restaurar o selo","Libertar a memória de Grom"};
                case "desfecho":return new[]{"Entregar os nomes a Eldoria","Devolver os nomes ao Véu"};
                default:return new[]{"Continuar"};
            }
        }
        public void Choose(int option)
        {
            if(dialog==""||option<1||option>Options().Length)return;
            switch(dialog)
            {
                case "lia":if(option==1)facts.Add("missaoTomas");if(option==2&&facts.Contains("tomas")&&!facts.Contains("resgateEntregue")){facts.Add("resgateEntregue");coins+=45;Reward(30);AddPotion();message="Missão concluída: Tomas voltou. +45 moedas, +30 XP, poção.";}break;
                case "irmao":facts.Add("tomas");message="Tomas retornará a Eldoria. Fale com Lia para receber a recompensa.";break;
                case "ferreiro":
                    if(option==2){dialog="conversa";message=DecidedGrom?"Borin: quando Véspera ergue o sino, as pedras tremem. Procure as passarelas acima da água.":"Borin: guarda erguida protege a frente. Quando Grom baixar o corpo, salte sobre a onda. Use o intervalo para atacar.";return;}
                    if(option==3){dialog="conversa";message="Borin: o primeiro fecho tem meu brasão. Quantos nomes ficaram do outro lado?";return;}
                    if(option==1&&coins>=40&&!facts.Contains("forja")&&WeaponBonus<9){coins-=40;facts.Add("forja");EquipNew(mage?"Cajado temperado":"Espada temperada",9);message="Arma forjada e equipada.";}else message="Forja exige 40 moedas e arma inferior a +9; uma vez por jornada.";break;
                case "mercador":
                    if(option>=4){dialog="conversa";message=option==5?"Mira: encontrei uma fita com minha letra e um nome que não reconhecia.":facts.Contains("seloSino")?"Mira: quando o Arquivista marcar seus pés com tinta, saia do lugar. Descanse na última lanterna.":"Mira: procure ervas nas plataformas altas. Descanse no altar antes de enfrentar Grom.";return;}
                    if(option==1&&coins>=15&&items.Count<62){coins-=15;AddPotion();message="Poção comprada.";}
                    else if(option==2&&coins>=10){coins-=10;hp=maxHP;message="Vida restaurada.";}
                    else if(option==3&&facts.Contains("erva1")&&facts.Contains("erva2")&&!facts.Contains("ervasEntregues")){facts.Add("ervasEntregues");coins+=35;Reward(25);AddPotion();message="Ervas entregues. +35 moedas, +25 XP e poção.";}
                    else message="Faltam moedas ou ervas; recompensas não podem ser repetidas.";break;
                case "final":facts.Add(option==1?"restaurou":"libertou");dialog="fimRaizes";message=option==1?"O selo se fecha e Grom perde a voz. Um sino chama pelos vivos.":"As raízes florescem. Grom recupera a voz e abre a passagem para os canais de Véspera.";Save();return;
                case "desfecho":facts.Add(option==1?"nomesVivos":"nomesVeu");victory=true;message=Ending();break;
            }
            dialog="";input.ClearEvents();Save();
        }
        public string Ending()
        {return (facts.Contains("nomesVivos")?"Lia abre o livro na praça. As famílias voltam a pronunciar os nomes perdidos.":"Ao amanhecer, o livro se esvazia. Atrás do Véu, cada espírito ouve seu nome uma última vez.")+(facts.Contains("libertou")?" Raízes novas crescem ao redor das lanternas de Mira.":" O primeiro selo repousa em silêncio.");}
        public string Objective()
        {return victory?"Registro dos nomes recuperado":facts.Contains("seloSino")?(defeated.Contains("arquivista")?"Examine o terceiro selo":"Encontre o Arquivista"):DecidedGrom?(defeated.Contains("vespera")?"Escute o segundo selo":"Siga ao Campanário"):facts.Contains("grom")?"Examine o primeiro selo":"Encontre o primeiro guardião";}
        public string[] Journal()
        {return new[]{"I. Santuário de Grom: "+(DecidedGrom?"concluído":"examine o primeiro selo após o duelo"),"II. Campanário: "+(facts.Contains("seloSino")?"concluído":"siga pelos canais e escute o segundo selo"),"III. Arquivo: "+(victory?"concluído":"recupere o registro dos nomes"),"Memória da caverna: "+(facts.Contains("reliquia")?"recuperada":"pendente"),"Tomas: "+(facts.Contains("resgateEntregue")?"resgate entregue":facts.Contains("tomas")?"retorne a Lia":"fale com Lia e visite a caverna"),"Ervas lunares: "+(facts.Contains("erva1")?1:0)+" + "+(facts.Contains("erva2")?1:0)+(facts.Contains("ervasEntregues")?" (entregues)":""),"Arma secreta da caverna: "+(facts.Contains("bau2")?"encontrada":"oculta nas plataformas altas")};}
        public void Respawn()
        {if(Alive)return;coins=(int)(coins*.85);hp=maxHP;if(mage)resource=60;energy=100;LoadMap(checkpoint,checkpointX,checkpointY);invulnerable=2;message="Você retorna ao último descanso. Perdeu 15% das moedas.";Save();}
        public void Save(){if(RequestSave!=null)RequestSave();}
        public SaveData Export()
        {
            return new SaveData{heroClass=mage?"MAGO":"GUERREIRO",heroName=name,xp=xp,hp=hp,resource=resource,map=map.id,x=hero.x,y=hero.y,checkpoint=checkpoint,cx=checkpointX,cy=checkpointY,coins=coins,deaths=deaths,hard=hard,equipped=equipped,facts=facts.OrderBy(s=>s).ToArray(),defeated=defeated.OrderBy(s=>s).ToArray(),items=items.ToArray()};
        }
        public static Campaign Restore(Map[] maps,SaveData d)
        {
            SaveStore.Validate(maps,d);var c=new Campaign(maps,d.heroClass=="MAGO",d.heroName,d.hard);
            c.Reward(d.xp);c.hp=d.hp;c.resource=d.resource;c.coins=d.coins;c.deaths=d.deaths;c.equipped=d.equipped;
            c.items.Clear();c.items.AddRange(d.items);c.facts.UnionWith(d.facts);c.defeated.UnionWith(d.defeated);
            c.checkpoint=d.checkpoint;c.checkpointX=d.cx;c.checkpointY=d.cy;c.LoadMap(d.map,d.x,d.y);c.intro=false;
            c.victory=c.facts.Contains("nomesVivos")||c.facts.Contains("nomesVeu");c.message=c.victory?c.Ending():"Jornada retomada em "+c.map.name+". "+c.Objective();
            if(!c.Alive)c.Respawn();return c;
        }
    }
}
