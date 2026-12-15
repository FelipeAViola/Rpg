package view;

import controller.*;
import model.*;
import view.util.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;

/** Renderizacao e entrada do modo lateral. A simulacao roda a 120 Hz, separada do desenho. */
public final class PainelAventura extends JPanel {
    private final TelaPrincipal tela;
    private MundoAcao mundo;
    private final Set<String> teclas=new HashSet<>();
    private final javax.swing.Timer loop;
    private long anterior;
    private double acumulador,camera,tempo,zoom=1;
    private String painel="";
    private int introducao,selecionado;
    private final MenuCasaLia menuCasa=new MenuCasaLia();
    private String ultimoMenuCasa="";
    private int mapaCamera=-1;
    private final ControleXbox controle=new ControleXbox();
    private int botoesControle;
    private boolean usandoControle;
    private AnimadorPersonagem animador=new AnimadorPersonagem();
    private final HudAventura hudNovo=new HudAventura();
    private boolean efeitosAmbiente=true;
    private boolean depurarGrom=Boolean.getBoolean("ecos.debug.grom");
    private java.awt.image.BufferedImage fundoArena;
    private int cameraFundoArena=Integer.MIN_VALUE;
    private long amostraFps=System.nanoTime();
    private int pinturas;
    private double pinturasPorSegundo,milissegundosPintura;
    private static final Color OURO=new Color(236,209,153), TEXTO=new Color(221,232,235);
    private static final String[] INTRO={
        "Treze guardioes selaram a passagem entre os vivos e o Veu.",
        "Malachar procurou a eternidade. O ritual partiu os selos e corrompeu os guardioes.",
        "Voce desperta perto de Eldoria. Uma marca em sua mao responde ao chamado das raizes."
    };
    public PainelAventura(TelaPrincipal tela){
        this.tela=tela;setFocusable(true);setFocusTraversalKeysEnabled(false);setBackground(new Color(12,22,33));
        String[] nomes={"A","D","LEFT","RIGHT","DOWN","S","SPACE","J","K","L","SHIFT","E","I","M","O","ESCAPE","ENTER","H","R","U","UP","Z","X","V","F3","F4","F5","F6","F8","1","2","3","4","5","6","7","8","9"};
        for(String nome:nomes){ligar("pressed "+nome,()->{usandoControle=false;pressionar(nome);});ligar("released "+nome,()->soltar(nome));}
        addHierarchyListener(e->{if(!isShowing())limparTeclas();});
        addMouseListener(new MouseAdapter(){@Override public void mousePressed(MouseEvent e){mouse(e.getX(),e.getY());}});
        loop=new javax.swing.Timer(16,e->quadro());loop.setCoalesce(true);
    }
    private void ligar(String tecla,Runnable acao){getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla),tecla);getActionMap().put(tecla,new AbstractAction(){public void actionPerformed(ActionEvent e){if(isShowing()&&mundo!=null)acao.run();}});}
    public void aoExibir(MundoAcao novo){zoom=1;mundo=novo;animador=new AnimadorPersonagem();camera=Math.max(0,Math.min(novo.getMapa().largura()-960,novo.getCorpo().x-350));mapaCamera=novo.getMapa().id();painel="";introducao=0;ultimoMenuCasa="";limparTeclas();if(novo.naCasaLia()||mapaCamera==0)CenarioCasaLia.preparar();animador.atualizar(novo,1.0/120);anterior=System.nanoTime();acumulador=0;loop.start();requestFocusInWindow();repaint();}
    public void encerrar(){loop.stop();limparTeclas();AudioEcos.encerrar();}
    private void limparTeclas(){teclas.clear();if(mundo!=null){MundoAcao.Comandos c=mundo.getComandos();c.esquerda=c.direita=c.correr=c.defender=c.baixo=false;c.limparEventos();}}
    private void pressionar(String tecla){
        if(!teclas.add(tecla))return;
        if(mundo.getAcaoResidencia()!=null)return;
        if(tecla.equals("F3")){depurarGrom=!depurarGrom;repaint();return;}
        if(tecla.equals("ENTER"))mundo.pularCenaGrom();
        if(mundo.isLaboratorioGrom()&&tecla.matches("F[4568]")){
            for(var i:mundo.getInimigos())if(i.grom!=null)switch(tecla){
                case "F4"->i.grom.depurarFase(i.grom.fase()%3+1);
                case "F5"->i.grom.reiniciar();
                case "F6"->i.grom.depurarAtaque(CombateGrom.Ataque.values()[(i.grom.ataque().ordinal()+1)%CombateGrom.Ataque.values().length]);
                case "F8"->i.grom.pularApresentacao();
            }
            return;
        }
        if(mundo.isIntroducao()){if(tecla.equals("ENTER")||tecla.equals("E")){if(++introducao>=INTRO.length)mundo.finalizarIntroducao();}return;}
        if(!mundo.getHeroi().personagemVivo()){if(tecla.equals("ENTER")){mundo.respawn();camera=Math.max(0,mundo.getCorpo().x-350);}return;}
        if(mundo.isVitoria()){if(tecla.equals("ENTER")||tecla.equals("ESCAPE"))tela.mostrarInicioEcos();return;}
        if(MenuCasaLia.aberto(mundo)){menuCasa.tecla(mundo,tecla);return;}
        if(!mundo.getDialogo().isEmpty()){
            if(tecla.matches("[123]"))mundo.escolher(Integer.parseInt(tecla));
            else if(tecla.equals("ENTER")&&!mundo.getDialogo().equals("final"))mundo.escolher(1);
            return;
        }
        if(tecla.equals("ESCAPE")){painel=painel.isEmpty()?"pausa":"";limparTeclas();return;}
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
                if(tecla.equals("ENTER"))usarItemInventario(selecionado);
            }
            return;
        }
        MundoAcao.Comandos c=mundo.getComandos();
        switch(tecla){case "SPACE"->c.pulo=true;case "J"->c.ataque=true;case "K"->c.especial=true;case "U"->c.gelo=true;case "SHIFT"->c.esquiva=true;case "E"->c.interagir=true;case "H"->c.item=true;case "R"->c.meditar=true;default->{}}
        movimento();
    }
    private void soltar(String tecla){teclas.remove(tecla);if(mundo!=null&&tecla.equals("SPACE"))mundo.getComandos().soltarPulo=true;movimento();}
    private void movimento(){
        if(mundo==null)return;
        MundoAcao.Comandos c=mundo.getComandos();
        int botoes=painel.isEmpty()&&mundo.getDialogo().isEmpty()?botoesControle:0;
        c.esquerda=teclas.contains("A")||teclas.contains("LEFT")||(botoes&ControleXbox.ESQUERDA)!=0;
        c.direita=teclas.contains("D")||teclas.contains("RIGHT")||(botoes&ControleXbox.DIREITA)!=0;
        c.baixo=teclas.contains("DOWN")||teclas.contains("S")||(botoes&ControleXbox.BAIXO)!=0;
        c.correr=teclas.contains("SHIFT");
        c.defender=teclas.contains("L")||(botoes&ControleXbox.LB)!=0;
    }

    private void lerControle(){
        int atual=controle.botoes();
        if(atual==ControleXbox.DESCONECTADO){
            if(botoesControle!=0){botoesControle=0;movimento();}
            usandoControle=false;
            return;
        }
        int anterior=botoesControle,novos=atual&~anterior;
        botoesControle=atual;
        if(novos!=0)usandoControle=true;
        if(mundo.getAcaoResidencia()!=null)return;
        boolean menu=MenuCasaLia.aberto(mundo)||!painel.isEmpty()||!mundo.getDialogo().isEmpty();
        if(menu){
            if((novos&ControleXbox.CIMA)!=0)teclaControle("UP");
            if((novos&ControleXbox.BAIXO)!=0)teclaControle("DOWN");
            if((novos&ControleXbox.ESQUERDA)!=0)teclaControle("LEFT");
            if((novos&ControleXbox.DIREITA)!=0)teclaControle("RIGHT");
        }
        if((novos&ControleXbox.B)!=0)teclaControle("ESCAPE");
        else if((novos&ControleXbox.A)!=0)
            teclaControle(menu||mundo.isIntroducao()||mundo.isVitoria()||!mundo.getHeroi().personagemVivo()?"ENTER":"E");
        else if((novos&ControleXbox.MENU)!=0)teclaControle("ESCAPE");
        else if((novos&ControleXbox.Y)!=0&&!MenuCasaLia.aberto(mundo))teclaControle("I");
        else if((novos&ControleXbox.X)!=0)teclaControle("J");
        else if((novos&ControleXbox.RB)!=0)teclaControle("SPACE");
        if((anterior&ControleXbox.RB)!=0&&(atual&ControleXbox.RB)==0)mundo.getComandos().soltarPulo=true;
        if(atual!=anterior)movimento();
    }

    private void teclaControle(String tecla){
        if(teclas.contains(tecla))return;
        pressionar(tecla);
        teclas.remove(tecla);
    }
    private void opcaoPausa(int opcao){switch(opcao){case 1->painel="";case 2->mundo.salvar();case 3->mundo.setDificil(!mundo.isDificil());case 4->AudioEcos.setAtivo(!AudioEcos.isAtivo());case 5->{mundo.salvar();tela.mostrarInicioEcos();}default->{}}limparTeclas();}
    private void mouse(int x,int y){
        Point2D ponto=Viewport.ajustar(getWidth(),getHeight()).converter(x,y);
        if(ponto.getX()<0||ponto.getX()>1280||ponto.getY()<0||ponto.getY()>720)return;
        x=(int)((ponto.getX()-64)/1.2);y=(int)(ponto.getY()/1.2);
        requestFocusInWindow();if(mundo==null)return;
        usandoControle=false;
        if(mundo.getAcaoResidencia()!=null)return;
        if(mundo.isIntroducao()){if(++introducao>=INTRO.length)mundo.finalizarIntroducao();return;}
        if(mundo.isVitoria()){tela.mostrarInicioEcos();return;}
        if(!mundo.getHeroi().personagemVivo()){mundo.respawn();return;}
        if(MenuCasaLia.aberto(mundo)){menuCasa.mouse(mundo,x,y);return;}
        if(!mundo.getDialogo().isEmpty()){int opcao=(y-389)/37+1;if(y>=389&&opcao<=mundo.opcoesDialogo().size())mundo.escolher(opcao);return;}
        if(painel.equals("pausa")){int opcao=(y-226)/42+1;if(y>=226&&opcao<=5)opcaoPausa(opcao);return;}
        if(painel.equals("inventario")&&y>=195&&y<475){int linha=(y-195)/35+Math.max(0,selecionado-7);if(linha<mundo.getBolsa().listarItens().size()){selecionado=linha;usarItemInventario(linha);}}
    }
    private void usarItemInventario(int indice){
        mundo.usarItem(indice);
        if(mundo.getAcaoResidencia()!=null){painel="";movimento();}
        selecionado=Math.max(0,Math.min(selecionado,mundo.getBolsa().listarItens().size()-1));
    }
    private void quadro(){
        long agora=System.nanoTime();double dt=Math.min(.1,(agora-anterior)/1e9);anterior=agora;
        if(!isShowing()||mundo==null){loop.stop();return;}
        if(!tela.isFocused()){if(!mundo.isIntroducao()&&mundo.getAcaoResidencia()==null&&!MenuCasaLia.aberto(mundo))painel="pausa";limparTeclas();acumulador=0;repaint();return;}
        lerControle();
        tempo+=dt;
        if(painel.isEmpty()){
            acumulador+=dt;while(acumulador>=1.0/120){mundo.atualizar(1.0/120);acumulador-=1.0/120;}
            String atual=MenuCasaLia.aberto(mundo)?mundo.getDialogo():"";
            if(!atual.equals(ultimoMenuCasa)){menuCasa.abrir();ultimoMenuCasa=atual;}
            int mapaAtual=mundo.getMapa().id();
            if(mapaAtual!=mapaCamera){
                if(mundo.naCasaLia()||mapaCamera==RegiaoEldoria.CASA_LIA){camera=0;zoom=1;}
                mapaCamera=mapaAtual;
            }
            double alvoZoom=1, foco=mundo.getCorpo().centroX()-390;
            for(var chefe:mundo.getInimigos())if(chefe.grom!=null&&chefe.grom.estado()!=CombateGrom.Estado.DERROTADO) {
                var enquadramento=CameraGrom.calcular(chefe,mundo.getCorpo(),mundo.getMapa().largura());
                alvoZoom=enquadramento.zoom();foco=enquadramento.camera();
            }
            zoom+=(alvoZoom-zoom)*(1-Math.exp(-dt*(alvoZoom<zoom?6:2.5)));
            double limite=Math.max(0,mundo.getMapa().largura()-960/zoom);
            double alvo=Math.max(0,Math.min(limite,foco));
            camera+=(alvo-camera)*(1-Math.exp(-dt*7));camera=Math.max(0,Math.min(limite,camera));            AudioEcos.tocar(mundo.consumirSom());
            AudioEcos.atualizarAmbiente(mundo.getMapa().tema(),mundo.getInimigos().stream().anyMatch(i->i.chefe()&&i.vivo()));
            animador.atualizar(mundo,dt);
        }else acumulador=0;
        repaint();
    }
    @Override protected void paintComponent(Graphics original){
        long inicioPintura=System.nanoTime();
        super.paintComponent(original);if(mundo==null)return;
        Graphics2D g=(Graphics2D)original.create();AssetManager.preparar(g);
        g.setColor(Color.BLACK);g.fillRect(0,0,getWidth(),getHeight());
        Viewport viewport=Viewport.ajustar(getWidth(),getHeight());
        g.translate(viewport.x(),viewport.y());g.scale(viewport.escala(),viewport.escala());g.clipRect(0,0,1280,720);
        Graphics2D ambiente=(Graphics2D)g.create();ambiente.scale(4.0/3,4.0/3);ambiente.translate(0,-40);
        if(mundo.naCasaLia()) CenarioCasaLia.fundo(ambiente);
        else if(mundo.getMapa().id()==4){
            // Matte estatico exclusivo da arena. Neblina de frente e efeitos de combate continuam temporais.
            int chaveCamera=(int)Math.round(camera/3)*3;
            if(fundoArena==null)fundoArena=new java.awt.image.BufferedImage(960,650,java.awt.image.BufferedImage.TYPE_INT_RGB);
            if(chaveCamera!=cameraFundoArena){Graphics2D fundo=fundoArena.createGraphics();fundo.setColor(new Color(12,22,33));fundo.fillRect(0,0,960,650);
                CenarioRaizes.fundo(fundo,mundo.getMapa(),chaveCamera,tempo,false);fundo.dispose();cameraFundoArena=chaveCamera;}
            ambiente.drawImage(fundoArena,0,0,null);
        }else CenarioRaizes.fundo(ambiente,mundo.getMapa(),camera,tempo,efeitosAmbiente);
        Graphics2D cena=(Graphics2D)ambiente.create();
        cena.translate(0,500);cena.scale(zoom,zoom);cena.translate(0,-500);
        double tremor=mundo.getTremor()*12;
        cena.translate(-Math.floor(camera)+Math.sin(tempo*155)*tremor,Math.cos(tempo*127)*tremor*.55);
        if(mundo.naCasaLia()){
            cena.translate((960-RegiaoEldoria.LARGURA_CASA_LIA)/2.0,-39);
            CenarioCasaLia.sala(cena,mundo,tempo,efeitosAmbiente);
        }else{CenarioRaizes.terreno(cena,mundo.getMapa(),tempo);pontos(cena);}
        for(var i:mundo.getInimigos())if(i.grom!=null)AnimadorGrom.arena(cena,i,depurarGrom);
        for(MundoAcao.Perigo perigo:mundo.getPerigos()){
            int x=(int)perigo.x;
            if(perigo.espera>0){cena.setColor(new Color(255,109,86,70));cena.fillOval(x-29,490,58,10);cena.setColor(new Color(255,164,119));cena.drawOval(x-29,490,58,10);}
            else{cena.setColor(new Color(111,103,60));cena.fillPolygon(new int[]{x-25,x-8,x+2,x+10,x+25},new int[]{500,468,421,468,500},5);}
        }
        for(MundoAcao.Inimigo i:mundo.getInimigos()){
            if(i.grom==null&&!i.vivo()&&i.morte>1)continue;ArteEcos.monstro(cena,i,tempo);
            if(i.vivo()){
                double topo=i.tipo.equals("soldado")?AnimadorSoldadoRaizes.topo(i)-12:i.corpo.y-17;
                if(!i.chefe())barra(cena,(int)i.corpo.centroX()-25,(int)topo,50,5,i.personagem.getVida()/(double)i.personagem.getVidaTotal(),new Color(209,96,98));
                if(i.estado==MundoAcao.EstadoIA.PREPARACAO){texto(cena,"!",(int)i.corpo.centroX()-4,(int)topo-9,25,new Color(255,199,115));cena.setColor(new Color(238,103,88,75));cena.fillOval((int)i.corpo.x-15,(int)i.corpo.base()-4,(int)i.corpo.largura+30,9);}
                if(i.lentidao>0){cena.setColor(new Color(126,213,246,100));cena.drawRect((int)i.corpo.x-2,(int)i.corpo.y-2,(int)i.corpo.largura+4,(int)i.corpo.altura+4);}
            }
        }
        CorpoPlataforma c=mundo.getCorpo();
        boolean visivel=mundo.getInvulneravel()<=0||((int)(tempo*15))%2==0;
        if((visivel || mundo.poseCama()>0)&&!animador.desenharAcaoResidencia(cena,mundo)){
            animador.desenhar(cena,c.centroX(),c.base(),mundo.getDirecao());
        }
        if(mundo.isMago())EfeitosMagia.personagem(cena,mundo,tempo);
        if(mundo.getAtaqueTempo()>=.1&&mundo.getAtaqueTempo()<=.32&&!mundo.isMago()){
            corte(cena,c);
        }
        for(MundoAcao.Projetil p:mundo.getProjeteis()){
            EfeitosMagia.projetil(cena,p,tempo);
        }
        for(MundoAcao.Efeito e:mundo.getEfeitos()){
            if(e.tipo.startsWith("grom-")){AnimadorGrom.efeito(cena,e);continue;}
            double progresso=1-e.vida/e.total;int px=(int)e.x,py=(int)e.y;
            Color cor=e.tipo.equals("impacto-fogo")?new Color(255,164,68):e.tipo.equals("impacto-gelo")?new Color(168,237,255):e.tipo.equals("dano")?new Color(255,130,140):e.tipo.equals("cura")?new Color(142,234,190):new Color(142,222,255);
            cena.setColor(new Color(cor.getRed(),cor.getGreen(),cor.getBlue(),(int)(e.vida/e.total*200)));
            for(int k=0;k<12;k++){double a=k*2.399;int raio=(int)(progresso*55);cena.fillRect(px+(int)(Math.cos(a)*raio),py+20+(int)(Math.sin(a)*raio),3,3);}
            texto(cena,e.texto,px-12,py-(int)(progresso*30),16,cor);
        }
        if(depurarGrom)for(var i:mundo.getInimigos())if(i.grom!=null&&i.grom.estado()!=CombateGrom.Estado.DERROTADO)ArteGrom.desenharDepuracao(cena,i,mundo.getMapa());
        cena.dispose();
        if(efeitosAmbiente&&!mundo.naCasaLia())CenarioRaizes.frente(ambiente,camera,tempo);ambiente.dispose();
        g.setPaint(new GradientPaint(0,600,new Color(7,13,22,0),0,720,new Color(7,13,22,215)));g.fillRect(0,600,1280,120);
        hudNovo.desenhar(g,mundo,tela.getJogo(),tempo);
        if(mundo.isLaboratorioGrom())texto(g,Boolean.getBoolean("ecos.grom.captura")?"ENSAIO CONTROLADO / quadros do painel":String.format(java.util.Locale.ROOT,"%.1f pinturas/s | paint %.2f ms",pinturasPorSegundo,milissegundosPintura),270,610,11,Color.CYAN);
        RegiaoEldoria.Ponto proximo=mundo.pontoProximo();
        Graphics2D interfaceLegada=(Graphics2D)g.create();interfaceLegada.translate(64,0);interfaceLegada.scale(1.2,1.2);
        if(proximo!=null && painel.isEmpty() && mundo.getDialogo().isEmpty())
            etiqueta(interfaceLegada,(usandoControle?"A — ":"E — ")+proximo.nome(),480,mundo.naCasaLia()?489:515);
        g.dispose();g=interfaceLegada;
        if(mundo.isIntroducao())introducao(g);
        else if(!mundo.getHeroi().personagemVivo())telaFinal(g,false);
        else if(mundo.isVitoria())telaFinal(g,true);
        else if(MenuCasaLia.aberto(mundo))menuCasa.desenhar(g,mundo,usandoControle);
        else if(!mundo.getDialogo().isEmpty())dialogo(g);
        else if(!painel.isEmpty())sobreposicao(g);
        double fade=mundo.opacidadeResidencia();
        if(fade>0){g.setColor(new Color(5,8,13,(int)(255*fade)));g.fillRect(-60,0,1080,600);}
        g.dispose();
        milissegundosPintura=(System.nanoTime()-inicioPintura)/1e6;
        pinturas++;double janela=(System.nanoTime()-amostraFps)/1e9;
        if(janela>=1){pinturasPorSegundo=pinturas/janela;pinturas=0;amostraFps=System.nanoTime();}
    }
    private void corte(Graphics2D g,CorpoPlataforma corpo){
        double t=Math.max(0,Math.min(1,(mundo.getAtaqueTempo()-.1)/.22));
        int raio=mundo.isAtaqueEspecial()?145:84;
        int px=(int)corpo.centroX(),py=(int)corpo.y+25;
        int angulo=mundo.getDirecao()>0?-70:110;
        int extensao=mundo.getCombo()==2?-115:115;
        if(mundo.getCombo()==2)angulo+=115;
        if(mundo.isAtaqueEspecial()){angulo=(int)(t*300);extensao=255;}
        Graphics2D efeito=(Graphics2D)g.create();
        for(int camada=3;camada>=0;camada--){
            efeito.setStroke(new BasicStroke(3+camada*5,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            efeito.setColor(camada==0?new Color(223,251,255,220):new Color(64,184,245,40));
            efeito.drawArc(px-raio,py-raio,raio*2,raio*2,angulo+(int)(t*25),extensao);
        }
        efeito.dispose();
    }
    private void pontos(Graphics2D g){
        for(RegiaoEldoria.Ponto p:mundo.getMapa().pontos()){
            if(p.tipo().equals("interior"))continue;
            if(p.tipo().equals("selo")&&!mundo.getFatos().contains("grom"))continue;
            int x=(int)p.x(),y=(int)p.y();boolean feito=mundo.getFatos().contains(p.id());
            if(p.tipo().equals("npc")||p.tipo().equals("loja")){
                if(p.id().equals("irmao")&&mundo.getFatos().contains("tomas"))continue;
                Color roupa=p.id().equals("ferreiro")?new Color(112,122,130):p.id().equals("mercador")?new Color(157,124,73):new Color(145,107,125);
                ArteEcos.pessoa(g,x,y,1,tempo,false,p.id().equals("lia"),false,-2,roupa,false);
                etiqueta(g,p.nome(),x,y-85);
            }else if(p.tipo().equals("descanso")){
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
        texto(g,"ENTER ou clique para continuar   "+(introducao+1)+" / "+INTRO.length,92,475,14,OURO);
    }
    private void dialogo(Graphics2D g){
        g.setColor(new Color(5,12,23,235));g.fillRoundRect(66,286,828,268,14,14);
        paragrafo(g,mundo.getMensagem(),90,322,775,18,TEXTO);
        int y=411;for(String opcao:mundo.opcoesDialogo()){g.setColor(new Color(46,66,81));g.fillRoundRect(88,y-22,780,30,6,6);texto(g,opcao,102,y,14,OURO);y+=37;}
    }
    private void sobreposicao(Graphics2D g){
        g.setColor(new Color(4,11,22,230));g.fillRect(0,0,960,600);
        texto(g,painel.toUpperCase(Locale.ROOT),76,118,29,OURO);texto(g,"ESC fecha  /  I inventario  /  O missoes  /  M mapa",76,148,12,TEXTO);
        if(painel.equals("pausa")){
            String[] opcoes={"1 Continuar","2 Salvar agora","3 Dificuldade: "+(mundo.isDificil()?"Dificil":"Normal"),"4 Audio: "+(AudioEcos.isAtivo()?"ligado":"desligado"),"5 Salvar e voltar ao menu"};
            for(int i=0;i<opcoes.length;i++){g.setColor(new Color(36,57,74));g.fillRoundRect(170,226+i*42,620,34,7,7);texto(g,opcoes[i],192,250+i*42,16,TEXTO);}
            texto(g,"V efeitos ambientais: "+(efeitosAmbiente?"ligados":"desligados"),76,457,12,TEXTO);
            texto(g,"Z volume efeitos: "+Math.round(AudioEcos.getVolumeEfeitos()*100)+"%   X volume musica: "+Math.round(AudioEcos.getVolumeMusica()*100)+"%",76,480,13,OURO);
            texto(g,"F11 tela cheia  |  Normal: avisos maiores. Dificil: maior agressividade.",76,503,13,OURO);
            texto(g,"A/D mover  ESPACO pular  J atacar  K especial  L defender  SHIFT esquiva",76,535,12,TEXTO);
            texto(g,"E interagir  H pocao  R meditar  U gelo  I inventario  O missoes  M mapa",76,560,12,TEXTO);
        }else if(painel.equals("diario")){
            int y=202;for(String linha:mundo.diario()){texto(g,linha,76,y,15,TEXTO);y+=43;}
            paragrafo(g,"Siga pela floresta ate as ruinas. O caminho para o santuario de Grom esta aberto. A caverna guarda uma memoria opcional.",76,492,800,15,OURO);
        }else if(painel.equals("inventario")){
            java.util.List<Item> itens=mundo.getBolsa().listarItens();int inicio=Math.max(0,selecionado-7);
            for(int i=inicio;i<Math.min(itens.size(),inicio+8);i++){
                int y=195+(i-inicio)*35;Item item=itens.get(i);g.setColor(i==selecionado?new Color(65,89,101):new Color(25,43,58));g.fillRoundRect(75,y,810,30,5,5);
                String rotulo;
                if(item instanceof Arma arma)rotulo="[ARMA] "+item.getNome()+"  +"+arma.getBonusAtaque()+" ataque"+(item==mundo.getBolsa().getArmaEquipada()?"  EQUIPADA":"");
                else if(item instanceof Pocao pocao)rotulo="[POÇÃO] "+item.getNome()+"  +"+pocao.getQuantidadeCura()+" vida";
                else if(item instanceof Alimento)rotulo="[ALIMENTO] "+item.getNome()+"  "+item.getDescricao();
                else rotulo="[INGREDIENTE] "+item.getNome();
                texto(g,rotulo,88,y+21,13,TEXTO);
            }
            texto(g,"SETAS selecionam / ENTER ou clique usa ou equipa. Ataque total: "+mundo.getBolsa().getAtaqueTotal(),76,515,13,OURO);
            texto(g,"Moedas: "+mundo.getMoedas()+"   Armas nao acumulam bonus ao reequipar.",76,543,13,TEXTO);
        }else{
            String[] nomes={"ELDORIA","FLORESTA","CAVERNA","RUINAS","GROM"};int[][] pos={{90,270},{330,270},{330,405},{590,270},{790,270}};
            g.setColor(new Color(106,137,140));g.setStroke(new BasicStroke(3));g.drawLine(140,290,835,290);g.drawLine(380,290,380,425);
            for(int i=0;i<5;i++){int px=pos[i][0],py=pos[i][1];g.setColor(i==(mundo.naCasaLia()?0:mundo.getMapa().id())?new Color(85,138,133):new Color(38,61,77));g.fillRoundRect(px,py,120,45,8,8);texto(g,nomes[i],px+10,py+27,13,TEXTO);}
            texto(g,"Exploracao da trilha: "+(int)(mundo.getCorpo().x/mundo.getMapa().largura()*100)+"%  |  E nas placas muda de area",76,495,13,OURO);
            texto(g,"Rotas fisicas conectadas. A caverna e as plataformas escondem recompensas.",76,527,13,TEXTO);
        }
    }
    private void telaFinal(Graphics2D g,boolean venceu){
        g.setColor(new Color(5,10,20,225));g.fillRect(0,0,960,600);
        texto(g,venceu?"O PRIMEIRO SELO":"O VEU CHAMA",90,178,39,venceu?OURO:new Color(227,133,143));
        paragrafo(g,mundo.getMensagem(),92,242,760,20,TEXTO);
        if(venceu){texto(g,"Fim do Capitulo I: Eldoria e as Raizes",92,397,19,OURO);texto(g,"A campanha dos outros doze guardioes ainda esta em desenvolvimento.",92,431,15,TEXTO);}
        texto(g,venceu?"ENTER ou clique: menu principal":"ENTER ou clique: retornar ao ultimo descanso",92,509,16,OURO);
    }
    private static String abreviar(String s,int max){return s.length()>max?s.substring(0,max-3)+"...":s;}
    private static void barra(Graphics2D g,int x,int y,int w,int h,double valor,Color cor){g.setColor(new Color(14,22,32));g.fillRect(x,y,w,h);g.setColor(cor);g.fillRect(x,y,(int)(w*Math.max(0,Math.min(1,valor))),h);}
    private static void texto(Graphics2D g,String s,int x,int y,int tamanho,Color cor){g.setFont(new Font("SansSerif",Font.BOLD,tamanho));g.setColor(new Color(0,0,0,120));g.drawString(s,x+1,y+1);g.setColor(cor);g.drawString(s,x,y);}
    private static void etiqueta(Graphics2D g,String s,int x,int y){g.setFont(new Font("SansSerif",Font.BOLD,12));int w=g.getFontMetrics().stringWidth(s);g.setColor(new Color(7,16,28,220));g.fillRoundRect(x-w/2-11,y-18,w+22,26,7,7);texto(g,s,x-w/2,y,12,OURO);}
    private static void paragrafo(Graphics2D g,String s,int x,int y,int largura,int tamanho,Color cor){g.setFont(new Font("SansSerif",Font.BOLD,tamanho));String linha="";for(String palavra:s.split(" ")){if(g.getFontMetrics().stringWidth(linha+palavra)>largura){texto(g,linha,x,y,tamanho,cor);y+=tamanho+9;linha="";}linha+=palavra+" ";}texto(g,linha,x,y,tamanho,cor);}
}
