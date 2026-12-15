package controller;

import model.*;
import persistence.GerenciadorSave;
import exception.ItemNaoEncontradoException;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.util.*;

/** Simulacao do modo lateral. Nao depende de telas, temporizadores ou teclado Swing. */
public final class MundoAcao {
    public enum EstadoIA { PATRULHA, PERSEGUICAO, PREPARACAO, RECUPERACAO, MORTO }
    public enum AcaoResidencia {
        ENTRAR(.64,.32), SAIR(.64,.32), ACOMODAR(.36,0), LEVANTAR(.38,0), DESCANSAR(2.95,1.40), COZINHAR(1.15,.85),
        PREPARAR_E_COMER(1.8,1.45), COMER(.75,.45);

        final double duracao, concluir;
        AcaoResidencia(double duracao,double concluir) { this.duracao=duracao;this.concluir=concluir; }
    }
    public static final class Comandos {
        public boolean esquerda, direita, correr, defender, baixo;
        public boolean pulo, soltarPulo, ataque, especial, esquiva, interagir, item, meditar, gelo;
        public void limparEventos() { pulo=soltarPulo=ataque=especial=esquiva=interagir=item=meditar=gelo=false; }
    }
    public static final class Inimigo {
        public final String id, tipo;
        public final Monstro personagem;
        public final CorpoPlataforma corpo;
        public CombateGrom grom;
        public EstadoIA estado = EstadoIA.PATRULHA;
        public double animacao, golpeVisual, preparacaoTotal;
        public double tempo, direcao = -1, lentidao, queimadura, morte, investida;
        public int padrao, faseAnterior=1, poderPreparado=-1;
        public double transicaoFase;
        public final double origem;
        public boolean premiado;
        public double clarão, recuo, impulso;
        Inimigo(RegiaoEldoria.Encontro e) {
            id=e.id(); tipo=e.tipo(); origem=e.x();
            personagem = switch(tipo) {
                case "chefe" -> new GuardiaoRaizes();
                case "miniboss" -> new Demonio("Sentinela do Eco");
                case "soldado", "arqueiro", "escudo", "veloz", "flor", "xama" -> new Vegetal(tipo);
                case "mago" -> new Necromante("Tecelao de sombras");
                default -> new Esqueleto(switch(tipo) { case "arqueiro" -> "Arqueiro ossudo"; case "escudo" -> "Sentinela ossudo"; case "voador" -> "Eco alado"; default -> "Errante do Veu"; });
            };
            corpo=new CorpoPlataforma(e.x(), tipo.equals("chefe")?340:e.y(), tipo.equals("chefe")?120:tipo.equals("miniboss")?55:32, tipo.equals("chefe")?160:tipo.equals("miniboss")?76:52);
            tempo=.4;
        }
        public boolean vivo() { return personagem.personagemVivo(); }
        public boolean vegetal() { return personagem instanceof Vegetal; }
        public boolean distancia() { return tipo.equals("arqueiro") || tipo.equals("mago") || tipo.equals("flor") || tipo.equals("xama"); }
        public int fase() { return grom!=null?grom.fase():personagem.getVida()>personagem.getVidaTotal()*.65?1:personagem.getVida()>personagem.getVidaTotal()*.30?2:3; }
        public int poder() { return grom!=null?grom.ataque().ordinal():poderPreparado>=0?poderPreparado:padrao % (fase()==1?3: fase()==2?5:6); }
        public boolean chefe() { return tipo.equals("chefe"); }
    }
    public static final class Projetil {
        private static long proximo;
        public final long id=proximo++;
        public boolean deGrom;
        public double x,y,vx,vy,vida=2.4;
        public final int dano;
        public final boolean hostil;
        public final String elemento;
        public Projetil(double x,double y,double vx,double vy,int dano,boolean hostil,String elemento) {
            this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.dano=dano;this.hostil=hostil;this.elemento=elemento;
        }
    }
    public static final class Efeito {
        public final double x,y;
        public final String tipo, texto;
        public double vida, total;
        Efeito(double x,double y,String tipo,String texto,double duracao) {this.x=x;this.y=y;this.tipo=tipo;this.texto=texto;vida=total=duracao;}
    }
    public static final class Perigo {
        public double x, espera, vida=.38;
        public final double largura;
        public final String tipo;
        Perigo(double x,double largura,double espera,String tipo) {this.x=x;this.largura=largura;this.espera=espera;this.tipo=tipo;}
    }
    /** Adaptador de impacto: os ataques polimorficos existentes calculam seus golpes uma unica vez. */
    private static final class Impacto extends Personagem {
        int dano;
        Impacto() { super("alvo",1,1,0,0); }
        public void atacar(Personagem p) { }
        public void habilidadeEspecial(Personagem p) { }
        @Override public void receberDano(int valor) { dano=valor; }
    }
    private final GerenciadorJogo jogo;
    private final Personagem heroi;
    private final Inventario bolsa;
    private final Comandos comandos = new Comandos();
    private final CorpoPlataforma corpo = new CorpoPlataforma(150,420,30,54);
    private RegiaoEldoria.Mapa mapa;
    private final List<Inimigo> inimigos=new ArrayList<>();
    private final List<Projetil> projeteis=new ArrayList<>();
    private final List<Efeito> efeitos=new ArrayList<>();
    private final List<Perigo> perigos=new ArrayList<>();
    private final Set<String> fatos=new HashSet<>();
    private final Set<String> derrotados=new HashSet<>();
    private final Set<String> acertos=new HashSet<>();
    private double energia=100, invulneravel, esquiva, recargaEsquiva, ataqueTempo=-1, comboTempo, meditacao, reservaIA;
    private double checkpointX=1550, checkpointY=440;
    private int checkpointMapa, moedas=35, combo, danoAtaque, direcao=1, mortes;
    private boolean ataqueEspecial, gelo, disparou, dificil, intro=true, vitoria;
    private String mensagem="Voce desperta perto de Eldoria. Encontre Lia, a cronista.", dialogo="";
    private String som="";
    private double recuo, velocidadeRecuo;
    private double passos;
    private double hitstop, tremor, ataquePendente;
    private double meditacaoVisual;
    private boolean laboratorioGrom;
    private long numeroAtaque;
    private java.nio.file.Path arquivoSave=GerenciadorSave.caminhoPadrao();
    private AcaoResidencia acaoResidencia;
    private double tempoResidencia;
    private boolean alinhandoCama;
    private Alimento.Receita receitaPendente;
    private Alimento alimentoPendente;

    MundoAcao(GerenciadorJogo jogo, Personagem heroi) {
        this.jogo=jogo; this.heroi=heroi; bolsa=new Inventario(heroi);
        bolsa.adicionarItem(new Arma(isMago()?"Cajado de aprendiz":"Espada de viajante","Arma inicial",4));
        try { bolsa.equiparArma(bolsa.listarItens().get(0).getNome()); } catch(ItemNaoEncontradoException e) { throw new IllegalStateException(e); }
        adicionarPocao(); adicionarPocao(); carregarMapa(0,150,440);
    }
    public void atualizar(double dt) {
        if (!Double.isFinite(dt) || dt<=0 || dt>.1) return;
        if (acaoResidencia!=null) {
            atualizarResidencia(dt);
            comandos.limparEventos();
            return;
        }
        if (intro || !dialogo.isEmpty() || vitoria) { comandos.limparEventos(); return; }
        for(Inimigo i:inimigos)if(i.grom!=null&&i.grom.bloqueiaEntrada()){
            corpo.vx=0;corpo.atualizar(dt,mapa.blocos());i.grom.atualizar(dt);comandos.limparEventos();return;
        }
        tremor = Math.max(0, tremor - dt);
        meditacaoVisual = Math.max(0, meditacaoVisual - dt);
        if (hitstop > 0) { hitstop = Math.max(0, hitstop - dt); return; }
        ataquePendente = Math.max(0, ataquePendente - dt);
        invulneravel=Math.max(0,invulneravel-dt); esquiva=Math.max(0,esquiva-dt); recargaEsquiva=Math.max(0,recargaEsquiva-dt);
        reservaIA=Math.max(0,reservaIA-dt); energia=Math.min(100,energia+dt*(comandos.defender?6:22)); comboTempo-=dt;
        if (!heroi.personagemVivo()) {
            comandos.limparEventos(); return;
        }
        if (comandos.esquiva && recargaEsquiva<=0 && energia>=25) {
            energia-=25; esquiva=.22; invulneravel=.28; recargaEsquiva=.85;
            efeitos.add(new Efeito(corpo.centroX(),corpo.y+25,isMago()?"teleporte":"poeira","",.4)); som="esquiva";
        }
        if (comandos.pulo) { if(comandos.baixo) corpo.descer(); else corpo.pedirPulo(); }
        if (comandos.soltarPulo) corpo.soltarPulo();
        int eixo=(comandos.direita?1:0)-(comandos.esquerda?1:0);
        if (eixo!=0 && esquiva<=0 && ataqueTempo<0) direcao=eixo;
        double velocidade=comandos.correr && energia>10?290:205;
        if (comandos.correr && eixo!=0) energia=Math.max(0,energia-12*dt);
        double alvoVelocidade=eixo*velocidade*(comandos.defender?.4:1)*(ataqueTempo>=0?.66:1);
        double aceleracao=eixo==0?3400:isMago()?3000:2500;
        if(!corpo.noChao)aceleracao*=.8;
        corpo.vx += Math.max(-aceleracao*dt,Math.min(aceleracao*dt,alvoVelocidade-corpo.vx));
        if(esquiva>0)corpo.vx=direcao*(isMago()?690:570);
        if(recuo>0){recuo-=dt;corpo.vx=velocidadeRecuo;}
        boolean estavaNoChao=corpo.noChao;double queda=corpo.vy;
        corpo.atualizar(dt,mapa.blocos()); corpo.x=Math.max(0,Math.min(mapa.largura()-corpo.largura,corpo.x));
        if(!estavaNoChao&&corpo.noChao&&queda>180){efeitos.add(new Efeito(corpo.centroX(),corpo.base()-20,"poeira","",.35));som="aterrissar";}
        if(estavaNoChao&&corpo.vy<0)som="pulo";
        passos-=dt;if(corpo.noChao&&Math.abs(corpo.vx)>10&&passos<=0){som="passo";passos=.32;}
        if (corpo.y>660) { ferir(30,corpo.centroX(),true); corpo.posicionar(Math.max(100,corpo.x-200),300); invulneravel=1.4; }
        if (comandos.ataque || comandos.especial || comandos.gelo) iniciarAtaque(comandos.especial || comandos.gelo,comandos.gelo);
        atualizarAtaque(dt);
        if (comandos.item) usarPocao();
        if (comandos.meditar && isMago() && meditacao<=0) {
            meditacaoVisual=.65;
            meditacao=1.2; ((Mago)heroi).meditar(); mensagem="Meditacao: +30 mana. Voce continua vulneravel.";
            efeitos.add(new Efeito(corpo.centroX(),corpo.y+20,"cura","+MANA",.8));
        }
        meditacao=Math.max(0,meditacao-dt);
        for (Inimigo inimigo : new ArrayList<>(inimigos)) atualizarIA(inimigo,dt);
        atualizarProjeteis(dt);
        for (Perigo perigo : perigos) {
            perigo.espera-=dt;
            if(perigo.espera<=0) {
                perigo.vida-=dt;
                if(corpo.forma().intersects(new Rectangle2D.Double(perigo.x-perigo.largura/2,430,perigo.largura,70))) ferir(32,perigo.x,false);
            }
        }
        perigos.removeIf(p->p.vida<=0);
        for(Efeito e:efeitos)e.vida-=dt;
        efeitos.removeIf(e->e.vida<=0);
        if(comandos.interagir) interagir();
        comandos.limparEventos();
    }
    private void iniciarAtaque(boolean especial,boolean congelar) {
        if(ataqueTempo>=0 || esquiva>0) {
            if(!especial&&ataqueTempo>=.20)ataquePendente=.25;
            return;
        }
        if(especial && (isMago()?((Mago)heroi).getMana()<30:((Guerreiro)heroi).getFuria()<100)) {
            mensagem=isMago()?"Precisa de 30 mana. R medita.":"Furia insuficiente. Ataques geram furia.";return;
        }
        Impacto impacto=new Impacto();
        if(especial) heroi.habilidadeEspecial(impacto); else heroi.atacar(impacto);
        combo=comboTempo>0?(combo%3)+1:1; comboTempo=.95;
        danoAtaque=impacto.dano+(bolsa.getAtaqueTotal()-heroi.getAtaque());
        if(combo==3&&!especial)danoAtaque=(int)(danoAtaque*1.3);
        ataqueTempo=0; ataqueEspecial=especial; gelo=congelar; disparou=false; acertos.clear();
        numeroAtaque++;
        som=isMago()?"magia-"+getElementoAtaque():"espada";
    }
    private void atualizarAtaque(double dt) {
        if(ataqueTempo<0)return;
        ataqueTempo+=dt;
        if(isMago()) {
            if(ataqueTempo>=.14&&!disparou) {
                disparou=true;
                Projetil magia=new Projetil(corpo.centroX()+direcao*24,corpo.y+21,direcao*(ataqueEspecial?440:530),0,danoAtaque,false,gelo?"gelo":ataqueEspecial?"fogo":"arcano");
                magia.vida=.9;projeteis.add(magia);
            }
        } else if(ataqueTempo>=.12&&ataqueTempo<=.30) {
            double alcance=ataqueEspecial?145:84;
            Rectangle2D caixa=new Rectangle2D.Double(ataqueEspecial?corpo.centroX()-alcance:direcao>0?corpo.centroX():corpo.centroX()-alcance,corpo.y-12,ataqueEspecial?alcance*2:alcance,corpo.altura+24);
            for(Inimigo i:inimigos) {
                if(i.grom!=null)i.grom.atingirFlor(caixa,"espada"+numeroAtaque);
                if(i.vivo()&&caixa.intersects(i.grom!=null?i.grom.hurtbox():i.corpo.forma())&&acertos.add(i.id)) atingir(i,danoAtaque,"fisico",caixa);
            }
        }
        if(ataqueTempo>(ataqueEspecial?.62:combo==3?.50:.42)) {
            ataqueTempo=-1;
            if(ataquePendente>0){ataquePendente=0;iniciarAtaque(false,false);}
        }
    }
    private void atingir(Inimigo i,int dano,String elemento) {
        atingir(i,dano,elemento,null);
    }
    private void atingir(Inimigo i,int dano,String elemento,Rectangle2D area) {
        if(!i.vivo())return;
        if(i.grom!=null){
            int danoReal=i.grom.receberGolpe(dano,elemento,ataqueEspecial||combo==3,area!=null&&i.grom.nucleo().intersects(area));
            if(danoReal>0){efeitos.add(new Efeito(i.corpo.centroX(),i.corpo.base()-95,"impacto-"+elemento,"-"+danoReal,.55));hitstop=ataqueEspecial?.035:.012;}
            return;
        }
        if(i.chefe() && i.transicaoFase>0)return;
        if(i.chefe() && i.estado==EstadoIA.RECUPERACAO && i.tempo<.9 && i.investida<=0)dano=(int)(dano*1.4);
        if(i.tipo.equals("escudo")&&i.estado!=EstadoIA.RECUPERACAO&&Math.signum(corpo.centroX()-i.corpo.centroX())==i.direcao) dano=(int)(dano*.45);
        int antes=i.personagem.getVida(); i.personagem.receberDano(dano);
        i.clarão=.12;
        if(!i.chefe()){i.recuo=.10;i.impulso=direcao*110;}
        boolean forte=ataqueEspecial||combo==3;
        if(!elemento.equals("queimadura")){hitstop=forte?.045:.016;tremor=forte?.16:.065;}
        if(elemento.equals("gelo"))i.lentidao=3;
        if(elemento.equals("fogo"))i.queimadura=2;
        efeitos.add(new Efeito(i.corpo.centroX(),i.corpo.y,"impacto-"+elemento,"-"+(antes-i.personagem.getVida()),.55)); som="impacto";
        if(!i.chefe() && !i.tipo.equals("miniboss")) {i.estado=EstadoIA.RECUPERACAO;i.tempo=.25;}
        if(!i.vivo()&&!i.premiado) {
            i.premiado=true;i.estado=EstadoIA.MORTO;i.morte=0;derrotados.add(i.id);
            int xp=i.personagem.getRecompensaXP();jogo.recompensarAcao(xp);moedas+=i.chefe()?90:i.tipo.equals("miniboss")?45:10;
            efeitos.add(new Efeito(i.corpo.centroX(),i.corpo.y,"cura","+"+xp+" XP",1.4));
            if(i.chefe()) {fatos.add("grom");mensagem="Grom cai. Ele sussurra: os selos eram fechaduras, nao armas...";som="chefe";}
            else if(i.tipo.equals("miniboss"))mensagem="A Sentinela caiu! A memoria no fundo da caverna esta livre.";
        }
    }
    private void atualizarIA(Inimigo i,double dt) {
        if(i.grom!=null){i.grom.atualizar(dt);return;}
        i.clarão=Math.max(0,i.clarão-dt);
        if(!i.vivo()) {i.morte+=dt;return;}
        i.animacao+=dt;i.golpeVisual=Math.max(0,i.golpeVisual-dt);
        i.tempo-=dt;i.lentidao=Math.max(0,i.lentidao-dt);
        if(i.queimadura>0) {double antes=i.queimadura;i.queimadura-=dt;if((int)(antes*2)!=(int)(Math.max(0,i.queimadura)*2))atingir(i, i.personagem.getDefesa()+2,"queimadura");}
        if(!i.vivo())return;
        double distancia=corpo.centroX()-i.corpo.centroX();
        boolean longe=Math.abs(distancia)>620;
        if(i.estado==EstadoIA.PREPARACAO) {
            i.corpo.vx=0;
            if(i.tempo<=0) {
                executarAtaqueInimigo(i);i.estado=EstadoIA.RECUPERACAO;i.tempo=i.chefe()?1.65:.85;
            }
        } else if(i.estado==EstadoIA.RECUPERACAO) {
            i.corpo.vx=0;
            if(i.tempo<=0)i.estado=EstadoIA.PERSEGUICAO;
        } else {
            i.estado=longe?EstadoIA.PATRULHA:EstadoIA.PERSEGUICAO;
            if(!longe)i.direcao=distancia>=0?1:-1;
            else if(Math.abs(i.corpo.x-i.origem)>115)i.direcao=i.corpo.x>i.origem?-1:1;
            double alcance=i.chefe()?440:i.distancia()||i.tipo.equals("voador")?390:84;
            if(Math.abs(distancia)<alcance&&Math.abs(corpo.y-i.corpo.y)<190&&reservaIA<=0&&i.tempo<=0) {
                i.estado=EstadoIA.PREPARACAO;i.tempo=i.chefe()?1.1:i.tipo.equals("escudo")?.95:dificil?.40:.65;i.preparacaoTotal=i.tempo;
                reservaIA=dificil?.32:.65;i.padrao++;
                if(i.chefe())i.poderPreparado=i.padrao%(i.fase()==1?3:i.fase()==2?5:6);
                if(i.chefe())mensagem=switch(i.poder()){case 0 -> "ESMAGAMENTO: salte a onda!";case 1 -> "RAIZES: saia das marcas no solo!";case 2 -> "INVESTIDA: esquive ou salte!";case 3 -> "ESPINHOS: procure espacos seguros!";case 4 -> "CORRUPCAO: afaste-se das marcas!";default -> "IRA DA FLORESTA: observe o terreno!";};
            } else {
                double velocidade=i.tipo.equals("veloz")?145:i.chefe()?75:84;
                if(longe)velocidade=32;
                if(i.lentidao>0)velocidade*=.4;
                if(i.distancia()&&Math.abs(distancia)<170)i.corpo.vx=-i.direcao*velocidade;
                else i.corpo.vx=i.direcao*velocidade;
                boolean apoio=mapa.blocos().stream().anyMatch(b->b.forma().contains(i.corpo.centroX()+Math.signum(i.corpo.vx)*(i.corpo.largura/2+18),i.corpo.base()+8));
                if(i.corpo.noChao&&!apoio) {i.corpo.vx=0;if(longe)i.direcao*=-1;}
            }
        }
        if(i.recuo>0){i.recuo-=dt;i.corpo.vx=i.impulso;}
        if(i.tipo.equals("voador")) {i.corpo.vy=Math.signum(corpo.y-50-i.corpo.y)*45;i.corpo.atualizarVoo(dt,mapa.blocos());}
        else i.corpo.atualizar(dt,mapa.blocos());
        i.corpo.x=Math.max(5,Math.min(mapa.largura()-i.corpo.largura-5,i.corpo.x));
    }
    private void executarAtaqueInimigo(Inimigo i) {
        i.golpeVisual=.30;
        if(i.tipo.equals("escudo") && i.padrao%3==0) {
            for(int d=-1;d<=1;d+=2)projeteis.add(new Projetil(i.corpo.centroX(),i.corpo.base()-20,d*210,0,22,true,"onda"));
            return;
        }
        if(i.tipo.equals("flor") && i.padrao%2==0) { perigos.add(new Perigo(corpo.centroX(),80,.85,"esporos")); return; }
        if(i.tipo.equals("xama") && i.padrao%2==0) { perigos.add(new Perigo(corpo.centroX(),48,.9,"raiz")); return; }
        if(i.distancia()||i.tipo.equals("voador")) {
            double dx=corpo.centroX()-i.corpo.centroX(),dy=corpo.y+24-i.corpo.y-20,dist=Math.max(1,Math.hypot(dx,dy));
            projeteis.add(new Projetil(i.corpo.centroX(),i.corpo.y+20,dx/dist*260,dy/dist*260,i.personagem.getAtaque()+10,true,i.vegetal()?"espinho":i.tipo.equals("mago")?"sombra":"osso"));
        } else if(Math.abs(corpo.centroX()-i.corpo.centroX())<110&&Math.abs(corpo.y-i.corpo.y)<75) {
            Impacto impacto=new Impacto();
            if(i.padrao%3==0)i.personagem.habilidadeEspecial(impacto);else i.personagem.atacar(impacto);
            ferir(impacto.dano+9,i.corpo.centroX(),false);
        }
    }
    private void atualizarProjeteis(double dt) {
        for(Projetil p:new ArrayList<>(projeteis)) {
            p.x+=p.vx*dt;p.y+=p.vy*dt;p.vida-=dt;
            Rectangle2D caixa=new Rectangle2D.Double(p.x-9,p.y-9,18,p.elemento.equals("onda")||p.elemento.equals("onda-grom")?23:18);
            if(p.deGrom&&p.elemento.equals("onda-grom"))caixa=new Rectangle2D.Double(p.x-12,p.y-8,24,16);
            if(p.hostil&&corpo.forma().intersects(caixa)) {ferir(p.dano,p.x,false);p.vida=0;}
            if(!p.hostil) for(Inimigo i:inimigos){
                if(i.grom!=null&&i.grom.atingirFlor(caixa,"magia"+p.id)){p.vida=0;break;}
                if(i.vivo()&&(i.grom!=null?i.grom.hurtbox():i.corpo.forma()).intersects(caixa)) {
                atingir(i,p.dano,p.elemento,caixa);p.vida=0;
                if(p.elemento.equals("fogo"))for(Inimigo outro:inimigos)if(outro!=i&&outro.vivo()&&Math.abs(outro.corpo.centroX()-p.x)<110)atingir(outro,p.dano/2,"fogo");
                break;
            }}
            for(CorpoPlataforma.Bloco b:mapa.blocos())if(!b.atravessavel()&&b.forma().intersects(caixa))p.vida=0;
        }
        projeteis.removeIf(p->p.vida<=0||p.x<0||p.x>mapa.largura());
    }
    private void ferir(int dano,double origem,boolean queda) {
        for(Inimigo i:inimigos)if(i.grom!=null&&i.grom.pacifico()&&!queda)return;
        if(invulneravel>0&&!queda||!heroi.personagemVivo())return;
        boolean contraGrom=mapa.id()==4&&inimigos.stream().anyMatch(i->i.grom!=null);
        boolean protege=comandos.defender&&(!contraGrom||ataqueTempo<0)&&(isMago()||Math.signum(origem-corpo.centroX())==direcao);
        int custoDefesa=contraGrom?32:15;
        if(protege&&energia>=custoDefesa&&!queda) {energia-=custoDefesa;dano=(int)(dano*.35);efeitos.add(new Efeito(corpo.centroX(),corpo.y+25,"escudo","DEFESA",.5));}
        int antes=heroi.getVida();heroi.receberDano(dano);invulneravel=.85;
        tremor=.14;
        if(!protege){ataqueTempo=-1;ataquePendente=0;}
        efeitos.add(new Efeito(corpo.centroX(),corpo.y,"dano","-"+(antes-heroi.getVida()),.7));som="dano";
        if(!comandos.defender) {recuo=.13;velocidadeRecuo=Math.signum(corpo.centroX()-origem)*145;corpo.vy=-140;}
        if(!heroi.personagemVivo()) {mortes++;mensagem="O Veu recolheu parte de suas moedas. ENTER retorna ao ultimo descanso.";som="morte";}
    }
    private void usarPocao() {
        try {int antes=heroi.getVida();bolsa.usarPocao("Pocao de vida");if(heroi.getVida()>antes){efeitos.add(new Efeito(corpo.centroX(),corpo.y,"cura","+VIDA",.7));som="cura";}}
        catch(ItemNaoEncontradoException e){mensagem=e.getMessage();}
    }
    private void adicionarPocao(){
        if(bolsa.listarItens().size()>=62){moedas+=10;return;}
        bolsa.adicionarItem(new Pocao("Pocao de vida","Recupera 40 de vida",40));
    }

    private void interagir() {
        RegiaoEldoria.Ponto p=pontoProximo();
        if(p==null){mensagem="Aproxime-se de alguem ou de um objeto e pressione E.";return;}
        switch(p.tipo()) {
            case "interior" -> iniciarAcaoResidencia(naCasaLia()?AcaoResidencia.SAIR:AcaoResidencia.ENTRAR);
            case "cama" -> {
                iniciarAcaoResidencia(AcaoResidencia.ACOMODAR);
                alinhandoCama=true;
            }
            case "cozinha" -> dialogo="cozinhaLia";
            case "leitura" -> dialogo="notasLia";
            case "despensa" -> abrirDespensaLia();
            case "saida" -> {
                if(mapa.id()==4&&!fatos.contains("grom")){mensagem="A arena esta selada. Derrote Grom ou retorne pelo checkpoint apos cair.";return;}
                int anterior=mapa.id();
                carregarMapa(p.destino(),p.destino()<anterior?RegiaoEldoria.criar(p.destino()).largura()-220:150,440);
                if(p.destino()==1&&anterior==2)corpo.posicionar(2150,440);
                if(p.destino()==4&&!fatos.contains("grom")) {dialogo="entradaGrom";mensagem="GROM: Voces quebraram o juramento. Agora as raizes cobrarao a divida.";}
                salvar();
            }
            case "descanso" -> {
                if(inimigos.stream().anyMatch(i->i.vivo()&&Math.abs(i.corpo.x-corpo.x)<350)){mensagem="Inimigos proximos. Afaste-os para descansar.";return;}
                checkpointMapa=mapa.id();checkpointX=p.x()-15;checkpointY=p.y()-54;
                jogo.restaurarVidaAcao(); if(isMago())((Mago)heroi).restaurarMana(((Mago)heroi).getManaTotal());energia=100;
                mensagem="Descanso: vida e recursos restaurados. Progresso salvo.";salvar();som="cura";
            }
            case "coleta","bau","runa","reliquia","atalho","selo" -> coletar(p);
            default -> {
                dialogo=p.id();
                mensagem=switch(p.id()) {
                    case "lia" -> fatos.contains("grom")?"Lia: ele reconheceu voce... O primeiro selo lembra de seu antigo guardiao.":"Lia: meu irmao Tomas desapareceu na caverna. Voce poderia procura-lo?";
                    case "irmao" -> "Tomas: a Sentinela guarda uma memoria. Grom nao foi o primeiro a trair o juramento.";
                    case "ferreiro" -> "Borin: meu aco pode enfrentar as raizes. Aprimore sua arma por 40 moedas.";
                    default -> "Mira: traga duas ervas lunares. Vendo pocoes por 15 moedas e posso cura-lo por 10.";
                };
            }
        }
    }

    private void abrirDespensaLia() {
        if (fatos.contains("despensaLia")) {
            mensagem="A despensa de Lia já foi recolhida.";
            return;
        }
        if (bolsa.listarItens().size()>GerenciadorSave.LIMITE_ITENS-6) {
            mensagem="Libere seis espaços no inventário para recolher os ingredientes.";
            return;
        }
        for (Ingrediente.Tipo tipo : Ingrediente.Tipo.values()) {
            bolsa.adicionarItem(new Ingrediente(tipo));
            bolsa.adicionarItem(new Ingrediente(tipo));
        }
        fatos.add("despensaLia");
        mensagem="Despensa: duas ervas, duas raízes e duas porções de menta.";
        som="cura";
        salvar();
    }

    public void prepararRefeicao(Alimento.Receita receita, boolean consumir) {
        if (!dialogo.equals("cozinhaLia") || acaoResidencia!=null) return;
        if (!bolsa.temIngredientes(receita)) {
            mensagem="Faltam ingredientes para " + receita.nome() + ".";
            return;
        }
        if (consumir && !receita.podeConsumir(heroi)) {
            mensagem=avisoConsumo(receita);
            return;
        }
        receitaPendente=receita;
        iniciarAcaoResidencia(consumir?AcaoResidencia.PREPARAR_E_COMER:AcaoResidencia.COZINHAR);
    }

    public void fecharInteracaoResidencia() {
        if (dialogo.equals("camaLia")) iniciarAcaoResidencia(AcaoResidencia.LEVANTAR);
        else if (dialogo.equals("cozinhaLia") || dialogo.equals("notasLia")) dialogo="";
    }

    private String avisoConsumo(Alimento.Receita receita) {
        if (receita==Alimento.Receita.INFUSAO) return isMago()?"A mana já está cheia.":"A infusão recupera mana de Magos.";
        return "A vida já está cheia.";
    }

    private void iniciarAcaoResidencia(AcaoResidencia acao) {
        acaoResidencia=acao;
        tempoResidencia=0;
        dialogo="";
        corpo.vx=0;
        ataqueTempo=-1;
        ataquePendente=esquiva=0;
        comandos.limparEventos();
        som=switch (acao) {
            case ENTRAR,SAIR -> "porta";
            case DESCANSAR,ACOMODAR -> "descansar";
            case LEVANTAR -> "";
            case COZINHAR,PREPARAR_E_COMER -> "preparar";
            case COMER -> "comer";
        };
    }

    private void atualizarResidencia(double dt) {
        AcaoResidencia acao=acaoResidencia;
        if (acao==AcaoResidencia.ACOMODAR && alinhandoCama) {
            double distancia=RegiaoEldoria.CAMA_LIA-corpo.centroX();
            if (Math.abs(distancia)>.01 || !corpo.noChao) {
                corpo.vx=Math.copySign(Math.min(Math.abs(distancia)/dt,
                        Math.min(136,Math.sqrt(1800*Math.abs(distancia))+12)),distancia);
                if (Math.abs(corpo.vx)>8) direcao=(int)Math.signum(distancia);
                corpo.atualizar(dt,mapa.blocos());
                tempoResidencia+=dt;
                if (tempoResidencia>.95) { corpo.vx=0; acaoResidencia=null; alinhandoCama=false; }
                return;
            }
            alinhandoCama=false;
            tempoResidencia=0;
            direcao=1;
        }
        double anterior=tempoResidencia;
        tempoResidencia=Math.min(acao.duracao,anterior+dt);
        if ((acao==AcaoResidencia.ENTRAR || acao==AcaoResidencia.SAIR) && tempoResidencia<acao.concluir) {
            double alvo=acao==AcaoResidencia.ENTRAR?RegiaoEldoria.PORTA_LIA:RegiaoEldoria.PORTA_INTERNA_LIA;
            double distancia=alvo-corpo.centroX();
            corpo.vx=Math.max(-150,Math.min(150,distancia/dt));
            if (Math.abs(corpo.vx)>12) direcao=(int)Math.signum(corpo.vx);
        } else corpo.vx=0;
        corpo.atualizar(dt,mapa.blocos());
        if (anterior<acao.concluir && tempoResidencia>=acao.concluir) {
            switch (acao) {
                case ENTRAR,SAIR -> {
                    boolean entrar=acao==AcaoResidencia.ENTRAR;
                    carregarMapa(entrar?RegiaoEldoria.CASA_LIA:0,entrar?78:RegiaoEldoria.PORTA_LIA-36,446);
                    mensagem=entrar?"Casa de Lia":"Vila de Eldoria";
                    salvar();
                }
                case DESCANSAR -> {
                    checkpointMapa=mapa.id();checkpointX=RegiaoEldoria.CAMA_LIA-corpo.largura/2;checkpointY=500-corpo.altura;
                    jogo.restaurarVidaAcao();
                    if (heroi instanceof Mago mago) mago.restaurarMana(mago.getManaTotal());
                    // A fúria é gerada no combate, como nos demais pontos de descanso.
                    energia=100;
                    recuo=invulneravel=recargaEsquiva=meditacao=meditacaoVisual=comboTempo=0;
                    mensagem=isMago()?"Vida, mana e energia restauradas. Progresso salvo."
                        :"Vida e energia restauradas. Progresso salvo.";
                    salvar();
                    som="cura";
                }
                case COZINHAR,PREPARAR_E_COMER -> {
                    boolean comer=acao==AcaoResidencia.PREPARAR_E_COMER;
                    if (bolsa.preparar(receitaPendente,comer)) {
                        if (comer) registrarRefeicao(receitaPendente);
                        else {
                            mensagem="Adicionado ao inventário · "+receitaPendente.nome();
                            som="menu";
                        }
                        salvar();
                    } else mensagem="O preparo foi cancelado. Confira os ingredientes e os atributos.";
                }
                case COMER -> {
                    if (bolsa.consumirAlimento(alimentoPendente)) {
                        registrarRefeicao(alimentoPendente.receita());
                        salvar();
                    }
                }
            }
        }
        if (tempoResidencia>=acao.duracao) {
            if (acao==AcaoResidencia.ACOMODAR) dialogo="camaLia";
            acaoResidencia=null;
            receitaPendente=null;
            alimentoPendente=null;
        }
    }

    private void registrarRefeicao(Alimento.Receita receita) {
        mensagem="Refeição consumida · "+receita.nome()+" · "+receita.beneficio();
        efeitos.add(new Efeito(corpo.centroX(),corpo.y,"cura",receita.resultado(),.85));
        som="cura";
    }
    private void coletar(RegiaoEldoria.Ponto p) {
        if(fatos.contains(p.id())){
            if(p.tipo().equals("atalho")){carregarMapa(0,2100,440);mensagem="A ponte antiga levou voce de volta a Eldoria.";salvar();}
            else if(p.tipo().equals("selo")&&!vitoria){dialogo="final";mensagem="Restaurar o selo ou libertar a memoria de Grom?";}
            else mensagem="Voce ja recolheu esta descoberta.";return;
        }
        if(p.id().equals("reliquia")&&!derrotados.contains("sentinela")){mensagem="A Sentinela do Eco protege a memoria.";return;}
        if(p.tipo().equals("selo")&&!fatos.contains("grom")){mensagem="Derrote o guardiao para alcancar o selo.";return;}
        fatos.add(p.id());som="cura";
        switch(p.tipo()) {
            case "bau" -> {if(p.id().equals("bau2")){Arma arma=new Arma(isMago()?"Cajado do Eco":"Lamina do Eco","Encontrada na caverna",12);bolsa.adicionarItem(arma);try{bolsa.equiparArma(arma.getNome());}catch(ItemNaoEncontradoException e){throw new IllegalStateException(e);}}else{moedas+=25;adicionarPocao();}}
            case "selo" -> {dialogo="final";mensagem="A memoria revela: voce ajudou a criar o Veu. Restaurar o selo ou libertar Grom?";}
            case "atalho" -> {mensagem="Atalho desbloqueado: E na ponte retorna a Eldoria.";}
            default -> { }
        }
        if(!p.tipo().equals("selo")&&!p.tipo().equals("atalho"))mensagem="Encontrado: "+p.nome()+". Consulte o diario (O).";
        if(p.tipo().equals("runa"))efeitos.add(new Efeito(p.x(),p.y()-30,"cura","RUNA ATIVA",1));
        salvar();
    }
    public void escolher(int opcao) {
        if (acaoResidencia!=null) return;
        if (dialogo.equals("camaLia")) {
            if (opcao==1) iniciarAcaoResidencia(AcaoResidencia.DESCANSAR);
            else fecharInteracaoResidencia();
            return;
        }
        if (dialogo.equals("notasLia") || dialogo.equals("cozinhaLia")) {
            fecharInteracaoResidencia();
            return;
        }
        switch(dialogo) {
            case "lia" -> {
                if(opcao==1)fatos.add("missaoTomas");
                if(opcao==2&&fatos.contains("tomas")&&!fatos.contains("resgateEntregue")){fatos.add("resgateEntregue");moedas+=45;jogo.recompensarAcao(30);adicionarPocao();mensagem="Missao concluida: Tomas voltou. +45 moedas, +30 XP, pocao.";}
            }
            case "irmao" -> {fatos.add("tomas");mensagem="Tomas retornara a Eldoria. Fale com Lia para receber a recompensa.";}
            case "ferreiro" -> {if(opcao==1&&moedas>=40&&!fatos.contains("forja")&&(bolsa.getArmaEquipada()==null||bolsa.getArmaEquipada().getBonusAtaque()<9)){moedas-=40;fatos.add("forja");Arma arma=new Arma(isMago()?"Cajado temperado":"Espada temperada","Forjada por Borin",9);bolsa.adicionarItem(arma);try{bolsa.equiparArma(arma.getNome());}catch(ItemNaoEncontradoException e){throw new IllegalStateException(e);}mensagem="Arma forjada e equipada.";}else mensagem="Forja indisponivel: exige 40 moedas e arma inferior a +9; uma vez por jornada.";}
            case "mercador" -> {
                if(opcao==1&&moedas>=15&&bolsa.listarItens().size()<62){moedas-=15;adicionarPocao();mensagem="Pocao comprada.";}
                else if(opcao==2&&moedas>=10){moedas-=10;jogo.restaurarVidaAcao();mensagem="Vida restaurada.";}
                else if(opcao==3&&fatos.contains("erva1")&&fatos.contains("erva2")&&!fatos.contains("ervasEntregues")){fatos.add("ervasEntregues");moedas+=35;jogo.recompensarAcao(25);adicionarPocao();mensagem="Ervas entregues. +35 moedas, +25 XP e pocao.";}
                else mensagem="Faltam moedas ou ervas; recompensas nao podem ser repetidas.";
            }
            case "final" -> {fatos.add(opcao==1?"restaurou":"libertou");vitoria=true;mensagem=opcao==1?"O primeiro selo repousa. Eldoria esta segura, mas a voz de Grom desaparece para sempre.":"Grom e libertado. As raizes florescem; voce escolheu confiar nos guardioes, nao nos selos.";}
            default -> { }
        }
        dialogo="";comandos.limparEventos();salvar();
    }
    public List<String> opcoesDialogo() {
        return switch(dialogo) {
            case "camaLia" -> List.of("Descansar e salvar", "Voltar");
            case "notasLia" -> List.of("Fechar o caderno");
            case "lia" -> List.of("1 Aceitar: procurar Tomas","2 Entregar resgate / receber recompensa","3 Voltar");
            case "mercador" -> List.of("1 Comprar pocao (15 moedas)","2 Curar (10 moedas)","3 Entregar duas ervas (+35 moedas)");
            case "ferreiro" -> List.of("1 Forjar arma (+9 ataque / 40 moedas)","2 Voltar");
            case "final" -> List.of("1 Restaurar o selo","2 Libertar a memoria de Grom");
            default -> List.of("1 Continuar");
        };
    }
    public void respawn() {
        if(heroi.personagemVivo())return;
        moedas=(int)(moedas*.85);jogo.restaurarVidaAcao();if(isMago())((Mago)heroi).restaurarMana(((Mago)heroi).getManaTotal());
        energia=100;ataqueTempo=-1;carregarMapa(checkpointMapa,checkpointX,checkpointY);invulneravel=2;
        mensagem="Voce retorna ao ultimo descanso. Perdeu 15% das moedas.";salvar();
    }
    private void carregarMapa(int id,double px,double py) {
        mapa=RegiaoEldoria.criar(id);corpo.posicionar(px,py);ataqueTempo=-1;esquiva=0;
        inimigos.clear();projeteis.clear();perigos.clear();efeitos.clear();
        for(RegiaoEldoria.Encontro e:mapa.encontros())if(!derrotados.contains(e.id())){
            Inimigo i=new Inimigo(e);if(i.chefe())i.grom=new CombateGrom(this,i);inimigos.add(i);
        }
    }
    public void usarItem(int indice) {
        List<Item> itens=bolsa.listarItens();
        if(indice<0||indice>=itens.size()||acaoResidencia!=null)return;
        Item item=itens.get(indice);
        if (item instanceof Alimento refeicao) {
            if (!refeicao.receita().podeConsumir(heroi)) mensagem=avisoConsumo(refeicao.receita());
            else if (naCasaLia()) {
                alimentoPendente=refeicao;
                iniciarAcaoResidencia(AcaoResidencia.COMER);
            } else if (bolsa.consumirAlimento(refeicao)) registrarRefeicao(refeicao.receita());
            return;
        }
        if (item instanceof Ingrediente) {
            mensagem="Use o ingrediente no fogão da casa de Lia.";
            return;
        }
        try{bolsa.usarItem(item.getNome());}catch(ItemNaoEncontradoException|IllegalArgumentException e){mensagem=e.getMessage();}
    }
    public RegiaoEldoria.Ponto pontoProximo() {
        if (acaoResidencia!=null) return null;
        return mapa.pontos().stream().filter(p->!p.tipo().equals("selo")||fatos.contains("grom"))
            .filter(p->Math.abs(p.x()-corpo.centroX())<(naCasaLia()?54:p.tipo().equals("interior")?32:85)
                &&Math.abs(p.y()-corpo.base())<(naCasaLia()||p.tipo().equals("interior")?12:75))
            .min(Comparator.comparingDouble(p->Math.abs(p.x()-corpo.centroX()))).orElse(null);
    }
    public boolean naCasaLia() { return mapa.id()==RegiaoEldoria.CASA_LIA; }
    public AcaoResidencia getAcaoResidencia() { return acaoResidencia; }
    public double getTempoResidencia() { return tempoResidencia; }
    public double opacidadeResidencia() {
        if (acaoResidencia==AcaoResidencia.ENTRAR || acaoResidencia==AcaoResidencia.SAIR)
            return suavizar(1-Math.abs(tempoResidencia-.32)/.32);
        if (acaoResidencia==AcaoResidencia.DESCANSAR)
            return suavizar(Math.min((tempoResidencia-.86)/.43,(2.02-tempoResidencia)/.46));
        return 0;
    }
    public double poseCama() {
        if (dialogo.equals("camaLia")) return 1;
        if (acaoResidencia==null) return 0;
        double t=tempoResidencia;
        return switch (acaoResidencia) {
            case ACOMODAR -> alinhandoCama?0:suavizar(t/.36);
            case LEVANTAR -> 1-suavizar(t/.38);
            case DESCANSAR -> t<2.55
                    ? 1+suavizar(t/.57)*(1-suavizar((t-2.12)/.43))
                    : 1-suavizar((t-2.55)/.40);
            default -> 0;
        };
    }

    private static double suavizar(double valor) {
        double t=Math.max(0,Math.min(1,valor));
        return t*t*(3-2*t);
    }
    public void finalizarIntroducao(){intro=false;}
    public boolean isIntroducao(){return intro;}
    public void setDificil(boolean valor){dificil=valor;}
    public boolean isDificil(){return dificil;}
    public boolean isMago(){return heroi instanceof Mago;}
    public Personagem getHeroi(){return heroi;}
    public Inventario getBolsa(){return bolsa;}
    public CorpoPlataforma getCorpo(){return corpo;}
    public Comandos getComandos(){return comandos;}
    public RegiaoEldoria.Mapa getMapa(){return mapa;}
    public List<Inimigo> getInimigos(){return Collections.unmodifiableList(inimigos);}
    public List<Projetil> getProjeteis(){return Collections.unmodifiableList(projeteis);}
    public List<Efeito> getEfeitos(){return Collections.unmodifiableList(efeitos);}
    public List<Perigo> getPerigos(){return Collections.unmodifiableList(perigos);}
    public Set<String> getFatos(){return Collections.unmodifiableSet(fatos);}
    public String getMensagem(){return mensagem;}
    public String getDialogo(){return dialogo;}
    public double getEnergia(){return energia;}
    public int getCustoDefesa(){return mapa.id()==4&&inimigos.stream().anyMatch(i->i.grom!=null)?32:15;}
    public boolean isDefesaAtiva(){return comandos.defender&&energia>=getCustoDefesa()&&(getCustoDefesa()==15||ataqueTempo<0);}
    public double getInvulneravel(){return invulneravel;}
    public double getEsquiva(){return esquiva;}
    public double getRecargaEsquiva(){return recargaEsquiva;}
    public double getAtaqueTempo(){return ataqueTempo;}
    public int getDirecao(){return direcao;}
    public int getCombo(){return combo;}
    public double getRecuo(){return recuo;}
    public double getTremor(){return tremor;}
    public double getHitstop(){return hitstop;}
    public boolean isAtaqueEspecial(){return ataqueEspecial;}
    public double getMeditacaoVisual(){return meditacaoVisual;}
    public String getElementoAtaque(){return gelo?"gelo":ataqueEspecial?"fogo":"arcano";}
    public int getMoedas(){return moedas;}
    public int getMortes(){return mortes;}
    public boolean isVitoria(){return vitoria;}
    public String consumirSom(){String atual=som;som="";return atual;}
    public List<String> diario() {
        return List.of("OPCIONAL: recuperar a memoria da caverna ["+(fatos.contains("reliquia")?"OK":"pendente")+"]",
            "PRINCIPAL: derrotar Grom ["+(fatos.contains("grom")?"OK":"pendente")+"]",
            "Lia: encontrar Tomas e voltar para entregar ["+(fatos.contains("resgateEntregue")?"concluida":fatos.contains("tomas")?"retorne a Lia":fatos.contains("missaoTomas")?"aceita":"fale com Lia")+"]",
            "Mira: duas ervas lunares ["+(fatos.contains("erva1")?1:0)+" + "+(fatos.contains("erva2")?1:0)+"] "+(fatos.contains("ervasEntregues")?"entregues":""),
            "SEGREDO: arma nas plataformas altas da caverna ["+(fatos.contains("bau2")?"encontrada":"oculta")+"]");
    }

    public void salvar() {
        if(laboratorioGrom)return;
        try {GerenciadorSave.salvar(arquivoSave,dadosSave());}
        catch(IOException e){mensagem="Nao foi possivel salvar: "+e.getMessage();}
    }
    public void definirArquivoSave(java.nio.file.Path caminho){arquivoSave=Objects.requireNonNull(caminho);}
    public void habilitarLaboratorioGrom(){
        if(mapa.id()!=4)throw new IllegalStateException("Abra uma sessao nova na arena antes do laboratorio");
        laboratorioGrom=true;
    }
    void reiniciarProgressoLaboratorio(){
        if(!laboratorioGrom)throw new IllegalStateException("Sessao normal nao pode ser reiniciada pelo laboratorio");
        fatos.remove("grom");fatos.remove("selo");fatos.remove("restaurou");fatos.remove("libertou");derrotados.remove("grom");
        vitoria=false;dialogo="";ataqueTempo=-1;invulneravel=0;energia=100;
        jogo.restaurarVidaAcao();if(isMago())((Mago)heroi).restaurarMana(((Mago)heroi).getManaTotal());else((Guerreiro)heroi).restaurarFuria(0);
    }
    public boolean isLaboratorioGrom(){return laboratorioGrom;}
    public void pularCenaGrom(){for(Inimigo i:inimigos)if(i.grom!=null)i.grom.pularApresentacao();}
    void mensagemGrom(String texto){mensagem=texto;}
    void impactoGrom(double x,double y,String tipo,double intensidade){
        if(efeitos.size()<100)efeitos.add(new Efeito(x,y,tipo,"",tipo.equals("grom-transicao")?1.4:.65));
        tremor=Math.max(tremor,intensidade);som=tipo.equals("grom-rugido")?"grom-rugido":tipo.equals("grom-impacto")?"grom-impacto":"grom-raiz";
    }
    boolean ferirGrom(double proporcao,double origem){
        if(invulneravel>0)return false;
        int antes=heroi.getVida();ferir((int)Math.round(heroi.getVidaTotal()*proporcao*(dificil?1.12:1))+heroi.getDefesa(),origem,false);
        return heroi.getVida()<antes;
    }
    void projetilGrom(double x,double y,double vx,double vy,double proporcao,String tipo){
        if(projeteis.size()>=80)return;
        Projetil p=new Projetil(x,y,vx,vy,(int)(heroi.getVidaTotal()*proporcao*(dificil?1.12:1))+heroi.getDefesa(),true,tipo);
        p.deGrom=true;p.vida=tipo.equals("onda-grom")?2.6:3;projeteis.add(p);
        som=tipo.equals("espinho")?"grom-espinho":tipo.equals("veneno-grom")?"grom-veneno":"grom-impacto";
    }
    void limparOfensivaGrom(){projeteis.removeIf(p->p.deGrom);}
    void premiarGrom(Inimigo i){
        if(i.premiado)return;
        i.premiado=true;i.estado=EstadoIA.MORTO;derrotados.add(i.id);fatos.add("grom");
        if(!laboratorioGrom){jogo.recompensarAcao(i.personagem.getRecompensaXP());moedas+=90;}
        mensagem="Grom repousa. O fragmento do primeiro selo foi libertado. E para recolher.";
        impactoGrom(i.corpo.centroX(),i.corpo.base()-60,"grom-libertacao",.18);salvar();
    }
    public Properties dadosSave() {
        Properties p=new Properties();
        p.setProperty("versao","1");p.setProperty("classe",jogo.getClasseJogador().name());p.setProperty("nome",heroi.getNome());
        if(inimigos.stream().anyMatch(i->i.grom!=null&&i.grom.estado()==CombateGrom.Estado.MORRENDO))p.setProperty("gromDerrotaPendente","true");
        p.setProperty("xp",""+jogo.getXp());p.setProperty("vida",""+heroi.getVida());
        p.setProperty("recurso",""+(isMago()?((Mago)heroi).getMana():((Guerreiro)heroi).getFuria()));
        p.setProperty("mapa",""+mapa.id());p.setProperty("x",""+corpo.x);p.setProperty("y",""+corpo.y);
        p.setProperty("checkpoint",""+checkpointMapa);p.setProperty("cx",""+checkpointX);p.setProperty("cy",""+checkpointY);
        p.setProperty("moedas",""+moedas);p.setProperty("mortes",""+mortes);p.setProperty("dificil",""+dificil);
        p.setProperty("fatos",String.join(",",new TreeSet<>(fatos)));p.setProperty("derrotados",String.join(",",new TreeSet<>(derrotados)));
        List<Item> itens=bolsa.listarItens();
        p.setProperty("itens",""+itens.size());
        for(int i=0;i<itens.size();i++) {
            Item item=itens.get(i);String chave="item."+i+".";
            p.setProperty(chave+"nome",item.getNome());p.setProperty(chave+"descricao",item.getDescricao());
            if (item instanceof Arma arma) {
                p.setProperty(chave+"tipo","arma");p.setProperty(chave+"valor",""+arma.getBonusAtaque());
            } else if (item instanceof Pocao pocao) {
                p.setProperty(chave+"tipo","pocao");p.setProperty(chave+"valor",""+pocao.getQuantidadeCura());
            } else if (item instanceof Ingrediente ingrediente) {
                p.setProperty(chave+"tipo","ingrediente");p.setProperty(chave+"id",ingrediente.tipo().name());
            } else if (item instanceof Alimento alimento) {
                p.setProperty(chave+"tipo","alimento");p.setProperty(chave+"id",alimento.receita().name());
            }
            if(item==bolsa.getArmaEquipada())p.setProperty("equipada",""+i);
        }
        p.putIfAbsent("equipada","-1");return p;
    }
    /** GerenciadorSave valida todo o documento ANTES de a sessao ativa ser alterada. */
    public static MundoAcao carregar(GerenciadorJogo jogo,Properties p) throws IOException {
        GerenciadorSave.validar(p);
        jogo.iniciarJornada(GerenciadorJogo.Classe.valueOf(p.getProperty("classe")),p.getProperty("nome"));
        MundoAcao mundo=jogo.getMundoAcao();
        int xp=Integer.parseInt(p.getProperty("xp")),vida=Integer.parseInt(p.getProperty("vida"));
        jogo.restaurarProgressoAcao(xp,vida);
        int recurso=Integer.parseInt(p.getProperty("recurso"));
        if(mundo.isMago())((Mago)mundo.heroi).restaurarMana(recurso);else((Guerreiro)mundo.heroi).restaurarFuria(recurso);
        mundo.bolsa.listarItens().forEach(item->{try{mundo.bolsa.removerItem(item.getNome());}catch(ItemNaoEncontradoException e){throw new IllegalStateException(e);}});
        int count=Integer.parseInt(p.getProperty("itens"));
        for(int i=0;i<count;i++) {
            String chave="item."+i+".";
            String nome=p.getProperty(chave+"nome"),descricao=p.getProperty(chave+"descricao");
            Item item=switch(p.getProperty(chave+"tipo")) {
                case "arma" -> new Arma(nome,descricao,Integer.parseInt(p.getProperty(chave+"valor")));
                case "pocao" -> new Pocao(nome,descricao,Integer.parseInt(p.getProperty(chave+"valor")));
                case "ingrediente" -> new Ingrediente(Ingrediente.Tipo.valueOf(p.getProperty(chave+"id")));
                case "alimento" -> new Alimento(Alimento.Receita.valueOf(p.getProperty(chave+"id")));
                default -> throw new IOException("Tipo de item inválido");
            };
            mundo.bolsa.adicionarItem(item);
        }
        int equipada=Integer.parseInt(p.getProperty("equipada"));
        if(equipada>=0)try{mundo.bolsa.equiparArma(mundo.bolsa.listarItens().get(equipada).getNome());}catch(ItemNaoEncontradoException e){throw new IOException(e);}
        for(String fato:p.getProperty("fatos").split(","))if(!fato.isEmpty())mundo.fatos.add(fato);
        for(String id:p.getProperty("derrotados").split(","))if(!id.isEmpty())mundo.derrotados.add(id);
        mundo.checkpointMapa=Integer.parseInt(p.getProperty("checkpoint"));mundo.checkpointX=Double.parseDouble(p.getProperty("cx"));mundo.checkpointY=Double.parseDouble(p.getProperty("cy"));
        mundo.moedas=Integer.parseInt(p.getProperty("moedas"));mundo.mortes=Integer.parseInt(p.getProperty("mortes"));mundo.dificil=Boolean.parseBoolean(p.getProperty("dificil"));
        mundo.carregarMapa(Integer.parseInt(p.getProperty("mapa")),Double.parseDouble(p.getProperty("x")),Double.parseDouble(p.getProperty("y")));
        mundo.intro=false;mundo.vitoria=mundo.fatos.contains("restaurou")||mundo.fatos.contains("libertou");
        if(Boolean.parseBoolean(p.getProperty("gromDerrotaPendente","false")))for(Inimigo i:mundo.inimigos)if(i.grom!=null)i.grom.retomarDerrota();
        if(vida<=0)mundo.respawn();return mundo;
    }
}
