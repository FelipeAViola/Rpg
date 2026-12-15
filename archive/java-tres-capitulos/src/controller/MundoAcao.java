package controller;

import model.*;
import persistence.GerenciadorSave;
import exception.ItemNaoEncontradoException;
import java.io.IOException;
import java.util.*;
import static model.AjustesJogabilidade.*;

/** Simulacao do modo lateral. Nao depende de telas, temporizadores ou teclado Swing. */
public final class MundoAcao {
    public enum EstadoIA { PATRULHA, PERSEGUICAO, PREPARACAO, ATAQUE, RECUPERACAO, ATORDOADO, MORTO }
    public static final class Comandos {
        public boolean esquerda, direita, correr, defender, baixo;
        public boolean pulo, soltarPulo, ataque, forte, especial, esquiva, interagir, item, meditar, gelo;
        public void limparEventos() { pulo=soltarPulo=ataque=forte=especial=esquiva=interagir=item=meditar=gelo=false; }
    }
    public static final class Inimigo {
        public final String id, tipo;
        public final Monstro personagem;
        public final CorpoPlataforma corpo;
        public EstadoIA estado = EstadoIA.PATRULHA;
        public double tempo, direcao = -1, lentidao, queimadura, morte, investida;
        public int padrao;
        public final double origem;
        public boolean premiado;
        public double clarão, recuo, impulso;
        public double alvo;
        public double protecaoAtordoamento, recargaSalto;
        public boolean aguardando;
        Inimigo(RegiaoEldoria.Encontro e) {
            id=e.id(); tipo=e.tipo(); origem=e.x();
            personagem = switch(tipo) {
                case "chefe" -> new GuardiaoRaizes();
                case "vespera" -> new GuardiaoSelo("Véspera, a Sineira Afogada", 365, 8, 25, 150);
                case "arquivista" -> new GuardiaoSelo("Arquivista do Breu", 430, 8, 27, 185);
                case "miniboss" -> new Demonio("Sentinela do Eco");
                case "mago" -> new Necromante("Tecelao de sombras");
                default -> new Esqueleto(switch(tipo) { case "arqueiro" -> "Arqueiro ossudo"; case "escudo" -> "Sentinela ossudo"; case "voador" -> "Eco alado"; default -> "Errante do Veu"; });
            };
            corpo=new CorpoPlataforma(e.x(), e.y(), chefe()?(tipo.equals("chefe")?120:76):tipo.equals("miniboss")?55:32,
                    chefe()?(tipo.equals("chefe")?160:105):tipo.equals("miniboss")?76:52);
            tempo=.4;
        }
        public boolean vivo() { return personagem.personagemVivo(); }
        public boolean chefe() { return tipo.equals("chefe")||tipo.equals("vespera")||tipo.equals("arquivista"); }
    }
    public static final class Projetil {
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
    private String mensagem="Os sinos tocaram treze vezes. Encontre Lia, a cronista de Eldoria.", dialogo="";
    private String som="";
    private double recuo, velocidadeRecuo;
    private double passos;
    private double hitstop, tremor, ataquePendente;
    private double meditacaoVisual;
    private boolean ataqueForte;
    private int pedidoAtaque;
    private double acumuladorSimulacao;
    private java.nio.file.Path arquivoSave=GerenciadorSave.caminhoPadrao();

    MundoAcao(GerenciadorJogo jogo, Personagem heroi) {
        this.jogo=jogo; this.heroi=heroi; bolsa=new Inventario(heroi);
        bolsa.adicionarItem(new Arma(isMago()?"Cajado de aprendiz":"Espada de viajante","Arma inicial",4));
        try { bolsa.equiparArma(bolsa.listarItens().get(0).getNome()); } catch(ItemNaoEncontradoException e) { throw new IllegalStateException(e); }
        adicionarPocao(); adicionarPocao(); carregarMapa(0,150,440);
    }
    public void atualizar(double dt) {
        if (!Double.isFinite(dt) || dt<=0 || dt>.1) return;
        acumuladorSimulacao+=dt;
        while(acumuladorSimulacao+1e-10>=PASSO){
            passo(PASSO);
            acumuladorSimulacao=Math.max(0,acumuladorSimulacao-PASSO);
        }
    }
    private void passo(double dt) {
        if (intro || !dialogo.isEmpty() || vitoria) { comandos.limparEventos(); return; }
        if(comandos.ataque||comandos.forte||comandos.especial||comandos.gelo){
            if(ataquePendente<=0){
                pedidoAtaque=comandos.gelo?4:comandos.especial?3:comandos.forte?2:1;
                ataquePendente=BUFFER_ATAQUE;
            }
            comandos.ataque=comandos.forte=comandos.especial=comandos.gelo=false;
        }
        tremor = Math.max(0, tremor - dt);
        meditacaoVisual = Math.max(0, meditacaoVisual - dt);
        if (hitstop > 0) { hitstop = Math.max(0, hitstop - dt); return; }
        invulneravel=Math.max(0,invulneravel-dt); esquiva=Math.max(0,esquiva-dt); recargaEsquiva=Math.max(0,recargaEsquiva-dt);
        reservaIA=Math.max(0,reservaIA-dt); energia=Math.min(100,energia+dt*(comandos.defender?6:22)); comboTempo-=dt;
        if (!heroi.personagemVivo()) {
            comandos.limparEventos(); return;
        }
        if (comandos.esquiva && recuo<=0 && recargaEsquiva<=0 && energia>=25) {
            energia-=25; esquiva=DASH_DURACAO;
            invulneravel=Math.max(invulneravel,DASH_INVULNERAVEL);recargaEsquiva=DASH_RECARGA;
            ataqueTempo=-1;ataquePendente=0;
            efeitos.add(new Efeito(corpo.centroX(),corpo.y+25,isMago()?"teleporte":"poeira","",.4)); som="esquiva";
        }
        if (comandos.pulo&&recuo<=0) { if(comandos.baixo) corpo.descer(); else corpo.pedirPulo(); }
        if (comandos.soltarPulo) corpo.soltarPulo();
        int eixo=(comandos.direita?1:0)-(comandos.esquerda?1:0);
        if (eixo!=0 && esquiva<=0 && ataqueTempo<0) direcao=eixo;
        double velocidade=comandos.correr && energia>10?290:205;
        if (comandos.correr && eixo!=0) energia=Math.max(0,energia-12*dt);
        double alvoVelocidade=eixo*velocidade*(comandos.defender?.4:1)*(ataqueTempo>=0?.66:1);
        corpo.moverHorizontal(alvoVelocidade,dt);
        if(esquiva>0)corpo.vx=direcao*(isMago()?DASH_MAGO:DASH_GUERREIRO);
        if(recuo>0){recuo-=dt;corpo.vx=velocidadeRecuo;}
        boolean estavaNoChao=corpo.noChao;double queda=corpo.vy;
        corpo.atualizar(dt,mapa.blocos()); corpo.x=Math.max(0,Math.min(mapa.largura()-corpo.largura,corpo.x));
        if(!estavaNoChao&&corpo.noChao&&queda>180){efeitos.add(new Efeito(corpo.centroX(),corpo.base()-20,"poeira","",.35));som="aterrissar";}
        if(estavaNoChao&&corpo.vy<0)som="pulo";
        passos-=dt;if(corpo.noChao&&Math.abs(corpo.vx)>10&&passos<=0){som="passo";passos=.32;}
        if (corpo.y>660) { ferir(30,corpo.centroX(),true); corpo.posicionar(Math.max(100,corpo.x-200),300); invulneravel=1.4; }
        if(ataquePendente>0&&ataqueTempo<0&&esquiva<=0&&recuo<=0){
            int pedido=pedidoAtaque;ataquePendente=0;
            iniciarAtaque(pedido>=3,pedido==4,pedido==2);
        }
        ataquePendente=Math.max(0,ataquePendente-dt);
        atualizarAtaque(dt);
        if (comandos.item) usarPocao();
        if (comandos.meditar && isMago() && meditacao<=0) {
            meditacaoVisual=.65;
            meditacao=1.2; ((Mago)heroi).meditar(); mensagem="Meditacao: +30 mana. Voce continua vulneravel.";
            efeitos.add(new Efeito(corpo.centroX(),corpo.y+20,"cura","+MANA",.8));
        }
        meditacao=Math.max(0,meditacao-dt);
        for (Inimigo inimigo : inimigos) atualizarIA(inimigo,dt);
        atualizarProjeteis(dt);
        for (Perigo perigo : perigos) {
            perigo.espera-=dt;
            if(perigo.espera<=0) {
                perigo.vida-=dt;
                int topo=perigo.tipo.equals("tinta")?375:430;
                if(corpo.intersecta(perigo.x-perigo.largura/2,topo,perigo.largura,500-topo)) ferir(32,perigo.x,false);
            }
        }
        perigos.removeIf(p->p.vida<=0);
        for(Efeito e:efeitos)e.vida-=dt;
        efeitos.removeIf(e->e.vida<=0);
        if(comandos.interagir) interagir();
        comandos.limparEventos();
    }
    private void iniciarAtaque(boolean especial,boolean congelar,boolean forte) {
        if(especial && (isMago()?((Mago)heroi).getMana()<30:((Guerreiro)heroi).getFuria()<100)) {
            mensagem=isMago()?"Precisa de 30 mana. R medita.":"Furia insuficiente. Ataques geram furia.";return;
        }
        Impacto impacto=new Impacto();
        if(especial) heroi.habilidadeEspecial(impacto); else heroi.atacar(impacto);
        combo=!especial&&!forte&&comboTempo>0?(combo%3)+1:1;
        comboTempo=INTERVALO_COMBO;
        danoAtaque=impacto.dano+(bolsa.getAtaqueTotal()-heroi.getAtaque());
        if(combo==3&&!especial)danoAtaque=(int)(danoAtaque*1.3);
        if(forte)danoAtaque=(int)(danoAtaque*MULTIPLICADOR_FORTE);
        ataqueTempo=0; ataqueEspecial=especial;ataqueForte=forte; gelo=congelar; disparou=false; acertos.clear();
        som=isMago()?"magia-"+getElementoAtaque():"espada";
    }
    private void atualizarAtaque(double dt) {
        if(ataqueTempo<0)return;
        ataqueTempo+=dt;
        if(isMago()) {
            if(ataqueTempo>=getPreparacaoAtaque()&&!disparou) {
                disparou=true;
                Projetil magia=new Projetil(corpo.centroX()+direcao*24,corpo.y+21,direcao*(ataqueEspecial?440:530),0,danoAtaque,false,gelo?"gelo":ataqueEspecial?"fogo":"arcano");
                magia.vida=.9;
                if(caminhoLivre(corpo.centroX(),corpo.y+21,magia.x,magia.y))projeteis.add(magia);
            }
        } else if(isAtaqueAtivo()) {
            double alcance=ataqueEspecial?145:ataqueForte?ALCANCE_FORTE:ALCANCE_LEVE;
            double inicio=direcao<0?corpo.centroX()-alcance:corpo.centroX();
            for(Inimigo i:inimigos) if(i.vivo()&&i.corpo.intersecta(inicio,corpo.y-12,alcance,corpo.altura+24)
                    &&caminhoLivre(corpo.centroX(),corpo.y+24,i.corpo.centroX(),i.corpo.y+i.corpo.altura/2)&&acertos.add(i.id))
                atingir(i,danoAtaque,"fisico");
        }
        if(ataqueTempo>=getDuracaoAtaque()) {
            ataqueTempo=-1;
            comboTempo=INTERVALO_COMBO;
        }
    }
    private void atingir(Inimigo i,int dano,String elemento) {
        if(!i.vivo())return;
        if(i.tipo.equals("escudo")&&i.estado!=EstadoIA.RECUPERACAO&&Math.signum(corpo.centroX()-i.corpo.centroX())==i.direcao) dano=(int)(dano*.45);
        int antes=i.personagem.getVida(); i.personagem.receberDano(dano);
        i.clarão=.12;
        boolean forte=ataqueForte||ataqueEspecial||combo==3;
        if(!elemento.equals("queimadura")&&i.protecaoAtordoamento<=0){
            i.estado=EstadoIA.ATORDOADO;
            i.tempo=forte?ATORDOAMENTO_FORTE:ATORDOAMENTO_LEVE;
            i.protecaoAtordoamento=i.tempo+PROTECAO_ATORDOAMENTO;
            i.recuo=i.tempo;i.investida=0;
            i.impulso=Math.signum(i.corpo.centroX()-corpo.centroX())*(forte?EMPURRAO_FORTE:EMPURRAO_LEVE)*(i.chefe()?.25:1);
        }
        if(!elemento.equals("queimadura")){hitstop=forte?.045:.016;tremor=forte?.16:.065;}
        if(elemento.equals("gelo"))i.lentidao=3;
        if(elemento.equals("fogo"))i.queimadura=2;
        efeitos.add(new Efeito(i.corpo.centroX(),i.corpo.y,"impacto-"+elemento,"-"+(antes-i.personagem.getVida()),.55)); som="impacto";
        if(!i.vivo()&&!i.premiado) {
            i.premiado=true;i.estado=EstadoIA.MORTO;i.morte=0;derrotados.add(i.id);
            int xp=i.personagem.getRecompensaXP();jogo.recompensarAcao(xp);moedas+=i.chefe()?90:i.tipo.equals("miniboss")?45:10;
            efeitos.add(new Efeito(i.corpo.centroX(),i.corpo.y,"cura","+"+xp+" XP",1.4));
            if(i.chefe()) {
                if(i.id.equals("grom"))fatos.add("grom");
                perigos.clear();
                for(Projetil p:projeteis)if(p.hostil)p.vida=0;
                mensagem=switch(i.id){
                    case "grom" -> "Grom: os selos eram fechaduras. O que fizemos com as chaves?";
                    case "vespera" -> "Véspera: cada vez que o sino tocava, alguém perdia um nome. Escute o selo.";
                    default -> "Arquivista: o livro está aberto. Agora escolha quem terá o direito de lembrar.";
                };
                salvar();som="chefe";
            }
            else if(i.tipo.equals("miniboss"))mensagem="A Sentinela caiu! A memoria no fundo da caverna esta livre.";
        }
    }
    private void atualizarIA(Inimigo i,double dt) {
        i.clarão=Math.max(0,i.clarão-dt);
        if(!i.vivo()) {i.morte+=dt;return;}
        i.tempo-=dt;i.lentidao=Math.max(0,i.lentidao-dt);
        i.protecaoAtordoamento=Math.max(0,i.protecaoAtordoamento-dt);
        i.recargaSalto=Math.max(0,i.recargaSalto-dt);
        if(i.queimadura>0) {double antes=i.queimadura;i.queimadura-=dt;if((int)(antes*2)!=(int)(Math.max(0,i.queimadura)*2))atingir(i, i.personagem.getDefesa()+2,"queimadura");}
        if(!i.vivo())return;
        if(i.estado==EstadoIA.ATORDOADO){
            i.corpo.vx=i.impulso;
            moverInimigo(i,dt);
            i.recuo=Math.max(0,i.tempo);
            if(i.tempo<=0){i.estado=EstadoIA.RECUPERACAO;i.tempo=.12;}
            return;
        }
        if(i.investida>0){
            i.investida-=dt;i.corpo.vx=i.direcao*(i.tipo.equals("vespera")?625:460);moverInimigo(i,dt);
            if(i.corpo.intersecta(corpo.x,corpo.y,corpo.largura,corpo.altura))ferir(28,i.corpo.centroX(),false);
            if(i.investida<=0){i.estado=EstadoIA.RECUPERACAO;i.tempo=RECARGA_INIMIGO;}
            return;
        }
        double distancia=corpo.centroX()-i.corpo.centroX();
        boolean longe=Math.abs(distancia)>620;
        if(i.estado==EstadoIA.PREPARACAO) {
            i.corpo.vx=0;
            if(i.tempo<=0) {
                i.estado=EstadoIA.ATAQUE;i.tempo=ATIVO_INIMIGO;
                executarAtaqueInimigo(i);
            }
        } else if(i.estado==EstadoIA.ATAQUE){
            i.corpo.vx=0;
            if(i.tempo<=0){i.estado=EstadoIA.RECUPERACAO;i.tempo=i.chefe()?1.1:RECARGA_INIMIGO;}
        } else if(i.estado==EstadoIA.RECUPERACAO) {
            i.corpo.vx=0;
            if(i.tempo<=0)i.estado=EstadoIA.PERSEGUICAO;
        } else {
            i.estado=longe?EstadoIA.PATRULHA:EstadoIA.PERSEGUICAO;
            if(!longe&&Math.abs(distancia)>8)i.direcao=distancia>=0?1:-1;
            else if(Math.abs(i.corpo.x-i.origem)>115)i.direcao=i.corpo.x>i.origem?-1:1;
            double alcance=i.chefe()?440:i.tipo.equals("arqueiro")||i.tipo.equals("mago")||i.tipo.equals("voador")?390:84;
            double alturaPermitida=i.chefe()||alcance>100?190:60;
            boolean alinhado=Math.abs(corpo.y-i.corpo.y)<alturaPermitida;
            if(Math.abs(distancia)<alcance&&alinhado)i.aguardando=true;
            if(Math.abs(distancia)>alcance+MARGEM_PARADA||!alinhado)i.aguardando=false;
            boolean livre=caminhoLivre(i.corpo.centroX(),i.corpo.y+i.corpo.altura/2,corpo.centroX(),corpo.y+24);
            if(i.aguardando&&alinhado&&livre&&reservaIA<=0&&i.tempo<=0) {
                i.corpo.vx=0;
                i.estado=EstadoIA.PREPARACAO;i.tempo=i.chefe()?(dificil?.61:.8):dificil?.40:.65;
                reservaIA=dificil?.32:.65;i.padrao++;
                i.alvo=corpo.centroX();
                if(i.chefe())mensagem=switch(i.tipo){
                    case "vespera" -> i.padrao%2==0?"Véspera ergue o sino. Salte sobre o repique!":"Véspera baixa a lança. Saia da trajetória!";
                    case "arquivista" -> i.padrao%2==0?"A tinta marca o chão. Mude de posição!":"O Arquivista abre o livro. Leia a trajetória dos projéteis!";
                    default -> i.padrao%2==0?"Grom prepara RAÍZES. Observe o chão e pule!":"Grom prepara INVESTIDA. Salte ou esquive!";
                };
            } else {
                double velocidade=i.tipo.equals("veloz")?145:i.chefe()?75:84;
                if(longe)velocidade=100;
                if(i.lentidao>0)velocidade*=.4;
                double intencao=i.aguardando&&livre?0:i.direcao*velocidade;
                boolean apoio=false;
                double xApoio=i.corpo.centroX()+i.direcao*30, yApoio=i.corpo.base()+8;
                for(CorpoPlataforma.Bloco b:mapa.blocos())if(xApoio>=b.x()&&xApoio<b.x()+b.largura()
                        &&yApoio>=b.y()&&yApoio<b.y()+b.altura()){apoio=true;break;}
                boolean parede=false;
                double frente=i.direcao>0?i.corpo.x+i.corpo.largura:i.corpo.x-8;
                for(CorpoPlataforma.Bloco b:mapa.blocos())if(!b.atravessavel()
                        &&b.forma().intersects(frente,i.corpo.y,8,i.corpo.altura-3)){parede=true;break;}
                boolean subir=corpo.base()<i.corpo.base()-35&&Math.abs(distancia)<300;
                if(i.corpo.noChao&&intencao!=0&&(parede||!apoio||!longe&&subir)){
                    double saltoVelocidade=i.direcao*205;
                    double destino=longe?i.corpo.centroX()+i.direcao*200:corpo.centroX();
                    if(i.recargaSalto<=0&&i.corpo.saltoViavel(saltoVelocidade,destino,mapa.blocos(),mapa.largura())){
                        i.corpo.pedirPulo();i.recargaSalto=SALTO_RECARGA;intencao=saltoVelocidade;
                    }else if(parede||!apoio){
                        intencao=0;
                        if(longe){i.direcao*=-1;i.recargaSalto=SALTO_RECARGA;}
                    }
                }
                if(!i.corpo.noChao&&i.recargaSalto>0)intencao=i.direcao*205;
                i.corpo.moverHorizontal(intencao,dt);
            }
        }
        moverInimigo(i,dt);
    }
    private void moverInimigo(Inimigo i,double dt){
        i.corpo.atualizar(dt,mapa.blocos());
        i.corpo.x=Math.max(0,Math.min(mapa.largura()-i.corpo.largura,i.corpo.x));
        if(i.corpo.y>660)atingir(i,i.personagem.getVida()+i.personagem.getDefesa()+1,"queda");
    }

    private boolean caminhoLivre(double x1,double y1,double x2,double y2){
        for(CorpoPlataforma.Bloco b:mapa.blocos())
            if(!b.atravessavel()&&b.forma().intersectsLine(x1,y1,x2,y2))return false;
        return true;
    }
    private void executarAtaqueInimigo(Inimigo i) {
        if(i.tipo.equals("vespera")||i.tipo.equals("arquivista")) {
            boolean fase2=i.personagem.getVida()*2<i.personagem.getVidaTotal();
            double x=i.corpo.centroX();
            if(i.tipo.equals("vespera")){
                if(i.padrao%2==0){
                    for(int d=-1;d<=1;d+=2){
                        projeteis.add(new Projetil(x,477,d*350,0,30,true,"onda"));
                        if(fase2)projeteis.add(new Projetil(x,477,d*210,0,27,true,"onda"));
                    }
                }else i.investida=fase2?.56:.37;
            }else if(i.padrao%2==0){
                for(int offset=fase2?-2:-1;offset<=(fase2?2:1);offset++)
                    perigos.add(new Perigo(Math.max(90,Math.min(mapa.largura()-90,i.alvo+offset*150)),74,.52+Math.abs(offset)*.16,"tinta"));
            }else{
                int quantidade=fase2?5:3;
                for(int k=0;k<quantidade;k++)
                    projeteis.add(new Projetil(x,i.corpo.base()-42,i.direcao*(285+k*24),-160+k*55,25,true,"sombra"));
            }
            efeitos.add(new Efeito(x,i.corpo.base()-35,"impacto","",.55));som="chefe";
        } else if(i.tipo.equals("chefe")) {
            boolean fase2=i.personagem.getVida()<i.personagem.getVidaTotal()/2;
            if(i.padrao%2==0) {
                int quantidade=fase2?5:3;
                for(int k=0;k<quantidade;k++)perigos.add(new Perigo(Math.max(150,Math.min(1370,corpo.centroX()+(k-quantidade/2)*140)),48,.7+k*.13,"raiz"));
            } else {
                for(int d=-1;d<=1;d+=2)projeteis.add(new Projetil(i.corpo.centroX(),477,d*(fase2?370:290),0,30,true,"onda"));
                if(fase2)projeteis.add(new Projetil(i.corpo.centroX(),400,i.direcao*300,0,24,true,"espinho"));
                i.investida=fase2?.42:.28;
            }
            efeitos.add(new Efeito(i.corpo.centroX(),470,"impacto","",.6));som="chefe";
        } else if(i.tipo.equals("arqueiro")||i.tipo.equals("mago")||i.tipo.equals("voador")) {
            if(Math.abs(corpo.centroX()-i.corpo.centroX())>414
                    ||Math.signum(corpo.centroX()-i.corpo.centroX())!=i.direcao
                    ||!caminhoLivre(i.corpo.centroX(),i.corpo.y+20,corpo.centroX(),corpo.y+24))return;
            double dx=corpo.centroX()-i.corpo.centroX(),dy=corpo.y+24-i.corpo.y-20,dist=Math.max(1,Math.hypot(dx,dy));
            projeteis.add(new Projetil(i.corpo.centroX(),i.corpo.y+20,dx/dist*260,dy/dist*260,i.personagem.getAtaque()+10,true,i.tipo.equals("mago")?"sombra":"osso"));
        } else if(Math.signum(corpo.centroX()-i.corpo.centroX())==i.direcao
                &&corpo.intersecta(i.direcao>0?i.corpo.centroX():i.corpo.centroX()-ALCANCE_LEVE,i.corpo.y-8,ALCANCE_LEVE,i.corpo.altura+16)
                &&caminhoLivre(i.corpo.centroX(),i.corpo.y+24,corpo.centroX(),corpo.y+24)) {
            Impacto impacto=new Impacto();
            if(i.padrao%3==0)i.personagem.habilidadeEspecial(impacto);else i.personagem.atacar(impacto);
            ferir(impacto.dano+9,i.corpo.centroX(),false);
        }
    }
    private void atualizarProjeteis(double dt) {
        for(int indice=0;indice<projeteis.size();indice++) {
            Projetil p=projeteis.get(indice);
            if(p.vida<=0)continue;
            double anteriorX=p.x,anteriorY=p.y;
            p.x+=p.vx*dt;p.y+=p.vy*dt;p.vida-=dt;
            double x=p.x-9,y=p.y-9,altura=p.elemento.equals("onda")?23:18;
            if(!caminhoLivre(anteriorX,anteriorY,p.x,p.y)){p.vida=0;continue;}
            boolean bloqueado=false;
            for(CorpoPlataforma.Bloco b:mapa.blocos())if(!b.atravessavel()&&x+18>b.x()&&y+altura>b.y()
                    &&x<b.x()+b.largura()&&y<b.y()+b.altura()){bloqueado=true;break;}
            if(bloqueado){p.vida=0;continue;}
            if(p.hostil&&corpo.intersecta(x,y,18,altura)) {ferir(p.dano,p.x,false);p.vida=0;}
            if(!p.hostil) for(Inimigo i:inimigos)if(i.vivo()&&i.corpo.intersecta(x,y,18,altura)) {
                atingir(i,p.dano,p.elemento);p.vida=0;
                if(p.elemento.equals("fogo"))for(Inimigo outro:inimigos)if(outro!=i&&outro.vivo()&&Math.abs(outro.corpo.centroX()-p.x)<110
                        &&caminhoLivre(p.x,p.y,outro.corpo.centroX(),outro.corpo.y+24))atingir(outro,p.dano/2,"fogo");
                break;
            }
        }
        projeteis.removeIf(p->p.vida<=0||p.x<0||p.x>mapa.largura());
    }
    private void ferir(int dano,double origem,boolean queda) {
        if(invulneravel>0&&!queda||!heroi.personagemVivo())return;
        boolean protege=comandos.defender&&(isMago()||Math.signum(origem-corpo.centroX())==direcao);
        if(protege&&energia>=15&&!queda) {energia-=15;dano=(int)(dano*.35);efeitos.add(new Efeito(corpo.centroX(),corpo.y+25,"escudo","DEFESA",.5));}
        int antes=heroi.getVida();heroi.receberDano(dano);invulneravel=.85;
        tremor=.14;
        if(!protege){ataqueTempo=-1;ataquePendente=0;}
        efeitos.add(new Efeito(corpo.centroX(),corpo.y,"dano","-"+(antes-heroi.getVida()),.7));som="dano";
        if(!comandos.defender) {recuo=REACAO_HEROI;velocidadeRecuo=Math.signum(corpo.centroX()-origem)*EMPURRAO_LEVE;corpo.vy=-140;}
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
            case "saida" -> {
                if(mapa.id()==4&&!fatos.contains("grom")){mensagem="A arena esta selada. Derrote Grom ou retorne pelo checkpoint apos cair.";return;}
                if(p.destino()==5&&mapa.id()==4&&!decidiuGrom()){mensagem="Examine o primeiro selo para abrir a passagem aos canais.";return;}
                if(p.destino()==7&&!fatos.contains("seloSino")){mensagem="A passagem reage ao sino. Escute o segundo selo antes de seguir.";return;}
                int anterior=mapa.id();
                RegiaoEldoria.Mapa destino=RegiaoEldoria.criar(p.destino());
                RegiaoEldoria.Ponto retorno=destino.pontos().stream().filter(a->a.tipo().equals("saida")&&a.destino()==anterior).findFirst().orElse(null);
                double entrada=retorno==null?150:retorno.x()+(p.destino()<anterior?-115:100);
                carregarMapa(p.destino(),Math.max(35,entrada),440);
                if(p.destino()==4&&!fatos.contains("grom")) {dialogo="entradaGrom";mensagem="GROM: Voces quebraram o juramento. Agora as raizes cobrarao a divida.";}
                if(p.destino()==6&&!derrotados.contains("vespera")){dialogo="entradaVespera";mensagem="Véspera: quando ouvir o sino, conte os nomes dos vivos. Não deixe que contem por você.";}
                salvar();
            }
            case "descanso" -> {
                if(inimigos.stream().anyMatch(i->i.vivo()&&Math.abs(i.corpo.x-corpo.x)<350)){mensagem="Inimigos proximos. Afaste-os para descansar.";return;}
                checkpointMapa=mapa.id();checkpointX=p.x()-15;checkpointY=p.y()-54;
                jogo.restaurarVidaAcao(); if(isMago())((Mago)heroi).restaurarMana(((Mago)heroi).getManaTotal());energia=100;
                mensagem="Descanso: vida e recursos restaurados. Progresso salvo.";salvar();som="cura";
            }
            case "coleta","bau","runa","reliquia","atalho","selo","seloMaior" -> coletar(p);
            case "inscricao" -> {
                dialogo="inscricao";
                mensagem=p.id().equals("placaSino")
                    ?"O repique varre as pedras. Quando a lança baixar, o ataque cruza o salão. A inscrição termina com o nome Véspera."
                    :"Registro de Malachar: todas as noites retiro um nome do livro. À décima terceira noite, nem a morte saberá a quem procurar.";
            }
            default -> {
                dialogo=p.id();
                mensagem=switch(p.id()) {
                    case "lia" -> decidiuGrom()?"Lia: o repique vem dos canais além do santuário. Onde o sino toca, alguém esquece um nome.":"Lia: o sino tocou treze vezes e meu irmão ainda não voltou da caverna. Você pode trazer Tomas de volta?";
                    case "irmao" -> "Tomas: a Sentinela guarda a noite em que Grom entregou a chave. A pessoa que a recebeu tinha uma marca na mão, igual à sua.";
                    case "ferreiro" -> "Borin: já forjei para os guardiões. Posso temperar a sua arma ou contar o que ouvi no santuário.";
                    default -> "Mira: cuido de quem volta da trilha. Traga duas ervas lunares ou pergunte o que se ouve perto dos selos.";
                };
            }
        }
    }
    private void coletar(RegiaoEldoria.Ponto p) {
        if(fatos.contains(p.id())){
            if(p.tipo().equals("atalho")){carregarMapa(0,2100,440);mensagem="A ponte antiga levou voce de volta a Eldoria.";salvar();}
            else if(p.tipo().equals("selo")&&!decidiuGrom()){dialogo="final";mensagem="Restaurar o primeiro selo ou libertar a memória de Grom?";}
            else mensagem="Voce ja recolheu esta descoberta.";return;
        }
        if(p.id().equals("reliquia")&&!derrotados.contains("sentinela")){mensagem="A Sentinela do Eco protege a memoria.";return;}
        if(p.tipo().equals("selo")&&!fatos.contains("grom")){mensagem="Derrote o guardiao para alcancar o selo.";return;}
        if(p.id().equals("seloSino")&&!derrotados.contains("vespera")){mensagem="Véspera guarda o segundo selo.";return;}
        if(p.id().equals("seloArquivo")){
            if(!derrotados.contains("arquivista")){mensagem="O Arquivista protege o registro dos nomes.";return;}
            dialogo="desfecho";
            mensagem="O livro guarda os nomes roubados. Você pode confiá-los às famílias de Eldoria ou devolvê-los ao Véu para que cada espírito encontre o caminho.";
            return;
        }
        fatos.add(p.id());som="cura";
        switch(p.tipo()) {
            case "bau" -> {if(p.id().equals("bau2")){Arma arma=new Arma(isMago()?"Cajado do Eco":"Lamina do Eco","Encontrada na caverna",12);bolsa.adicionarItem(arma);try{bolsa.equiparArma(arma.getNome());}catch(ItemNaoEncontradoException e){throw new IllegalStateException(e);}}else{moedas+=25;adicionarPocao();}}
            case "selo" -> {dialogo="final";mensagem="Grom se lembra da sua mão na pedra. Você ajudou a fechar o Véu. Vai restaurar o selo ou libertar a memória dele?";}
            case "seloMaior" -> {
                dialogo="memoriaSino";
                mensagem="Véspera repete os nomes das famílias. Na lembrança, ela vê Malachar raspar o próprio nome e o Arquivista fechar o livro antes que as outras páginas se apaguem.";
            }
            case "reliquia" -> {
                dialogo="memoriaCaverna";
                mensagem=isMago()?"Na lembrança, você grava o juramento na pedra. Grom entrega a chave à mesma mão que segura o cinzel."
                    :"Na lembrança, você molda o fecho na forja de Borin. Quando Grom entrega a chave, a fuligem se desfaz e revela a marca na sua mão.";
            }
            case "atalho" -> {mensagem="Atalho desbloqueado: E na ponte retorna a Eldoria.";}
            default -> { }
        }
        if(dialogo.isEmpty()&&!p.tipo().equals("atalho"))mensagem="Encontrado: "+p.nome()+". Consulte o diário (O).";
        if(p.tipo().equals("runa"))efeitos.add(new Efeito(p.x(),p.y()-30,"cura","RUNA ATIVA",1));
        salvar();
    }
    public void escolher(int opcao) {
        if(dialogo.isEmpty()||opcao<1||opcao>opcoesDialogo().size())return;
        switch(dialogo) {
            case "lia" -> {
                if(opcao==1)fatos.add("missaoTomas");
                if(opcao==2&&fatos.contains("tomas")&&!fatos.contains("resgateEntregue")){fatos.add("resgateEntregue");moedas+=45;jogo.recompensarAcao(30);adicionarPocao();mensagem="Missao concluida: Tomas voltou. +45 moedas, +30 XP, pocao.";}
            }
            case "irmao" -> {fatos.add("tomas");mensagem="Tomas retornara a Eldoria. Fale com Lia para receber a recompensa.";}
            case "ferreiro" -> {
                if(opcao==2){dialogo="conversa";mensagem=decidiuGrom()
                    ?"Borin: ouvi Véspera ensaiar no canal. Quando ela erguia o sino, até as pedras tremiam. Procure as passarelas acima da água."
                    :"Borin: guarda erguida protege a frente. Quando Grom baixar o corpo, salte sobre a onda. Use o intervalo para atacar.";return;}
                if(opcao==3){dialogo="conversa";mensagem="Borin: o primeiro fecho tem meu brasão. Grom o trouxe de volta depois da guerra. Até hoje me pergunto quantos nomes ficaram do outro lado.";return;}
                if(opcao==1&&moedas>=40&&!fatos.contains("forja")&&(bolsa.getArmaEquipada()==null||bolsa.getArmaEquipada().getBonusAtaque()<9)){moedas-=40;fatos.add("forja");Arma arma=new Arma(isMago()?"Cajado temperado":"Espada temperada","Forjada por Borin",9);bolsa.adicionarItem(arma);try{bolsa.equiparArma(arma.getNome());}catch(ItemNaoEncontradoException e){throw new IllegalStateException(e);}mensagem="Arma forjada e equipada.";}
                else mensagem="Forja indisponivel: exige 40 moedas e arma inferior a +9; uma vez por jornada.";
            }
            case "mercador" -> {
                if(opcao==4){dialogo="conversa";mensagem=fatos.contains("seloSino")
                    ?"Mira: se o Arquivista marcar seus pés com tinta, saia do lugar. Há uma lanterna perto da sala de registros onde você pode descansar."
                    :"Mira: procure ervas nas plataformas altas. Antes de encarar Grom, descanse no altar das ruínas para recuperar vida.";return;}
                if(opcao==5){dialogo="conversa";mensagem="Mira: penduro fitas nas lanternas para lembrar quem passou por aqui. Um dia encontrei uma fita com minha letra e um nome que não reconhecia.";return;}
                if(opcao==1&&moedas>=15&&bolsa.listarItens().size()<62){moedas-=15;adicionarPocao();mensagem="Pocao comprada.";}
                else if(opcao==2&&moedas>=10){moedas-=10;jogo.restaurarVidaAcao();mensagem="Vida restaurada.";}
                else if(opcao==3&&fatos.contains("erva1")&&fatos.contains("erva2")&&!fatos.contains("ervasEntregues")){fatos.add("ervasEntregues");moedas+=35;jogo.recompensarAcao(25);adicionarPocao();mensagem="Ervas entregues. +35 moedas, +25 XP e pocao.";}
                else mensagem="Faltam moedas ou ervas; recompensas nao podem ser repetidas.";
            }
            case "final" -> {
                fatos.add(opcao==1?"restaurou":"libertou");
                dialogo="fimRaizes";
                mensagem=opcao==1?"O selo se fecha e Grom perde a voz. Do outro lado do santuário, um sino chama pelos vivos."
                    :"As raízes florescem e Grom recupera a voz. Ele abre a passagem para os canais de Véspera.";
                salvar();return;
            }
            case "desfecho" -> {
                fatos.add(opcao==1?"nomesVivos":"nomesVeu");vitoria=true;mensagem=desfecho();
            }
            default -> { }
        }
        dialogo="";comandos.limparEventos();salvar();
    }
    public List<String> opcoesDialogo() {
        return switch(dialogo) {
            case "lia" -> List.of("1 Aceitar: procurar Tomas","2 Entregar resgate / receber recompensa","3 Voltar");
            case "mercador" -> List.of("1 Comprar poção (15 moedas)","2 Curar (10 moedas)","3 Entregar duas ervas (+35 moedas)","4 Pedir uma dica","5 Ouvir a história das fitas");
            case "ferreiro" -> List.of("1 Forjar arma (+9 ataque / 40 moedas)","2 Pedir uma dica","3 Ouvir a história do primeiro fecho");
            case "final" -> List.of("1 Restaurar o selo","2 Libertar a memoria de Grom");
            case "desfecho" -> List.of("1 Entregar os nomes a Eldoria","2 Devolver os nomes ao Véu");
            default -> List.of("1 Continuar");
        };
    }
    public void fecharDialogo(){
        dialogo="";
        comandos.limparEventos();
    }
    private boolean decidiuGrom(){return fatos.contains("restaurou")||fatos.contains("libertou");}
    private String desfecho(){
        String nomes=fatos.contains("nomesVivos")?"Lia abre o livro na praça. As famílias voltam a pronunciar os nomes perdidos."
            :"Ao amanhecer, o livro se esvazia. Atrás do Véu, cada espírito ouve seu nome uma última vez.";
        return nomes+(fatos.contains("libertou")?" Raízes novas crescem ao redor das lanternas de Mira.":" O primeiro selo repousa em silêncio.");
    }
    public void respawn() {
        if(heroi.personagemVivo())return;
        moedas=(int)(moedas*.85);jogo.restaurarVidaAcao();if(isMago())((Mago)heroi).restaurarMana(((Mago)heroi).getManaTotal());
        energia=100;ataqueTempo=-1;carregarMapa(checkpointMapa,checkpointX,checkpointY);invulneravel=2;
        mensagem="Voce retorna ao ultimo descanso. Perdeu 15% das moedas.";salvar();
    }
    private void carregarMapa(int id,double px,double py) {
        mapa=RegiaoEldoria.criar(id);corpo.posicionar(px,py);ataqueTempo=-1;esquiva=0;ataquePendente=0;
        inimigos.clear();projeteis.clear();perigos.clear();efeitos.clear();
        for(RegiaoEldoria.Encontro e:mapa.encontros())if(!derrotados.contains(e.id()))inimigos.add(new Inimigo(e));
    }
    public void usarItem(int indice) {
        if(indice<0||indice>=bolsa.listarItens().size())return;
        try{bolsa.usarItem(bolsa.listarItens().get(indice).getNome());}catch(ItemNaoEncontradoException|IllegalArgumentException e){mensagem=e.getMessage();}
    }
    public RegiaoEldoria.Ponto pontoProximo() {
        RegiaoEldoria.Ponto proximo=null;
        double menor=85;
        for(RegiaoEldoria.Ponto p:mapa.pontos()){
            double distancia=Math.abs(p.x()-corpo.centroX());
            if(distancia>=menor||Math.abs(p.y()-corpo.base())>=75||p.id().equals("irmao")&&fatos.contains("tomas"))continue;
            menor=distancia;proximo=p;
        }
        return proximo;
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
    public double getInvulneravel(){return invulneravel;}
    public double getEsquiva(){return esquiva;}
    public double getRecargaEsquiva(){return recargaEsquiva;}
    public double getAtaqueTempo(){return ataqueTempo;}
    public double getPreparacaoAtaque(){return ataqueForte?PREPARACAO_FORTE:isMago()?.14:PREPARACAO_LEVE;}
    public double getFimAtivoAtaque(){return ataqueForte?FIM_ATIVO_FORTE:FIM_ATIVO_LEVE;}
    public double getDuracaoAtaque(){return ataqueForte?TOTAL_FORTE:ataqueEspecial?.62:combo==3?.50:TOTAL_LEVE;}
    public boolean isAtaqueAtivo(){return ataqueTempo>=getPreparacaoAtaque()&&ataqueTempo<=getFimAtivoAtaque();}
    public boolean isAtaqueForte(){return ataqueForte;}
    public void limparEntrada(){
        comandos.esquerda=comandos.direita=comandos.correr=comandos.defender=comandos.baixo=false;
        comandos.limparEventos();ataquePendente=0;
        corpo.vx=0;corpo.soltarPulo();
    }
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
    public String objetivo(){
        if(vitoria)return "Registro dos nomes recuperado";
        if(fatos.contains("seloSino"))return derrotados.contains("arquivista")?"Examine o terceiro selo":"Encontre o Arquivista";
        if(decidiuGrom())return derrotados.contains("vespera")?"Escute o segundo selo":mapa.id()==6?"Enfrente Véspera":"Siga ao Campanário";
        return fatos.contains("grom")?"Examine o primeiro selo":"Encontre o primeiro guardião";
    }
    public String consumirSom(){String atual=som;som="";return atual;}
    public List<String> diario() {
        return List.of("I. Santuário de Grom ["+(decidiuGrom()?"concluído":"examine o primeiro selo após o duelo")+"]",
            "II. Campanário Submerso ["+(fatos.contains("seloSino")?"concluído":"siga pelos canais e escute o segundo selo")+"]",
            "III. Arquivo do Breu ["+(vitoria?"concluído":"recupere o registro dos nomes")+"]",
            "Memória da caverna ["+(fatos.contains("reliquia")?"OK":"pendente")+"]",
            "Lia: encontrar Tomas e voltar para entregar ["+(fatos.contains("resgateEntregue")?"concluida":fatos.contains("tomas")?"retorne a Lia":fatos.contains("missaoTomas")?"aceita":"fale com Lia")+"]",
            "Mira: duas ervas lunares ["+(fatos.contains("erva1")?1:0)+" + "+(fatos.contains("erva2")?1:0)+"] "+(fatos.contains("ervasEntregues")?"entregues":""),
            "SEGREDO: arma nas plataformas altas da caverna ["+(fatos.contains("bau2")?"encontrada":"oculta")+"]");
    }

    public void salvar() {
        try {GerenciadorSave.salvar(arquivoSave,dadosSave());}
        catch(IOException e){mensagem="Nao foi possivel salvar: "+e.getMessage();}
    }
    public void definirArquivoSave(java.nio.file.Path caminho){arquivoSave=Objects.requireNonNull(caminho);}
    public Properties dadosSave() {
        Properties p=new Properties();
        p.setProperty("versao","1");p.setProperty("classe",jogo.getClasseJogador().name());p.setProperty("nome",heroi.getNome());
        p.setProperty("xp",""+jogo.getXp());p.setProperty("vida",""+heroi.getVida());
        p.setProperty("recurso",""+(isMago()?((Mago)heroi).getMana():((Guerreiro)heroi).getFuria()));
        p.setProperty("mapa",""+mapa.id());p.setProperty("x",""+corpo.x);p.setProperty("y",""+corpo.y);
        p.setProperty("checkpoint",""+checkpointMapa);p.setProperty("cx",""+checkpointX);p.setProperty("cy",""+checkpointY);
        p.setProperty("moedas",""+moedas);p.setProperty("mortes",""+mortes);p.setProperty("dificil",""+dificil);
        p.setProperty("fatos",String.join(",",new TreeSet<>(fatos)));p.setProperty("derrotados",String.join(",",new TreeSet<>(derrotados)));
        p.setProperty("itens",""+bolsa.listarItens().size());
        for(int i=0;i<bolsa.listarItens().size();i++) {
            Item item=bolsa.listarItens().get(i);String chave="item."+i+".";
            p.setProperty(chave+"nome",item.getNome());p.setProperty(chave+"descricao",item.getDescricao());
            p.setProperty(chave+"tipo",item instanceof Arma?"arma":"pocao");
            p.setProperty(chave+"valor",""+(item instanceof Arma?((Arma)item).getBonusAtaque():((Pocao)item).getQuantidadeCura()));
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
        for(int i=0;i<count;i++){String chave="item."+i+".";String nome=p.getProperty(chave+"nome"),descricao=p.getProperty(chave+"descricao");int valor=Integer.parseInt(p.getProperty(chave+"valor"));mundo.bolsa.adicionarItem(p.getProperty(chave+"tipo").equals("arma")?new Arma(nome,descricao,valor):new Pocao(nome,descricao,valor));}
        int equipada=Integer.parseInt(p.getProperty("equipada"));
        if(equipada>=0)try{mundo.bolsa.equiparArma(mundo.bolsa.listarItens().get(equipada).getNome());}catch(ItemNaoEncontradoException e){throw new IOException(e);}
        for(String fato:p.getProperty("fatos").split(","))if(!fato.isEmpty())mundo.fatos.add(fato);
        for(String id:p.getProperty("derrotados").split(","))if(!id.isEmpty())mundo.derrotados.add(id);
        mundo.checkpointMapa=Integer.parseInt(p.getProperty("checkpoint"));mundo.checkpointX=Double.parseDouble(p.getProperty("cx"));mundo.checkpointY=Double.parseDouble(p.getProperty("cy"));
        mundo.moedas=Integer.parseInt(p.getProperty("moedas"));mundo.mortes=Integer.parseInt(p.getProperty("mortes"));mundo.dificil=Boolean.parseBoolean(p.getProperty("dificil"));
        mundo.carregarMapa(Integer.parseInt(p.getProperty("mapa")),Double.parseDouble(p.getProperty("x")),Double.parseDouble(p.getProperty("y")));
        mundo.intro=false;mundo.vitoria=mundo.fatos.contains("nomesVivos")||mundo.fatos.contains("nomesVeu");
        if(mundo.vitoria)mundo.mensagem=mundo.desfecho();
        else if(mundo.mapa.id()!=0||!mundo.fatos.isEmpty())mundo.mensagem="Jornada retomada em "+mundo.mapa.nome()+". "+mundo.objetivo()+".";
        if(vida<=0)mundo.respawn();return mundo;
    }
}
