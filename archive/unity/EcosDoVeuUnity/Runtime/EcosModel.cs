using System;
using System.Collections.Generic;
using System.Linq;

namespace EcosDoVeu
{
    // Dados extraidos de RegiaoEldoria.java sem alterar coordenadas ou IDs.
    [Serializable] public sealed class MapsFile { public Map[] maps; }
    [Serializable] public sealed class Map
    {
        public int id, width; public string name, theme;
        public Block[] blocks; public Point[] points; public Spawn[] enemies;
    }
    [Serializable] public sealed class Block
    {
        public double x, y, w, h; public bool oneWay;
        public bool Intersects(double bx, double by, double bw, double bh)
        { return bx + bw > x && by + bh > y && bx < x + w && by < y + h; }
        public bool CutsLine(double ax, double ay, double bx, double by)
        {
            double lo = 0, hi = 1, dx = bx - ax, dy = by - ay;
            return Clip(-dx, ax-x, ref lo, ref hi) && Clip(dx, x+w-ax, ref lo, ref hi)
                && Clip(-dy, ay-y, ref lo, ref hi) && Clip(dy, y+h-ay, ref lo, ref hi);
        }
        private static bool Clip(double p, double q, ref double lo, ref double hi)
        {
            if (Math.Abs(p)<1e-12) return q>=0;
            double r=q/p;
            if(p<0) { if(r>hi)return false;lo=Math.Max(lo,r); }
            else { if(r<lo)return false;hi=Math.Min(hi,r); }
            return true;
        }
    }
    [Serializable] public sealed class Point { public string id, type, name; public double x,y; public int destination; }
    [Serializable] public sealed class Spawn { public string id,type; public double x,y; }
    [Serializable] public sealed class AtlasFile { public Atlas[] atlases; }
    [Serializable] public sealed class Atlas { public string name; public double scale; public Frame[] frames; }
    [Serializable] public sealed class Frame { public int x,y,w,h,anchorX,anchorY; }

    // Fisica original em pixels, eixo Y para baixo. Independe do renderizador Unity.
    public sealed class Body
    {
        public double x,y,vx,vy,w,h;
        public bool grounded;
        private double coyote,buffer,ignorePlatform;
        public Body(double x,double y,double w,double h) { this.x=x;this.y=y;this.w=w;this.h=h; }
        public double Center { get { return x+w/2; } }
        public double Bottom { get { return y+h; } }
        public bool Overlap(double bx,double by,double bw,double bh)
        { return x+w>bx&&y+h>by&&x<bx+bw&&y<by+bh; }
        public void Position(double px,double py) { x=px;y=py;vx=vy=0;grounded=false;coyote=buffer=ignorePlatform=0; }
        public void Jump() { buffer=.14; }
        public void ReleaseJump() { if(vy < -200)vy*=.46; }
        public void Drop() { ignorePlatform=.22;grounded=false;y+=3; }
        public void Move(double desired,double dt)
        { double acceleration=(desired==0?6000:4200)*(grounded?1:.85);vx+=Math.Max(-acceleration*dt,Math.Min(acceleration*dt,desired-vx)); }
        public void Step(double dt,Block[] blocks)
        {
            if(double.IsNaN(dt)||double.IsInfinity(dt)||dt<=0)return;
            int count=Math.Max(1,(int)Math.Ceiling(Math.Min(dt,.25)/(1.0/120)));
            for(int n=0;n<count;n++)Integrate(Math.Min(dt,.25)/count,blocks);
        }
        private void Integrate(double dt,Block[] blocks)
        {
            coyote=grounded?.11:Math.Max(0,coyote-dt);
            buffer=Math.Max(0,buffer-dt);ignorePlatform=Math.Max(0,ignorePlatform-dt);
            if(buffer>0&&coyote>0){vy=-650;grounded=false;coyote=buffer=0;}
            vy=Math.Min(820,vy+1550*dt);x+=vx*dt;
            foreach(Block b in blocks)if(!b.oneWay&&Overlap(b.x,b.y,b.w,b.h))
            { if(vx>0)x=b.x-w;else if(vx<0)x=b.x+b.w;vx=0; }
            double previousBottom=Bottom;y+=vy*dt;grounded=false;
            foreach(Block b in blocks)
            {
                if(!Overlap(b.x,b.y,b.w,b.h))continue;
                if(b.oneWay&&(ignorePlatform>0||vy<0||previousBottom>b.y+1))continue;
                if(vy>=0&&previousBottom<=b.y+8){y=b.y-h;vy=0;grounded=true;}
                else if(!b.oneWay&&vy<0){y=b.y+b.h;vy=0;}
            }
        }
        public bool CanJump(double velocity,double target,Map map)
        {
            var prediction=new Body(x,y,w,h);prediction.grounded=true;prediction.Jump();bool airborne=false;
            for(int n=0;n<150;n++)
            {
                prediction.Move(velocity,1.0/120);prediction.Step(1.0/120,map.blocks);
                if(prediction.x<0||prediction.x+w>map.width||prediction.y>620)return false;
                airborne|=!prediction.grounded;
                if(airborne&&prediction.grounded)return Math.Abs(target-prediction.Center)+20<Math.Abs(target-Center);
            }
            return false;
        }
    }
    public sealed class Commands
    {
        public bool left,right,run,defend,down,jump,releaseJump,light,heavy,special,dash,interact,potion,meditate,ice;
        public void ClearEvents(){jump=releaseJump=light=heavy=special=dash=interact=potion=meditate=ice=false;}
        public void Clear(){left=right=run=defend=down=false;ClearEvents();}
    }
    public enum AIState { Patrol,Chase,Prepare,Attack,Recover,Stunned,Dead }
    public sealed class Enemy
    {
        public string id,type,name;public Body body;
        public int hp,maxHP,defense,attack,xp,pattern;public AIState state;
        public double time=.4,direction=-1,slow,burn,death,charge,origin,flash,knockback,impulse,target,stunProtection,jumpCooldown;
        public bool waiting,rewarded;
        public bool Alive { get { return hp>0; } }
        public bool Boss { get { return type=="chefe"||type=="vespera"||type=="arquivista"; } }
        public Enemy(Spawn spawn)
        {
            id=spawn.id;type=spawn.type;origin=spawn.x;
            maxHP=40;defense=5;attack=8;xp=20;name="Errante do Véu";
            switch(type)
            {
                case "chefe": maxHP=480;defense=9;attack=23;xp=140;name="Grom, o Guardião das Raízes";break;
                case "vespera":maxHP=365;defense=8;attack=25;xp=150;name="Véspera, a Sineira Afogada";break;
                case "arquivista":maxHP=430;defense=8;attack=27;xp=185;name="Arquivista do Breu";break;
                case "miniboss":maxHP=120;defense=18;attack=20;xp=80;name="Sentinela do Eco";break;
                case "mago":maxHP=70;defense=10;attack=12;xp=45;name="Tecelão de sombras";break;
                case "arqueiro":name="Arqueiro ossudo";break;
                case "escudo":name="Sentinela ossudo";break;
                case "voador":name="Eco alado";break;
            }
            hp=maxHP;
            body=new Body(spawn.x,spawn.y,Boss?(type=="chefe"?120:76):type=="miniboss"?55:32,
                Boss?(type=="chefe"?160:105):type=="miniboss"?76:52);
        }
    }
    public sealed class Projectile
    {
        public double x,y,vx,vy,life=2.4; public int damage; public bool hostile;public string element;
        public Projectile(double x,double y,double vx,double vy,int damage,bool hostile,string element)
        {this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.damage=damage;this.hostile=hostile;this.element=element;}
    }
    public sealed class Hazard
    {
        public double x,width,wait,life=.38;public string type;
        public Hazard(double x,double width,double wait,string type){this.x=x;this.width=width;this.wait=wait;this.type=type;}
    }
    public sealed class Effect
    {
        public double x,y,life,total;public string text,element;
        public Effect(double x,double y,string text,string element,double life=.7){this.x=x;this.y=y;this.text=text;this.element=element;this.life=total=life;}
    }
    [Serializable] public sealed class Item
    {
        public string name,description,type;public int value;
        public Item(string name,string description,string type,int value){this.name=name;this.description=description;this.type=type;this.value=value;}
    }
    [Serializable] public sealed class SaveData
    {
        public int version=1; public string heroClass,heroName;
        public int xp,hp,resource,map,checkpoint,coins,deaths,equipped;
        public double x,y,cx,cy;public bool hard;
        public string[] facts,defeated;public Item[] items;
    }
}
