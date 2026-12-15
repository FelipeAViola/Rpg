package view;

import controller.MundoAcao;
import persistence.GerenciadorSave;
import view.util.ArteEcos;
import view.util.AudioEcos;
import view.util.AssetManager;
import view.util.CenarioRaizes;
import view.util.Viewport;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import model.RegiaoEldoria;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.Files;
import static view.util.ControleXInput.*;

/** Entrada do modo de acao, com acesso explicito ao projeto classico preservado. */
public final class PainelInicioEcos extends JPanel {
    private final TelaPrincipal tela;
    private int selecionado;
    private boolean dificil;
    private String aviso="Três selos jogáveis. No controle, use o direcional e A.";
    public PainelInicioEcos(TelaPrincipal tela){
        this.tela=tela;setFocusable(true);
        ligar("UP",()->{selecionado=(selecionado+5)%6;repaint();});
        ligar("DOWN",()->{selecionado=(selecionado+1)%6;repaint();});
        ligar("ENTER",()->ativar(selecionado));
        addMouseMotionListener(new MouseMotionAdapter(){public void mouseMoved(MouseEvent e){Point2D p=pontoMouse(e);if(p.getX()>83&&p.getX()<515&&p.getY()>=255&&p.getY()<537){selecionado=(int)(p.getY()-255)/47;repaint();}}});
        addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){Point2D p=pontoMouse(e);if(p.getX()>83&&p.getX()<515&&p.getY()>=255&&p.getY()<537)ativar((int)(p.getY()-255)/47);}});
    }
    private Point2D pontoMouse(MouseEvent e){Point2D p=Viewport.ajustar(getWidth(),getHeight()).converter(e.getX(),e.getY());return new Point2D.Double((p.getX()-64)/1.2,p.getY()/1.2);}
    private void ligar(String tecla,Runnable acao){getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(tecla),tecla);getActionMap().put(tecla,new AbstractAction(){public void actionPerformed(ActionEvent e){acao.run();}});}
    public void aoExibir(){AudioEcos.atualizarAmbiente("vila",false);requestFocusInWindow();repaint();}
    void controle(int pressionados){
        if((pressionados&CIMA_MENU)!=0)selecionado=(selecionado+5)%6;
        if((pressionados&BAIXO)!=0)selecionado=(selecionado+1)%6;
        if((pressionados&A)!=0)ativar(selecionado);
        if(pressionados!=0)repaint();
    }
    private void ativar(int opcao){
        AudioEcos.tocar("menu");
        switch(opcao){
            case 0->tela.novaAventura(dificil);
            case 1->{try{MundoAcao.carregar(tela.getJogo(),GerenciadorSave.ler(GerenciadorSave.caminhoPadrao()));tela.continuarAventura();}catch(IOException e){aviso=e.getMessage()+" O arquivo de backup tem extensao .bak.";}}
            case 2->dificil=!dificil;
            case 3->AudioEcos.setAtivo(!AudioEcos.isAtivo());
            case 4->tela.abrirClassico();
            case 5->tela.dispose();
            default->{ }
        }
        repaint();
    }
    @Override protected void paintComponent(Graphics original){
        super.paintComponent(original);Graphics2D g=(Graphics2D)original.create();
        g.setColor(Color.BLACK);g.fillRect(0,0,getWidth(),getHeight());
        Viewport v=Viewport.ajustar(getWidth(),getHeight());g.translate(v.x(),v.y());g.scale(v.escala(),v.escala());g.clipRect(0,0,1280,720);
        Graphics2D fundo=(Graphics2D)g.create();fundo.scale(4.0/3,4.0/3);fundo.translate(0,-40);CenarioRaizes.fundo(fundo,RegiaoEldoria.criar(1),0,1);fundo.dispose();
        g.setPaint(new GradientPaint(0,0,new Color(4,11,23,215),1280,0,new Color(4,11,23,50)));g.fillRect(0,0,1280,720);
        g.translate(64,0);g.scale(1.2,1.2);
        g.setFont(new Font("Serif",Font.BOLD,57));g.setColor(new Color(240,220,174));g.drawString("ECOS DO VEU",82,137);
        g.setFont(new Font("SansSerif",Font.BOLD,15));g.setColor(new Color(178,204,204));g.drawString("A GUERRA DOS TREZE SELOS",86,175);
        String[] opcoes={"NOVA JORNADA","CONTINUAR"+(Files.isRegularFile(GerenciadorSave.caminhoPadrao())?"":"  /  sem save"),"DIFICULDADE: "+(dificil?"DIFICIL":"NORMAL"),"AUDIO: "+(AudioEcos.isAtivo()?"LIGADO":"DESLIGADO"),"MODO CLASSICO / PROJETO ORIGINAL","SAIR"};
        for(int i=0;i<opcoes.length;i++){
            g.setColor(i==selecionado?new Color(58,88,100,230):new Color(15,29,46,220));g.fillRoundRect(83,255+i*47,432,40,7,7);
            g.setColor(i==selecionado?new Color(240,220,174):new Color(183,205,210));g.setFont(new Font("SansSerif",Font.BOLD,14));g.drawString(opcoes[i],103,281+i*47);
        }
        BufferedImage atlas=AssetManager.get("ecos-v2/guerreiro-atlas.png");
        int aw=atlas.getWidth()/8,ah=atlas.getHeight()/4;
        g.drawImage(atlas,615,310,825,520,0,0,aw,ah,null);
        g.setColor(new Color(140,183,180));g.setFont(new Font("SansSerif",Font.PLAIN,12));g.drawString(aviso.length()>125?aviso.substring(0,122)+"...":aviso,83,576);g.dispose();
    }
}
