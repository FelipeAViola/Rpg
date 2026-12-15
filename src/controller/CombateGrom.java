package controller;

import model.*;
import java.awt.Shape;
import java.awt.geom.*;
import java.util.*;

/** Encontro exclusivo de Grom. Relogios em segundos; nenhum evento depende do paint/FPS. */
public final class CombateGrom {
    public enum Estado { DESPERTANDO, OBSERVANDO, PREPARANDO, EXECUTANDO, RECUPERANDO,
        VULNERAVEL, ATORDOADO, TRANSICAO, MORRENDO, DERROTADO }
    public enum Ataque {
        ESMAGAMENTO(.85,.5,1.0,1.3,0,1), GARRA(.6,.55,.65,.75,1.5,1),
        INVESTIDA(.9,.85,1,1.4,8,1), RAIZES(.9,.65,.7,1.1,7,1),
        ESPINHOS(.85,1.1,.7,1,7,2), PRISAO(1,.5,.8,1.1,10,2),
        FLORES(1.1,.6,.7,1.1,15,2), SALTO(1.05,1.15,1,1.7,12,2),
        IRA(1.25,1.6,.9,1.8,18,3), PULSO(1,.9,.7,1.3,10,3),
        DUAS_MAOS(.95,.6,1,1.5,6,3);
        public final double preparar,executar,recuperar,expor,recarga;
        public final int fase;
        Ataque(double p,double e,double r,double v,double c,int f){preparar=p;executar=e;recuperar=r;expor=v;recarga=c;fase=f;}
    }
    public static final class Raiz {
        public final double x,largura,espera,total; public final boolean prisao;
        public double idade; public boolean acertou;
        Raiz(double x,double w,double aviso,boolean p){this.x=x;largura=w;espera=aviso;prisao=p;total=aviso+1.25;}
        public double crescimento(){return Math.max(0,Math.min(1,Math.min((idade-espera)/.25,(total-idade)/.3)));}
        public boolean ativa(){return idade>=espera+.18&&idade<total-.3;}
        public Rectangle2D caixa(double solo){double h=92*crescimento();return new Rectangle2D.Double(x-largura/2,solo-h,largura,h);}
    }
    public static final class Flor {
        public final double x;public double idade,tiro=2.5;public int vida=2; public double destruicao;
        Flor(double x){this.x=x;}
        public boolean viva(){return vida>0;}
    }
    private final MundoAcao mundo;
    private final List<CorpoPlataforma.Bloco> terreno;
    public final MundoAcao.Inimigo inimigo;
    public final PoseGrom pose=new PoseGrom();
    private Estado estado=Estado.DESPERTANDO;
    private Ataque ataque=Ataque.ESMAGAMENTO,anterior,penultimo;
    private double tempo,duracao=2.8,relogio,alvoX,origemX,solo=500,flash,postura,imuneAtordoar,tempoParado,ultimoJogadorX;
    private int fase=1,evento,sequencia,transicoes;
    private boolean acertou,acordou;
    private String elemento="fisico";
    private final double[] recargas=new double[Ataque.values().length];
    private final ArrayList<Raiz> raizes=new ArrayList<>();
    private final ArrayList<Flor> flores=new ArrayList<>();
    private final Set<String> floresAtingidas=new HashSet<>();
    private final int[] usos=new int[Ataque.values().length];
    private final int[] fasesVisitadas=new int[3];

    CombateGrom(MundoAcao m,MundoAcao.Inimigo i){mundo=m;inimigo=i;terreno=m.getMapa().blocos().stream().filter(b->!b.atravessavel()).toList();atualizarPose();}
    public Estado estado(){return estado;} public Ataque ataque(){return ataque;}
    public int fase(){return fase;}public int transicoes(){return transicoes;}
    public double tempo(){return tempo;}public double progresso(){return Math.min(1,tempo/Math.max(.001,duracao));}
    public double solo(){return solo;}public double alvoX(){return alvoX;}public double flash(){return flash;}
    public String elemento(){return elemento;}public double duracaoMorte(){return 7.2;}
    public boolean vulneravel(){return estado==Estado.VULNERAVEL||estado==Estado.ATORDOADO;}
    public boolean bloqueiaEntrada(){return estado==Estado.DESPERTANDO;}
    public boolean pacifico(){return estado==Estado.DESPERTANDO||estado==Estado.TRANSICAO||estado==Estado.MORRENDO||estado==Estado.DERROTADO;}
    public List<Raiz> raizes(){return Collections.unmodifiableList(raizes);}public List<Flor> flores(){return Collections.unmodifiableList(flores);}
    public int usos(Ataque a){return usos[a.ordinal()];} public int ataquesNaFase(int f){return fasesVisitadas[f-1];}
    public Rectangle2D hurtbox(){return new Rectangle2D.Double(inimigo.corpo.centroX()-65,inimigo.corpo.base()-190,130,190);}
    public Rectangle2D solido(){return new Rectangle2D.Double(inimigo.corpo.centroX()-29,inimigo.corpo.base()-115,58,115);}
    public Ellipse2D nucleo(){return new Ellipse2D.Double(inimigo.corpo.centroX()+(pose.troncoX-32)*PoseGrom.ESCALA,inimigo.corpo.base()+(-150+pose.troncoY)*PoseGrom.ESCALA,64*PoseGrom.ESCALA,66*PoseGrom.ESCALA);}
    public Ellipse2D garra(int lado){Point2D p=pose.mundo(pose.mao[lado],inimigo.corpo,inimigo.direcao);return new Ellipse2D.Double(p.getX()-29,p.getY()-24,58,48);}
    public boolean ofensivo(){return estado==Estado.EXECUTANDO&&(ataque==Ataque.GARRA||ataque==Ataque.ESMAGAMENTO||ataque==Ataque.DUAS_MAOS||ataque==Ataque.INVESTIDA);}

    private void mudar(Estado novo,double d){estado=novo;tempo=0;duracao=d;evento=0;acertou=false;}
    public void pularApresentacao(){
        if(estado==Estado.DESPERTANDO){acordou=true;mudar(Estado.OBSERVANDO,.6);}
        else if(estado==Estado.MORRENDO){tempo=duracao;concluirMorte();}
    }
    public void atualizar(double dt){
        relogio+=dt;tempo+=dt;flash=Math.max(0,flash-dt);imuneAtordoar=Math.max(0,imuneAtordoar-dt);
        if(Math.abs(mundo.getCorpo().centroX()-ultimoJogadorX)>8){ultimoJogadorX=mundo.getCorpo().centroX();tempoParado=0;}else tempoParado+=dt;
        for(int n=0;n<recargas.length;n++)recargas[n]=Math.max(0,recargas[n]-dt);
        var c=inimigo.corpo;
        if(estado!=Estado.EXECUTANDO||ataque!=Ataque.SALTO){
            c.vx=0;c.atualizar(dt,terreno);
        }
        if(c.noChao)solo=c.base();
        if(!inimigo.vivo()&&estado!=Estado.MORRENDO&&estado!=Estado.DERROTADO)iniciarMorte();
        if(estado==Estado.MORRENDO){inimigo.morte=tempo;if(tempo>=duracao)concluirMorte();atualizarPose();return;}
        if(estado==Estado.DERROTADO)return;
        if(!pacifico())atualizarArena(dt);
        switch(estado){
            case DESPERTANDO -> {if(tempo>1.7&&evento++==0)mundo.impactoGrom(c.centroX(),solo,"grom-rugido",.17);if(tempo>=duracao)pularApresentacao();}
            case OBSERVANDO -> {
                inimigo.direcao=mundo.getCorpo().centroX()>=c.centroX()?1:-1;
                if(tempo>=duracao)preparar(escolher());
            }
            case PREPARANDO -> {if(tempo>=duracao)mudar(Estado.EXECUTANDO,ataque.executar);}
            case EXECUTANDO -> {executar(dt);if(tempo>=duracao)mudar(Estado.RECUPERANDO,ataque.recuperar);}
            case RECUPERANDO -> {if(tempo>=duracao)mudar(Estado.VULNERAVEL,ataque.expor);}
            case VULNERAVEL,ATORDOADO -> {if(tempo>=duracao){if(!trocarFase())mudar(Estado.OBSERVANDO,fase==3?.25:.45);}}
            case TRANSICAO -> {inimigo.transicaoFase=Math.max(0,duracao-tempo);if(tempo>=duracao){inimigo.transicaoFase=0;mudar(Estado.OBSERVANDO,.6);}}
            default -> { }
        }
        inimigo.animacao=relogio;inimigo.clarão=flash;inimigo.faseAnterior=fase;
        inimigo.estado=estado==Estado.PREPARANDO?MundoAcao.EstadoIA.PREPARACAO:MundoAcao.EstadoIA.RECUPERACAO;
        inimigo.tempo=Math.max(0,duracao-tempo);inimigo.preparacaoTotal=ataque.preparar;
        inimigo.investida=estado==Estado.EXECUTANDO&&ataque==Ataque.INVESTIDA?duracao-tempo:0;
        inimigo.golpeVisual=estado==Estado.EXECUTANDO?.3:0;
        atualizarPose();
        if(ofensivo()&&!acertou&&tempo>.10){
            boolean toca=garra(1).intersects(mundo.getCorpo().forma());
            if(ataque==Ataque.DUAS_MAOS)toca|=garra(0).intersects(mundo.getCorpo().forma());
            if(ataque==Ataque.INVESTIDA)toca=solido().intersects(mundo.getCorpo().forma());
            if(toca)acertou=mundo.ferirGrom(ataque==Ataque.GARRA?.19:.30,c.centroX());
        }
        separarCorpos();
    }
    private void separarCorpos(){
        if(pacifico()||!inimigo.corpo.noChao||ataque==Ataque.INVESTIDA&&estado==Estado.EXECUTANDO)return;
        var p=mundo.getCorpo();var s=solido();
        if(s.intersects(p.forma()))p.x=p.centroX()<s.getCenterX()?s.getX()-p.largura:s.getMaxX();
    }
    private boolean trocarFase(){
        double proporcao=inimigo.personagem.getVida()/(double)inimigo.personagem.getVidaTotal();
        if(fase<3&&proporcao<=(fase==1?.65:.30)){
            fase++;transicoes++;raizes.clear();flores.clear();mundo.limparOfensivaGrom();
            mudar(Estado.TRANSICAO,2.2);inimigo.transicaoFase=2.2;
            mundo.mensagemGrom(fase==2?"CORRUPCAO CRESCENTE: os galhos despertam.":"CORACAO EXPOSTO: a armadura cede. Observe o nucleo!");
            mundo.impactoGrom(inimigo.corpo.centroX(),solo,"grom-transicao",.22);return true;
        }return false;
    }
    private Ataque escolher(){
        double distancia=Math.abs(mundo.getCorpo().centroX()-inimigo.corpo.centroX());
        Ataque melhor=Ataque.ESMAGAMENTO;double melhorNota=-1e9;
        for(Ataque a:Ataque.values()){
            if(a.fase>fase||recargas[a.ordinal()]>0||a==anterior)continue;
            double nota=2+Math.sin((sequencia+1)*2.399+a.ordinal()*1.71)*.65;
            if(a==penultimo)nota-=1.5;
            if(usos[a.ordinal()]==0)nota+=1.0;
            nota+=switch(a){
                case GARRA,DUAS_MAOS -> distancia<230?2.5:-3;
                case ESMAGAMENTO -> distancia<260?1.5:-1.5;
                case INVESTIDA -> distancia>330?2.8:-2;
                case RAIZES,PRISAO -> distancia>250?1.6:.4;
                case ESPINHOS -> distancia>300?2.8:.7;
                case SALTO -> distancia>220?1.8:.3;
                case IRA,PULSO -> fase==3?2:0;
                case FLORES -> flores.size()<2?1:-5;
            };
            if(mundo.getCorpo().base()<solo-65&&a==Ataque.ESPINHOS)nota+=.6;
            if(tempoParado>1.5&&(a==Ataque.RAIZES||a==Ataque.PRISAO))nota+=1.7;
            if(nota>melhorNota){melhorNota=nota;melhor=a;}
        }return melhor;
    }
    private void preparar(Ataque a){
        ataque=a;penultimo=anterior;anterior=a;sequencia++;usos[a.ordinal()]++;fasesVisitadas[fase-1]++;
        recargas[a.ordinal()]=a.recarga+a.preparar+a.executar+a.recuperar+a.expor;
        alvoX=Math.max(280,Math.min(1220,mundo.getCorpo().centroX()));origemX=inimigo.corpo.x;
        inimigo.direcao=alvoX>=inimigo.corpo.centroX()?1:-1;
        inimigo.poderPreparado=a.ordinal();mudar(Estado.PREPARANDO,a.preparar);
        mundo.mensagemGrom(switch(a){
            case ESMAGAMENTO,DUAS_MAOS -> "ESMAGAMENTO: afaste-se da mao e salte a onda.";
            case GARRA -> "GARRA: esquive na passagem da mao.";
            case INVESTIDA -> "INVESTIDA: afaste-se da trajetoria ou esquive.";
            case RAIZES,PRISAO -> "RAIZES: saia das rachaduras luminosas.";
            case ESPINHOS -> "ESPINHOS: os espacos entre as rajadas sao seguros.";
            case SALTO -> "QUEDA COLOSSAL: saia da marca e salte o impacto.";
            case FLORES,IRA -> "IRA DA FLORESTA: destrua flores para recuperar espaco.";
            case PULSO -> "NUCLEO INSTAVEL: salte os pulsos rasteiros.";
        });
    }
    private void executar(double dt){
        var c=inimigo.corpo;
        switch(ataque){
            case ESMAGAMENTO,DUAS_MAOS -> {
                if(tempo>=.28&&evento==0){evento=1;impactar(c.centroX()+inimigo.direcao*138*PoseGrom.ESCALA,ataque==Ataque.DUAS_MAOS?.32:.27);}
                if(fase==3&&ataque==Ataque.DUAS_MAOS&&tempo>.46&&evento==1&&raizes.isEmpty()&&flores.stream().filter(Flor::viva).count()<2){evento=2;invocarRaizes(false);}
            }
            case INVESTIDA -> {
                double velocidade=480*Math.sin(Math.PI*Math.min(1,tempo/duracao));
                c.vx=inimigo.direcao*velocidade;c.atualizar(dt,Collections.emptyList());
                c.y=solo-c.altura;c.vy=0;c.noChao=true;
                double x=c.x;c.x=Math.max(220,Math.min(1160,c.x));if(x!=c.x){mundo.impactoGrom(c.centroX(),solo,"grom-impacto",.2);tempo=duracao;}
            }
            case SALTO -> {
                double t=Math.min(1,tempo/duracao),s=t*t*(3-2*t);
                c.x=origemX+(alvoX-c.largura/2-origemX)*s;
                c.y=solo-c.altura-4*155*t*(1-t);c.vy=-620/duracao*(1-2*t);c.noChao=t>=1;
                if(t>=1&&evento==0){evento=1;c.vy=0;impactar(c.centroX(),.34);
                    if(Math.abs(mundo.getCorpo().centroX()-c.centroX())<100&&mundo.getCorpo().base()>solo-90)mundo.ferirGrom(.34,c.centroX());}
            }
            case RAIZES,PRISAO -> {if(tempo>=.24&&evento==0){evento=1;mundo.impactoGrom(c.centroX()+inimigo.direcao*138*PoseGrom.ESCALA,solo,"grom-raiz",.09);invocarRaizes(ataque==Ataque.PRISAO);}}
            case ESPINHOS -> {
                int rajada=(int)(tempo/.36);
                if(tempo>.12&&rajada>=evento&&evento<3){evento=rajada+1;
                    Point2D p=pose.mundo(pose.ombro[1],c,inimigo.direcao);
                    // Leque determinista com corredor no centro; nao rastreia entradas do jogador.
                    for(int k=-2;k<=2;k++)if(k!=(rajada%2==0?0:1))mundo.projetilGrom(p.getX(),p.getY()-30,inimigo.direcao*310,k*95, .18,"espinho");
                }
            }
            case FLORES,IRA -> {
                if(evento==0&&tempo>.2){evento=1;
                    for(double x:new double[]{260,1240})if(flores.size()<3&&flores.stream().noneMatch(f->Math.abs(f.x-x)<80))flores.add(new Flor(x));
                }
                if(ataque==Ataque.IRA&&tempo>.8&&evento==1){evento=2;invocarRaizes(false);}
            }
            case PULSO -> {int n=(int)(tempo/.36);if(n>=evento&&evento<3){evento=n+1;impactar(c.centroX(),.23);}}
            default -> { }
        }
    }
    private void impactar(double x,double dano){
        mundo.impactoGrom(x,solo,"grom-impacto",.24);
        for(int d:new int[]{-1,1})mundo.projetilGrom(x,solo-13,d*280,0,dano,"onda-grom");
    }
    private void invocarRaizes(boolean prisao){
        double px=alvoX;int qtd=fase==1?3:5;
        for(int k=0;k<qtd;k++){
            double x=prisao?px+(k-2)*110:px+(k-qtd/2)*165;
            x=Math.max(90,Math.min(1410,x));
            // Um corredor largo sempre permanece fora do padrao localizado.
            if(raizes.size()<9)raizes.add(new Raiz(x,prisao?44:56,.75+k*.13,prisao));
        }
    }
    private void atualizarArena(double dt){
        for(Raiz r:raizes){r.idade+=dt;if(r.ativa()&&!r.acertou&&r.caixa(solo).intersects(mundo.getCorpo().forma()))r.acertou=mundo.ferirGrom(.22,r.x);}
        raizes.removeIf(r->r.idade>r.total);
        for(Flor f:flores){
            f.idade+=dt;if(!f.viva()){f.destruicao+=dt;continue;}
            f.tiro-=dt;
            if(f.tiro<=0){f.tiro=3.2;double dx=mundo.getCorpo().centroX()-f.x,dy=mundo.getCorpo().y+20-(solo-45),d=Math.max(1,Math.hypot(dx,dy));
                mundo.projetilGrom(f.x,solo-45,dx/d*180,dy/d*180,.16,"veneno-grom");}
        }
        flores.removeIf(f->f.destruicao>.65||f.idade>15);
    }
    public boolean atingirFlor(Shape caixa,String chave){
        boolean atingiu=false;
        for(int n=0;n<flores.size();n++){Flor f=flores.get(n);if(f.viva()&&caixa.intersects(f.x-24,solo-65,48,65)&&floresAtingidas.add(chave+":"+System.identityHashCode(f))){f.vida--;atingiu=true;}}
        if(floresAtingidas.size()>128)floresAtingidas.clear();return atingiu;
    }
    public int receberGolpe(int bruto,String tipo,boolean forte){
        return receberGolpe(bruto,tipo,forte,false);
    }
    public int receberGolpe(int bruto,String tipo,boolean forte,boolean atingiuNucleo){
        if(pacifico()||!inimigo.vivo())return 0;
        int defesa=inimigo.personagem.getDefesa();
        int dano=Math.max(1,(int)((bruto-defesa)*(vulneravel()?1.10*(atingiuNucleo?1.15:1):.45)));
        // Cap somente no proximo limiar: um golpe nao pode apagar duas transformacoes.
        int piso=fase==1?(int)(inimigo.personagem.getVidaTotal()*.65):fase==2?(int)(inimigo.personagem.getVidaTotal()*.30):0;
        dano=Math.max(0,Math.min(dano,inimigo.personagem.getVida()-piso));
        if(dano==0)return 0;
        inimigo.personagem.receberDano(dano+defesa);flash=forte?.24:.12;elemento=tipo;
        postura+=forte?35:5;
        if(postura>=100&&imuneAtordoar<=0&&vulneravel()){postura=0;imuneAtordoar=12;mudar(Estado.ATORDOADO,1.5);}
        mundo.impactoGrom(inimigo.corpo.centroX(),inimigo.corpo.base()-95,"grom-dano-"+tipo,forte?.09:.025);
        if(!inimigo.vivo())iniciarMorte();return dano;
    }
    private void iniciarMorte(){
        raizes.clear();flores.clear();mundo.limparOfensivaGrom();inimigo.investida=0;inimigo.golpeVisual=0;
        inimigo.corpo.y=solo-inimigo.corpo.altura;inimigo.corpo.vy=0;inimigo.corpo.vx=0;inimigo.corpo.noChao=true;
        mudar(Estado.MORRENDO,duracaoMorte());mundo.mensagemGrom("O nucleo se parte... Grom tenta sustentar a floresta.");
    }
    private void concluirMorte(){if(estado!=Estado.MORRENDO)return;mudar(Estado.DERROTADO,1);inimigo.morte=duracaoMorte();mundo.premiarGrom(inimigo);}
    /** Carga de uma vitoria ainda em apresentacao; o premio continua pendente ate o encerramento. */
    public void retomarDerrota(){
        if(inimigo.premiado)return;
        inimigo.personagem.receberDano(inimigo.personagem.getVida()+inimigo.personagem.getDefesa());fase=3;iniciarMorte();
    }

    public void atualizarPose(){
        double t=progresso(),resp=Math.sin(relogio*1.8);
        double carga=estado==Estado.PREPARANDO?t:estado==Estado.EXECUTANDO?1:estado==Estado.RECUPERANDO?1-t:0;
        double hx=126,hy=-28,bx=-105,by=-32;
        pose.troncoX=resp*.8;pose.troncoY=resp*1.4;pose.troncoAngulo=0;pose.cabecaAngulo=Math.sin(relogio*.9)*.025;
        if(estado==Estado.OBSERVANDO)pose.cabecaAngulo+=Math.max(-.1,Math.min(.12,(mundo.getCorpo().y-inimigo.corpo.y-30)/900));
        pose.galhos=Math.sin(relogio*1.5)*.025;pose.raizes=Math.sin(relogio*2)*.015;pose.nucleo=.35+(resp+1)*.15;
        pose.deslocando=estado==Estado.EXECUTANDO&&ataque==Ataque.INVESTIDA;
        pose.passada=Math.abs(inimigo.corpo.x-origemX)/(80*PoseGrom.ESCALA);
        if(estado==Estado.DESPERTANDO){pose.troncoY=18*(1-t);pose.cabecaAngulo=.25*(1-t);hy-=50*Math.sin(t*Math.PI);by-=25*Math.sin(t*Math.PI);}
        if(estado==Estado.PREPARANDO||estado==Estado.EXECUTANDO||estado==Estado.RECUPERANDO){
            switch(ataque){
                case ESMAGAMENTO,DUAS_MAOS -> {
                    double levantar=estado==Estado.PREPARANDO?suave(t):estado==Estado.EXECUTANDO?1-suave(Math.min(1,t/.56)):0;
                    double impacto=estado==Estado.EXECUTANDO?suave(Math.min(1,t/.56)):estado==Estado.RECUPERANDO?1:0;
                    hx=126-35*levantar;hy=-24-310*levantar;
                    pose.troncoAngulo=-.14*levantar+.13*impacto*(estado==Estado.RECUPERANDO?1-t:1);
                    pose.troncoX=-12*levantar+10*impacto*(estado==Estado.RECUPERANDO?1-t:1);pose.troncoY+=14*impacto;
                    if(estado==Estado.RECUPERANDO){hx+=16*suave(t);hy+=9*suave(t);}
                    if(ataque==Ataque.DUAS_MAOS){bx=-90+15*levantar;by=hy;if(estado==Estado.RECUPERANDO){bx-=22*suave(t);by=-24+6*suave(t);}}
                }
                case GARRA -> {
                    if(estado==Estado.PREPARANDO){hx=126-121*suave(t);hy=-28-92*suave(t);}
                    else if(estado==Estado.EXECUTANDO){hx=5+175*suave(t);hy=-120+85*suave(t);}
                    else {hx=180-54*t;hy=-35+7*t;}
                    pose.troncoX=18*Math.sin(t*Math.PI);pose.troncoAngulo=.15*Math.sin(t*Math.PI);
                }
                case RAIZES,PRISAO,FLORES,IRA -> {
                    double erguer=estado==Estado.PREPARANDO?Math.sin(t*Math.PI):0;
                    hy=-28-55*erguer;by=-32-35*erguer;
                    double pressionar=estado==Estado.PREPARANDO?suave(t):1;
                    pose.troncoY=18*pressionar;pose.troncoAngulo=.1*pressionar;pose.nucleo=.5+pressionar;pose.galhos+=.16*pressionar;
                    if(estado==Estado.RECUPERANDO){hy+=13*suave(t);by+=14*suave(t);pose.troncoY-=4*suave(t);pose.troncoAngulo*=1-t;}
                }
                case ESPINHOS,PULSO -> {hx+=20*carga;hy-=90*carga;by-=70*carga;pose.troncoAngulo=-.08*carga;pose.galhos+=.22*carga;pose.nucleo=1.4*carga+.4;}
                case INVESTIDA,SALTO -> {
                    pose.troncoY=20*carga;pose.troncoAngulo=.15*carga;hy=-28-47*carga;by=-32-18*carga;
                    if(estado==Estado.RECUPERANDO){hy=-75+60*suave(t);by=-50+32*suave(t);pose.troncoY=20-6*suave(t);}
                    pose.raizes+=Math.sin(relogio*22)*.08*carga;
                }
            }
        }
        if(vulneravel()){pose.troncoY=14;pose.cabecaAngulo=.14;pose.nucleo=1.7;hx=142;hy=-15;bx=-112;by=-18;}
        if(estado==Estado.ATORDOADO){pose.cabecaAngulo+=Math.sin(tempo*17)*.055;pose.troncoX=Math.sin(tempo*12)*2;}
        if(estado==Estado.TRANSICAO){double v=Math.sin(t*Math.PI);hy=-30-185*v;by=-32-160*v;pose.troncoY=-12*v;pose.cabecaAngulo=-.2*v;pose.galhos=.25*v;pose.nucleo=1+v*1.6;}
        if(pose.deslocando){pose.troncoY+=Math.sin(pose.passada*Math.PI*2)*3;pose.troncoX+=Math.cos(pose.passada*Math.PI*2)*2;}
        if(flash>0){pose.troncoX-=Math.sin(flash*45)*3;pose.cabecaAngulo+=Math.sin(flash*40)*.05;}
        if(estado==Estado.MORRENDO||estado==Estado.DERROTADO){
            double morte=estado==Estado.DERROTADO?duracaoMorte():tempo;
            double queda=suave(Math.max(0,Math.min(1,(morte-2.4)/3.8)));
            pose.troncoY=90*queda;pose.troncoX=45*queda;pose.troncoAngulo=.65*queda;pose.cabecaAngulo=.6*queda;
            hx=145;hy=-20;bx=-110+45*queda;by=-25;pose.nucleo=tempo<5.8?1+Math.sin(tempo*tempo*9)*.7:Math.max(0,1-(tempo-5.8));
        }
        double ang=pose.troncoAngulo,co=Math.cos(ang),si=Math.sin(ang);
        pose.braco(0,-47*co+127*si+pose.troncoX,-45-47*si-127*co+pose.troncoY,bx,by);
        pose.braco(1,47*co+123*si+pose.troncoX,-45+47*si-123*co+pose.troncoY,hx,hy);
    }
    private static double suave(double x){return x*x*(3-2*x);}
    public void depurarFase(int f){exigirLaboratorio();fase=Math.max(1,Math.min(3,f));mudar(Estado.TRANSICAO,2.2);raizes.clear();flores.clear();mundo.limparOfensivaGrom();}
    public void depurarAtaque(Ataque a){exigirLaboratorio();if(!inimigo.vivo())return;raizes.clear();flores.clear();mundo.limparOfensivaGrom();preparar(a);atualizarPose();}
    public void reiniciar(){
        exigirLaboratorio();mundo.reiniciarProgressoLaboratorio();((GuardiaoRaizes)inimigo.personagem).restaurarCombate();
        inimigo.premiado=false;inimigo.morte=0;inimigo.transicaoFase=0;inimigo.investida=0;inimigo.golpeVisual=0;inimigo.clarão=0;
        inimigo.direcao=-1;inimigo.faseAnterior=1;fase=1;transicoes=0;sequencia=0;ataque=Ataque.ESMAGAMENTO;anterior=penultimo=null;
        relogio=0;flash=0;postura=0;imuneAtordoar=0;tempoParado=0;acordou=false;elemento="fisico";
        ultimoJogadorX=mundo.getCorpo().centroX();solo=terreno.get(0).y();raizes.clear();flores.clear();floresAtingidas.clear();
        Arrays.fill(recargas,0);Arrays.fill(usos,0);Arrays.fill(fasesVisitadas,0);mundo.limparOfensivaGrom();
        mudar(Estado.DESPERTANDO,2.8);inimigo.corpo.posicionar(1070,solo-inimigo.corpo.altura);atualizarPose();
    }
    private void exigirLaboratorio(){if(!mundo.isLaboratorioGrom())throw new IllegalStateException("Disponivel somente no laboratorio isolado de Grom");}
}
