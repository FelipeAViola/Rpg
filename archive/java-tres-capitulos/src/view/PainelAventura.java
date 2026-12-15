package view;

import controller.*;
import model.*;
import view.util.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import static view.util.ControleXInput.*;

/** Renderizacao e entrada do modo lateral. A simulacao roda a 120 Hz, separada do desenho. */
public final class PainelAventura extends JPanel {
    private final TelaPrincipal tela;
    private MundoAcao mundo;
    private final Set<String> teclas=new HashSet<>();
    private final Set<String> teclasBloqueadas=new HashSet<>();
    private int controleBloqueado;
    private final javax.swing.Timer loop;
    private long anterior;
    private double acumulador,camera,tempo;
    private String painel="";
    private int introducao,selecionado;
    private int controleEstado, opcaoControle;
    private boolean controleConectado;
    private AnimadorPersonagem animador=new AnimadorPersonagem();
    private final HudAventura hudNovo=new HudAventura();
    private boolean efeitosAmbiente=true;
    private static final Color OURO=new Color(236,209,153), TEXTO=new Color(221,232,235);
    private static final GradientPaint BASE_HUD=new GradientPaint(0,600,new Color(7,13,22,0),0,720,new Color(7,13,22,215));
    private static final BasicStroke[] TRILHA={new BasicStroke(2),new BasicStroke(5),new BasicStroke(10)};
    private static final String[] INTRO={
        "Por treze noites, os guardiões fecharam as passagens entre Eldoria e o Véu. Cada família entregou um nome para ser lembrado do outro lado.",
        "Malachar descobriu que podia apagar esses nomes. Na noite em que tentou apagar o próprio, os sinos tocaram sem que ninguém puxasse as cordas.",
        "Você acorda com cinzas na mão e a marca de um fecho na pele. Em Eldoria, Lia espera pelo irmão que saiu atrás do primeiro repique."
    };
    public PainelAventura(TelaPrincipal tela){
        this.tela=tela;setFocusable(true);setFocusTraversalKeysEnabled(false);setBackground(new Color(12,22,33));
        String[] nomes={"A","D","LEFT","RIGHT","DOWN","S","SPACE","J","F","K","L","SHIFT","E","I","M","O","ESCAPE","ENTER","H","R","U","UP","Z","X","V","1","2","3","4","5","6","7","8","9"};
        for(String nome:nomes){ligar("pressed "+nome,()->pressionar(nome));ligar("released "+nome,()->soltar(nome));}
        addHierarchyListener(e->{if(!isShowing())limparTeclas();});
        tela.addWindowFocusListener(new WindowAdapter(){
            @Override public void windowLostFocus(WindowEvent e){
                if(isShowing()){
                    if(mundo!=null&&!mundo.isIntroducao())painel="pausa";
                    limparTeclas();acumulador=0;
                }
            }
        });
        addMouseListener(new MouseAdapter(){@Override public void mousePressed(MouseEvent e){mouse(e.getX(),e.getY());}});
        loop=new javax.swing.Timer(16,e->quadro());loop.setCoalesce(true);
    }
    private void ligar(String tecla,Runnable acao){
        KeyStroke entrada=KeyStroke.getKeyStroke(tecla);
        InputMap mapa=getInputMap(WHEN_IN_FOCUSED_WINDOW);
        mapa.put(entrada,tecla);
        // O Windows inclui o modificador já no pressionamento do próprio Shift.
        mapa.put(KeyStroke.getKeyStroke(entrada.getKeyCode(),
                entrada.getModifiers()|InputEvent.SHIFT_DOWN_MASK,entrada.isOnKeyRelease()),tecla);
        getActionMap().put(tecla,new AbstractAction(){
            public void actionPerformed(ActionEvent e){if(isShowing()&&mundo!=null)acao.run();}
        });
    }
    public void aoExibir(MundoAcao novo){mundo=novo;animador=new AnimadorPersonagem();camera=Math.max(0,Math.min(novo.getMapa().largura()-960,novo.getCorpo().x-350));painel="";introducao=0;opcaoControle=0;controleEstado=0;limparTeclas();anterior=System.nanoTime();acumulador=0;loop.start();requestFocusInWindow();repaint();}
    public void encerrar(){loop.stop();limparTeclas();AudioEcos.encerrar();}
    private void limparTeclas(){
        teclasBloqueadas.addAll(teclas);teclas.clear();
        controleBloqueado|=controleEstado;
        if(mundo!=null)mundo.limparEntrada();
    }
    private void pressionar(String tecla){
        if(teclasBloqueadas.contains(tecla))return;
        if(!teclas.add(tecla))return;
        if(mundo.isIntroducao()){if(tecla.equals("ENTER")||tecla.equals("E")){if(++introducao>=INTRO.length)mundo.finalizarIntroducao();}return;}
        if(!mundo.getHeroi().personagemVivo()){if(tecla.equals("ENTER")){mundo.respawn();camera=Math.max(0,mundo.getCorpo().x-350);}return;}
        if(mundo.isVitoria()){if(tecla.equals("ENTER")||tecla.equals("ESCAPE"))tela.mostrarInicioEcos();return;}
        if(!mundo.getDialogo().isEmpty()){
            if(tecla.length()==1&&tecla.charAt(0)>='1'&&tecla.charAt(0)<='5')escolherDialogo(tecla.charAt(0)-'0');
            else if(tecla.equals("ENTER")&&mundo.opcoesDialogo().size()==1)escolherDialogo(1);
            else if(tecla.equals("ESCAPE")){mundo.fecharDialogo();opcaoControle=0;}
            return;
        }
        if(tecla.equals("ESCAPE")){painel=painel.isEmpty()?"pausa":"";opcaoControle=0;limparTeclas();return;}
        if(tecla.equals("I")||tecla.equals("M")||tecla.equals("O")){
            String abrir=tecla.equals("I")?"inventario":tecla.equals("M")?"mapa":"diario";
            painel=painel.equals(abrir)?"":abrir;selecionado=0;limparTeclas();return;
        }
        if(!painel.isEmpty()){
            if(painel.equals("pausa")&&tecla.equals("V"))efeitosAmbiente=!efeitosAmbiente;
            if(painel.equals("pausa")&&tecla.equals("Z"))AudioEcos.setVolumeEfeitos(AudioEcos.getVolumeEfeitos()>=.95f?0:Math.min(1,AudioEcos.getVolumeEfeitos()+.25f));
            if(painel.equals("pausa")&&tecla.equals("X"))AudioEcos.setVolumeMusica(AudioEcos.getVolumeMusica()>=.29f?0:Math.min(.3f,AudioEcos.getVolumeMusica()+.06f));
            if(painel.equals("pausa")&&tecla.matches("[1-5]"))opcaoPausa(Integer.parseInt(tecla));
            if(painel.equals("inventario")){
                if(tecla.equals("UP"))selecionado=Math.max(0,selecionado-1);
                if(tecla.equals("DOWN"))selecionado=Math.min(mundo.getBolsa().listarItens().size()-1,selecionado+1);
                if(tecla.equals("ENTER"))mundo.usarItem(selecionado);
            }
            return;
        }
        MundoAcao.Comandos c=mundo.getComandos();
        switch(tecla){case "SPACE"->c.pulo=true;case "J"->c.ataque=true;case "F"->c.forte=true;case "K"->c.especial=true;case "U"->c.gelo=true;case "SHIFT"->c.esquiva=true;case "E"->c.interagir=true;case "H"->c.item=true;case "R"->c.meditar=true;default->{}}
        movimento();
    }
    private void soltar(String tecla){teclas.remove(tecla);teclasBloqueadas.remove(tecla);if(mundo!=null&&tecla.equals("SPACE")&&(controleEstado&A)==0)mundo.getComandos().soltarPulo=true;movimento();}
    private void movimento(){
        if(mundo==null||!painel.isEmpty())return;
        MundoAcao.Comandos c=mundo.getComandos();
        c.esquerda=teclas.contains("A")||teclas.contains("LEFT")||(controleEstado&ESQUERDA)!=0;
        c.direita=teclas.contains("D")||teclas.contains("RIGHT")||(controleEstado&DIREITA)!=0;
        c.baixo=teclas.contains("DOWN")||teclas.contains("S")||(controleEstado&BAIXO)!=0;
        c.correr=teclas.contains("SHIFT")||(controleEstado&B)!=0;
        c.defender=teclas.contains("L")||(controleEstado&LT)!=0;
    }

    private void escolherDialogo(int opcao){mundo.escolher(opcao);opcaoControle=0;}

    void controle(int estado,int apertados,int soltos,boolean conectado){
        if(mundo==null)return;
        controleBloqueado&=estado;
        estado&=~controleBloqueado;apertados&=~controleBloqueado;
        if(((soltos&A)!=0||!conectado&&(controleEstado&A)!=0)&&!teclas.contains("SPACE"))
            mundo.getComandos().soltarPulo=true;
        controleEstado=estado;
        controleConectado=conectado;
        movimento();
        if(apertados==0)return;
        boolean confirma=(apertados&A)!=0,volta=(apertados&B)!=0;
        if(mundo.isIntroducao()||mundo.isVitoria()||!mundo.getHeroi().personagemVivo()){
            if(confirma)pulso("ENTER");
            return;
        }
        if(!mundo.getDialogo().isEmpty()){
            int limite=mundo.opcoesDialogo().size();
            opcaoControle=Math.min(opcaoControle,limite-1);
            if((apertados&CIMA_MENU)!=0)opcaoControle=(opcaoControle+limite-1)%limite;
            if((apertados&BAIXO)!=0)opcaoControle=(opcaoControle+1)%limite;
            if(volta)pulso("ESCAPE");
            else if(confirma)escolherDialogo(opcaoControle+1);
            return;
        }
        if((apertados&START)!=0||volta&&!painel.isEmpty()){pulso("ESCAPE");return;}
        if((apertados&BACK)!=0){pulso("M");return;}
        if((apertados&LB)!=0){pulso("I");return;}
        if((apertados&CIMA)!=0&&painel.isEmpty()){pulso("O");return;}
        if(!painel.isEmpty()){
            if(painel.equals("pausa")){
                if((apertados&CIMA_MENU)!=0)opcaoControle=(opcaoControle+4)%5;
                if((apertados&BAIXO)!=0)opcaoControle=(opcaoControle+1)%5;
                if(confirma)opcaoPausa(opcaoControle+1);
            } else if(painel.equals("inventario")){
                if((apertados&CIMA_MENU)!=0)pulso("UP");
                if((apertados&BAIXO)!=0)pulso("DOWN");
                if(confirma)pulso("ENTER");
            }
            return;
        }
        MundoAcao.Comandos c=mundo.getComandos();
        if(confirma)c.pulo=true;
        if(volta)c.esquiva=true;
        if((apertados&X)!=0)c.ataque=true;
        if((apertados&Y)!=0)c.interagir=true;
        if((apertados&RB)!=0)c.especial=true;
        if((apertados&RT)!=0){if(mundo.isMago())c.gelo=true;else c.forte=true;}
        if((apertados&RS)!=0)c.meditar=true;
        if((apertados&LS)!=0)c.item=true;
    }

    private void pulso(String tecla){
        if(teclas.contains(tecla))return;
        pressionar(tecla);
        soltar(tecla);
    }
    private void opcaoPausa(int opcao){switch(opcao){case 1->painel="";case 2->mundo.salvar();case 3->mundo.setDificil(!mundo.isDificil());case 4->AudioEcos.setAtivo(!AudioEcos.isAtivo());case 5->{mundo.salvar();tela.mostrarInicioEcos();}default->{}}limparTeclas();}
    private void mouse(int x,int y){
        Point2D ponto=Viewport.ajustar(getWidth(),getHeight()).converter(x,y);
        if(ponto.getX()<0||ponto.getX()>1280||ponto.getY()<0||ponto.getY()>720)return;
        x=(int)((ponto.getX()-64)/1.2);y=(int)(ponto.getY()/1.2);
        requestFocusInWindow();if(mundo==null)return;
        if(mundo.isIntroducao()){if(++introducao>=INTRO.length)mundo.finalizarIntroducao();return;}
        if(mundo.isVitoria()){tela.mostrarInicioEcos();return;}
        if(!mundo.getHeroi().personagemVivo()){mundo.respawn();return;}
        if(!mundo.getDialogo().isEmpty()){
            int inicio=dialogoTopo(),opcao=(y-inicio)/37+1;
            if(x>=88&&x<=868&&y>=inicio&&(y-inicio)%37<30&&opcao<=mundo.opcoesDialogo().size())escolherDialogo(opcao);
            return;
        }
        if(painel.equals("pausa")){int opcao=(y-226)/42+1;if(y>=226&&opcao<=5)opcaoPausa(opcao);return;}
        if(painel.equals("inventario")&&y>=195&&y<475){int linha=(y-195)/35+Math.max(0,selecionado-7);if(linha<mundo.getBolsa().listarItens().size()){selecionado=linha;mundo.usarItem(linha);}}
    }
    private void quadro(){
        long agora=System.nanoTime();double dt=Math.min(.1,(agora-anterior)/1e9);anterior=agora;
        if(!isShowing()||mundo==null){loop.stop();return;}
        if(!tela.isFocused()){if(!mundo.isIntroducao())painel="pausa";limparTeclas();acumulador=0;repaint();return;}
        tempo+=dt;
        if(painel.isEmpty()){
            int mapaAnterior=mundo.getMapa().id();
            acumulador+=dt;while(acumulador>=1.0/120){mundo.atualizar(1.0/120);acumulador-=1.0/120;}
            double alvo=Math.max(0,Math.min(mundo.getMapa().largura()-960,mundo.getCorpo().centroX()-390));
            if(mundo.getDialogo().equals("entradaGrom"))alvo=mundo.getMapa().largura()-960;
            if(mapaAnterior!=mundo.getMapa().id())camera=alvo;
            camera+=(alvo-camera)*Math.min(1,dt*7);camera=Math.max(0,Math.min(mundo.getMapa().largura()-960,camera));
            AudioEcos.tocar(mundo.consumirSom());
            AudioEcos.atualizarAmbiente(mundo.getMapa().tema(),mundo.getInimigos().stream().anyMatch(i->i.chefe()&&i.vivo()));
            animador.atualizar(mundo,dt);
        }else acumulador=0;
        repaint();
    }
    @Override protected void paintComponent(Graphics original){
        super.paintComponent(original);if(mundo==null)return;
        Graphics2D g=(Graphics2D)original.create();AssetManager.preparar(g);
        g.setColor(Color.BLACK);g.fillRect(0,0,getWidth(),getHeight());
        Viewport viewport=Viewport.ajustar(getWidth(),getHeight());
        g.translate(viewport.x(),viewport.y());g.scale(viewport.escala(),viewport.escala());g.clipRect(0,0,1280,720);
        Graphics2D ambiente=(Graphics2D)g.create();ambiente.scale(4.0/3,4.0/3);ambiente.translate(0,-40);
        CenarioRaizes.fundo(ambiente,mundo.getMapa(),camera,tempo,efeitosAmbiente);
        Graphics2D cena=(Graphics2D)ambiente.create();
        double tremor=mundo.getTremor()*12;
        cena.translate(-Math.floor(camera)+Math.sin(tempo*155)*tremor,Math.cos(tempo*127)*tremor*.55);
        CenarioRaizes.terreno(cena,mundo.getMapa(),tempo);pontos(cena);
        for(MundoAcao.Perigo perigo:mundo.getPerigos()){
            if(!visivel(perigo.x))continue;
            int x=(int)perigo.x;
            int largura=(int)perigo.largura,metade=largura/2;
            boolean tinta=perigo.tipo.equals("tinta");
            if(perigo.espera>0){
                cena.setColor(tinta?new Color(194,93,245,100):new Color(255,109,86,95));cena.fillOval(x-metade,490,largura,10);
                cena.setColor(tinta?new Color(223,160,255):new Color(255,164,119));cena.drawOval(x-metade,490,largura,10);
                if(tinta)cena.drawLine(x-metade/2,495,x+metade/2,495);
            }else{
                if(efeitosAmbiente)LuzEcos.halo(cena,tinta?LuzEcos.Tom.VEU:LuzEcos.Tom.RAIZES,x,tinta?430:468,86,.8f);
                cena.setColor(tinta?new Color(154,78,197,210):new Color(111,103,60));
                cena.fillPolygon(new int[]{x-metade,x-12,x+2,x+14,x+metade},new int[]{500,463,tinta?375:430,463,500},5);
            }
        }
        for(MundoAcao.Inimigo i:mundo.getInimigos()){
            if(!visivel(i.corpo.centroX())||!i.vivo()&&i.morte>1)continue;
            if(i.vivo()&&i.chefe()&&efeitosAmbiente){
                LuzEcos.Tom tom=i.tipo.equals("chefe")?LuzEcos.Tom.RAIZES:i.tipo.equals("vespera")?LuzEcos.Tom.GELO:LuzEcos.Tom.VEU;
                LuzEcos.halo(cena,tom,i.corpo.centroX(),i.corpo.y+38,110,i.estado==MundoAcao.EstadoIA.PREPARACAO?.9f:.52f);
            }
            ElencoEcos.monstro(cena,i,tempo);
            if(i.vivo()){
                if(!i.chefe())barra(cena,(int)i.corpo.centroX()-25,(int)i.corpo.y-17,50,5,i.personagem.getVida()/(double)i.personagem.getVidaTotal(),new Color(209,96,98));
                if(i.estado==MundoAcao.EstadoIA.PREPARACAO)avisoAtaque(cena,i);
                if(i.lentidao>0){cena.setColor(new Color(126,213,246,100));cena.drawRect((int)i.corpo.x-2,(int)i.corpo.y-2,(int)i.corpo.largura+4,(int)i.corpo.altura+4);}
            }
        }
        CorpoPlataforma c=mundo.getCorpo();
        if(mundo.isAtaqueForte()&&mundo.getAtaqueTempo()>=0&&mundo.getAtaqueTempo()<mundo.getPreparacaoAtaque()){
            double carga=mundo.getAtaqueTempo()/mundo.getPreparacaoAtaque();
            cena.setColor(new Color(255,205,110,(int)(80+carga*140)));
            cena.drawArc((int)c.centroX()-22,(int)c.y-13,44,44,90,(int)(-360*carga));
        }
        if(efeitosAmbiente&&mundo.isMago()&&mundo.getAtaqueTempo()>=0&&mundo.getAtaqueTempo()<.3)
            LuzEcos.halo(cena,tomMagia(mundo.getElementoAtaque()),c.centroX()+mundo.getDirecao()*24,c.y+21,76,.9f);
        boolean visivel=mundo.getInvulneravel()<=0||((int)(tempo*15))%2==0;
        if(visivel){
            animador.desenhar(cena,c.centroX(),c.base(),mundo.getDirecao());
        }
        if(mundo.isMago())EfeitosMagia.personagem(cena,mundo,tempo);
        if(mundo.isAtaqueAtivo()&&!mundo.isMago()){
            corte(cena,c);
        }
        for(MundoAcao.Projetil p:mundo.getProjeteis()){
            if(!visivel(p.x))continue;
            if(efeitosAmbiente)LuzEcos.halo(cena,p.hostil?LuzEcos.Tom.VEU:tomMagia(p.elemento),p.x,p.y,50,.85f);
            EfeitosMagia.projetil(cena,p,tempo);
        }
        for(MundoAcao.Efeito e:mundo.getEfeitos()){
            if(!visivel(e.x))continue;
            double progresso=1-e.vida/e.total;int px=(int)e.x,py=(int)e.y;
            Color cor=e.tipo.equals("impacto-fogo")?new Color(255,164,68):e.tipo.equals("impacto-gelo")?new Color(168,237,255):e.tipo.equals("dano")?new Color(255,130,140):e.tipo.equals("cura")?new Color(142,234,190):new Color(142,222,255);
            cena.setColor(new Color(cor.getRed(),cor.getGreen(),cor.getBlue(),(int)(e.vida/e.total*200)));
            for(int k=0;k<12;k++){double a=k*2.399;int raio=(int)(progresso*55);cena.fillRect(px+(int)(Math.cos(a)*raio),py+20+(int)(Math.sin(a)*raio),3,3);}
            texto(cena,e.texto,px-12,py-(int)(progresso*30),16,cor);
        }
        cena.dispose();
        if(efeitosAmbiente)CenarioRaizes.frente(ambiente,camera,tempo);ambiente.dispose();
        g.setPaint(BASE_HUD);g.fillRect(0,600,1280,120);
        hudNovo.desenhar(g,mundo,tela.getJogo(),tempo,controleConectado);
        RegiaoEldoria.Ponto proximo=mundo.pontoProximo();
        Graphics2D interfaceLegada=(Graphics2D)g.create();interfaceLegada.translate(64,0);interfaceLegada.scale(1.2,1.2);
        if(proximo!=null)etiqueta(interfaceLegada,(controleConectado?"Y":"E")+"  "+proximo.nome(),480,515);
        g.dispose();g=interfaceLegada;
        if(mundo.isIntroducao())introducao(g);
        else if(!mundo.getHeroi().personagemVivo())telaFinal(g,false);
        else if(mundo.isVitoria())telaFinal(g,true);
        else if(!mundo.getDialogo().isEmpty())dialogo(g);
        else if(!painel.isEmpty())sobreposicao(g);
        g.dispose();
    }
    private boolean visivel(double x){return x>=camera-190&&x<=camera+1150;}
    private static LuzEcos.Tom tomMagia(String elemento){
        return switch(elemento){case "fogo"->LuzEcos.Tom.FOGO;case "gelo"->LuzEcos.Tom.GELO;default->LuzEcos.Tom.ARCANO;};
    }
    private void avisoAtaque(Graphics2D g,MundoAcao.Inimigo i){
        int x=(int)i.corpo.centroX(),y=(int)i.corpo.base();
        texto(g,"!",x-4,(int)i.corpo.y-26,25,new Color(255,202,133));
        g.setColor(new Color(255,159,117,142));
        if(i.tipo.equals("vespera")&&i.padrao%2!=0){
            int direcao=(int)i.direcao,distancia=i.personagem.getVida()*2<i.personagem.getVidaTotal()?350:231;
            for(int d=23;d<distancia;d+=27){
                int px=x+d*direcao;
                g.drawLine(px-5*direcao,y-13,px,y-9);g.drawLine(px,y-9,px-5*direcao,y-5);
            }
        }else if(i.tipo.equals("arquivista")&&i.padrao%2==0){
            int alvo=(int)i.alvo;
            g.drawOval(alvo-30,488,60,12);
        }else g.fillOval((int)i.corpo.x-15,y-4,(int)i.corpo.largura+30,9);
    }
    private void corte(Graphics2D g,CorpoPlataforma corpo){
        double t=Math.max(0,Math.min(1,(mundo.getAtaqueTempo()-mundo.getPreparacaoAtaque())/(mundo.getFimAtivoAtaque()-mundo.getPreparacaoAtaque())));
        int raio=mundo.isAtaqueEspecial()?145:84;
        Graphics2D efeito=(Graphics2D)g.create();
        efeito.translate(corpo.centroX(),corpo.y+24);
        efeito.scale(mundo.getDirecao(),1);
        int combo=mundo.getCombo();
        int angulo=mundo.isAtaqueEspecial()?(int)(25-t*320):combo==2?(int)(-65+t*105):(int)(65-t*105);
        int extensao=mundo.isAtaqueEspecial()?110:combo==2?-62:62;
        int altura=mundo.isAtaqueEspecial()?49:combo==3?65:45;
        int alfa=(int)(225*Math.sin(Math.PI*(.08+.90*t)));
        for(int camada=2;camada>=0;camada--){
            efeito.setStroke(TRILHA[camada]);
            efeito.setColor(camada==0?new Color(237,252,255,alfa):new Color(95,193,253,alfa/(camada+2)));
            efeito.drawArc(-raio,-altura,raio*2,altura*2,angulo,extensao);
        }
        efeito.dispose();
    }
    private void pontos(Graphics2D g){
        for(RegiaoEldoria.Ponto p:mundo.getMapa().pontos()){
            if(!visivel(p.x()))continue;
            int x=(int)p.x(),y=(int)p.y();boolean feito=mundo.getFatos().contains(p.id());
            if(p.tipo().equals("npc")||p.tipo().equals("loja")){
                if(p.id().equals("irmao")&&mundo.getFatos().contains("tomas"))continue;
                if(p.tipo().equals("loja")){
                    if(efeitosAmbiente&&p.id().equals("mercador"))LuzEcos.luzFixa(g,mundo.getMapa(),LuzEcos.Tom.FOGO,x-25,y-37,92,.82f);
                    ElencoEcos.comerciante(g,p.id(),x,y,tempo);
                }else ArteEcos.pessoa(g,x,y,1,tempo,false,p.id().equals("lia"),false,-2,new Color(145,107,125),false);
                etiqueta(g,p.nome(),x,y-85);
            }else if(p.tipo().equals("descanso")){
                if(efeitosAmbiente)LuzEcos.luzFixa(g,mundo.getMapa(),LuzEcos.Tom.FOGO,x,y-22,116,(float)(.83+.14*Math.sin(tempo*12)));
                g.setColor(new Color(243,168,79,20));g.fillOval(x-65,y-115,130,135);
                g.setColor(new Color(99,73,56));g.fillRect(x-22,y-8,44,8);
                g.setColor(new Color(249,170,74));g.fillPolygon(new int[]{x-13,x-8,x+2,x+14},new int[]{y-6,y-37-(int)(Math.sin(tempo*8)*4),y-19,y-6},4);
                g.setColor(new Color(255,225,149));g.fillOval(x-4,y-20,10,16);
            }else if(p.tipo().equals("saida")){
                g.setColor(new Color(155,184,166));g.fillRect(x-3,y-66,6,66);g.setColor(new Color(109,135,126));g.fillRect(x-31,y-65,64,25);
                texto(g,p.destino()<mundo.getMapa().id()?"<":" >",x-8,y-47,17,OURO);
            }else if(p.tipo().equals("bau")){
                g.setColor(new Color(94,66,47));g.fillRoundRect(x-20,y-27,40,27,6,6);g.setColor(OURO);g.drawRect(x-20,y-27,40,27);g.fillRect(x-3,y-15,6,10);
                if(feito){g.setColor(new Color(20,24,30));g.fillRect(x-17,y-22,34,10);}
            }else if(p.tipo().equals("runa")){
                g.setColor(new Color(106,182,182,25));g.fillOval(x-34,y-67,68,70);
                g.setPaint(new GradientPaint(x-18,y-42,new Color(93,115,110),x+18,y,new Color(34,51,58)));
                g.fillPolygon(new int[]{x-18,x-13,x+9,x+18,x+15,x-16},new int[]{y,y-41,y-48,y-36,y,y},6);
                g.setColor(feito?new Color(139,224,207):new Color(176,152,206));
                g.drawPolygon(new int[]{x,x+8,x,x-8},new int[]{y-37,y-24,y-11,y-24},4);
            }else if(!feito){
                if(efeitosAmbiente&&(p.tipo().startsWith("selo")||p.tipo().equals("reliquia")))
                    LuzEcos.halo(g,LuzEcos.Tom.GELO,x,y-29,89,.72f);
                g.setColor(new Color(151,224,196,35));g.fillOval(x-25,y-46,50,50);
                g.setColor(p.tipo().equals("coleta")?new Color(147,215,157):OURO);
                int pulso=(int)(Math.sin(tempo*3)*3);
                g.fillPolygon(new int[]{x,x+9,x,x-9},new int[]{y-35+pulso,y-23+pulso,y-11+pulso,y-23+pulso},4);
            }
        }
    }
    private void introducao(Graphics2D g){
        g.setColor(new Color(4,10,20,215));g.fillRect(0,0,960,600);
        texto(g,"ECOS DO VEU",90,177,43,OURO);texto(g,"A GUERRA DOS TREZE SELOS",93,211,17,TEXTO);
        g.setColor(new Color(107,153,150));g.drawLine(92,245,860,245);
        paragrafo(g,INTRO[Math.min(introducao,INTRO.length-1)],92,303,755,22,TEXTO);
        texto(g,(controleConectado?"A":"ENTER ou clique")+" para continuar   "+(introducao+1)+" / "+INTRO.length,92,475,14,OURO);
    }
    private int dialogoTopo(){return mundo.opcoesDialogo().size()>3?377:389;}
    private void dialogo(Graphics2D g){
        g.setColor(new Color(5,12,23,240));g.fillRoundRect(66,257,828,318,14,14);
        paragrafo(g,mundo.getMensagem(),90,291,775,18,TEXTO);
        int y=dialogoTopo(),indice=0;
        for(String opcao:mundo.opcoesDialogo()){
            g.setColor(controleConectado&&indice==opcaoControle?new Color(76,107,114):new Color(46,66,81));
            g.fillRoundRect(88,y,780,30,6,6);texto(g,opcao,102,y+22,14,OURO);y+=37;indice++;
        }
        texto(g,controleConectado?"Direcional seleciona   A confirma   B fecha":"Número escolhe   Esc fecha",90,569,12,TEXTO);
    }
    private void sobreposicao(Graphics2D g){
        g.setColor(new Color(4,11,22,230));g.fillRect(0,0,960,600);
        texto(g,painel.toUpperCase(Locale.ROOT),76,118,29,OURO);texto(g,"ESC fecha  /  I inventario  /  O missoes  /  M mapa",76,148,12,TEXTO);
        if(painel.equals("pausa")){
            String[] opcoes={"1 Continuar","2 Salvar agora","3 Dificuldade: "+(mundo.isDificil()?"Dificil":"Normal"),"4 Audio: "+(AudioEcos.isAtivo()?"ligado":"desligado"),"5 Salvar e voltar ao menu"};
            for(int i=0;i<opcoes.length;i++){g.setColor(controleConectado&&i==opcaoControle?new Color(76,107,114):new Color(36,57,74));g.fillRoundRect(170,226+i*42,620,34,7,7);texto(g,opcoes[i],192,250+i*42,16,TEXTO);}
            texto(g,"V efeitos ambientais: "+(efeitosAmbiente?"ligados":"desligados"),76,457,12,TEXTO);
            texto(g,"Z volume efeitos: "+Math.round(AudioEcos.getVolumeEfeitos()*100)+"%   X volume musica: "+Math.round(AudioEcos.getVolumeMusica()*100)+"%",76,480,13,OURO);
            texto(g,"F11 tela cheia  |  Normal: avisos maiores. Dificil: maior agressividade.",76,503,13,OURO);
            texto(g,controleConectado?"Analógico mover  A pular  X leve  Y interagir  B dash  RB especial  LT defesa":"A/D mover  ESPAÇO pular  J leve (3 toques)  F forte  K especial  L defender",76,535,12,TEXTO);
            texto(g,controleConectado?"RT forte/gelo  LS poção  RS meditação  LB inventário  Cima diário  Back mapa":"SHIFT dash  E interagir  H poção  R meditar  U gelo  I itens  O diário  M mapa",76,560,12,TEXTO);
        }else if(painel.equals("diario")){
            int y=202;for(String linha:mundo.diario()){texto(g,linha,76,y,15,TEXTO);y+=43;}
            paragrafo(g,"Borin, Mira e as inscrições da trilha guardam pistas sobre os selos.",76,525,800,15,OURO);
        }else if(painel.equals("inventario")){
            java.util.List<Item> itens=mundo.getBolsa().listarItens();int inicio=Math.max(0,selecionado-7);
            for(int i=inicio;i<Math.min(itens.size(),inicio+8);i++){
                int y=195+(i-inicio)*35;Item item=itens.get(i);g.setColor(i==selecionado?new Color(65,89,101):new Color(25,43,58));g.fillRoundRect(75,y,810,30,5,5);
                texto(g,(item instanceof Arma?"[ARMA] ":"[POCAO] ")+item.getNome()+(item==mundo.getBolsa().getArmaEquipada()?"  EQUIPADA":"")+"  +"+(item instanceof Arma?((Arma)item).getBonusAtaque()+" ataque":((Pocao)item).getQuantidadeCura()+" vida"),88,y+21,13,TEXTO);
            }
            texto(g,"SETAS selecionam / ENTER ou clique usa ou equipa. Ataque total: "+mundo.getBolsa().getAtaqueTotal(),76,515,13,OURO);
            texto(g,"Moedas: "+mundo.getMoedas()+"   Armas nao acumulam bonus ao reequipar.",76,543,13,TEXTO);
        }else{
            String[] nomes={"ELDORIA","FLORESTA","CAVERNA","RUÍNAS","GROM","CANAIS","CAMPANÁRIO","ARQUIVO"};
            int[][] pos={{90,236},{310,236},{310,320},{535,236},{750,236},{750,412},{535,412},{310,412}};
            g.setColor(new Color(106,137,140));g.setStroke(new BasicStroke(3));g.drawLine(150,258,810,258);g.drawLine(370,258,370,343);g.drawLine(810,258,810,433);g.drawLine(810,433,370,433);
            for(int i=0;i<nomes.length;i++){int px=pos[i][0],py=pos[i][1];g.setColor(i==mundo.getMapa().id()?new Color(85,138,133):new Color(38,61,77));g.fillRoundRect(px,py,120,45,8,8);texto(g,nomes[i],px+10,py+27,13,TEXTO);}
            texto(g,"Exploracao da trilha: "+(int)(mundo.getCorpo().x/mundo.getMapa().largura()*100)+"%  |  E nas placas muda de area",76,495,13,OURO);
            texto(g,"Rotas fisicas conectadas. A caverna e as plataformas escondem recompensas.",76,527,13,TEXTO);
        }
    }
    private void telaFinal(Graphics2D g,boolean venceu){
        g.setColor(new Color(5,10,20,225));g.fillRect(0,0,960,600);
        texto(g,venceu?"O LIVRO DOS NOMES":"O VEU CHAMA",90,178,39,venceu?OURO:new Color(227,133,143));
        paragrafo(g,mundo.getMensagem(),92,242,760,20,TEXTO);
        texto(g,(controleConectado?"A":"ENTER ou clique")+(venceu?" para voltar ao menu":" para voltar ao último descanso"),92,509,16,OURO);
    }
    private static String abreviar(String s,int max){return s.length()>max?s.substring(0,max-3)+"...":s;}
    private static void barra(Graphics2D g,int x,int y,int w,int h,double valor,Color cor){g.setColor(new Color(14,22,32));g.fillRect(x,y,w,h);g.setColor(cor);g.fillRect(x,y,(int)(w*Math.max(0,Math.min(1,valor))),h);}
    private static void texto(Graphics2D g,String s,int x,int y,int tamanho,Color cor){g.setFont(new Font("SansSerif",Font.BOLD,tamanho));g.setColor(new Color(0,0,0,120));g.drawString(s,x+1,y+1);g.setColor(cor);g.drawString(s,x,y);}
    private static void etiqueta(Graphics2D g,String s,int x,int y){g.setFont(new Font("SansSerif",Font.BOLD,12));int w=g.getFontMetrics().stringWidth(s);g.setColor(new Color(7,16,28,220));g.fillRoundRect(x-w/2-11,y-18,w+22,26,7,7);texto(g,s,x-w/2,y,12,OURO);}
    private static void paragrafo(Graphics2D g,String s,int x,int y,int largura,int tamanho,Color cor){g.setFont(new Font("SansSerif",Font.BOLD,tamanho));String linha="";for(String palavra:s.split(" ")){if(g.getFontMetrics().stringWidth(linha+palavra)>largura){texto(g,linha,x,y,tamanho,cor);y+=tamanho+9;linha="";}linha+=palavra+" ";}texto(g,linha,x,y,tamanho,cor);}
}
