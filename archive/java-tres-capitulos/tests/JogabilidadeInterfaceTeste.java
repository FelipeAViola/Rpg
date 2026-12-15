import controller.*;
import view.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;

/** Entrada pelas ações Swing, independente da injeção de teclas do sistema operacional. */
public final class JogabilidadeInterfaceTeste {
    private static void tecla(PainelAventura p,String nome,boolean pressionada){
        p.getActionMap().get((pressionada?"pressed ":"released ")+nome).actionPerformed(
                new ActionEvent(p,ActionEvent.ACTION_PERFORMED,nome));
    }
    private static void simular(MundoAcao m,double segundos){
        for(int i=0;i<(int)Math.round(segundos*120);i++)m.atualizar(1.0/120);
    }
    private static void verificar(boolean ok,String mensagem){
        if(!ok)throw new AssertionError(mensagem);
    }
    public static void main(String[] args)throws Exception{
        Path capturas=Path.of("out/validacao-jogabilidade");
        Files.createDirectories(capturas);
        SwingUtilities.invokeAndWait(()->{
            TelaPrincipal tela=new TelaPrincipal();
            try{
                tela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                tela.getJogo().iniciarJornada(GerenciadorJogo.Classe.GUERREIRO,"Teste de entrada");
                MundoAcao m=tela.getJogo().getMundoAcao();
                m.finalizarIntroducao();
                tela.continuarAventura();tela.setVisible(true);
                PainelAventura p=null;
                for(Component c:((JPanel)tela.getContentPane()).getComponents())
                    if(c instanceof PainelAventura aventura)p=aventura;
                if(p==null)throw new AssertionError("Painel de ação ausente");
                tecla(p,"J",true);simular(m,.35);
                tecla(p,"J",true);simular(m,.25);
                verificar(m.getCombo()==1,"Segurar J não completa a sequência");
                tecla(p,"J",false);
                tecla(p,"F",true);simular(m,.18);
                verificar(m.isAtaqueForte()&&!m.isAtaqueAtivo(),"F inicia preparação do forte");
                var animacao=PainelAventura.class.getDeclaredField("animador");
                animacao.setAccessible(true);
                ((view.util.AnimadorPersonagem)animacao.get(p)).atualizar(m,.016);
                BufferedImage quadro=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);
                Graphics2D g=quadro.createGraphics();p.paint(g);g.dispose();
                ImageIO.write(quadro,"png",capturas.resolve("forte-preparacao.png").toFile());
                tecla(p,"F",false);simular(m,.8);
                tecla(p,"D",true);simular(m,.2);
                verificar(m.getCorpo().vx>0,"D movimenta pelo mapa de ações");
                WindowEvent perdaFoco=new WindowEvent(tela,WindowEvent.WINDOW_LOST_FOCUS);
                for(WindowFocusListener listener:tela.getWindowFocusListeners())listener.windowLostFocus(perdaFoco);
                verificar(!m.getComandos().direita&&m.getCorpo().vx==0,"Perda de foco limpa direção imediatamente");
                tecla(p,"ESCAPE",true);tecla(p,"ESCAPE",false);
                tecla(p,"D",true);
                verificar(!m.getComandos().direita,"Repetição de tecla segurada após pausa é bloqueada");
                tecla(p,"D",false);tecla(p,"D",true);
                verificar(m.getComandos().direita,"Novo pressionamento após soltar responde");
                tecla(p,"D",false);
                KeyStroke shift=KeyStroke.getKeyStroke(KeyEvent.VK_SHIFT,InputEvent.SHIFT_DOWN_MASK,false);
                Object acaoShift=p.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(shift);
                verificar(acaoShift!=null,"Shift físico possui binding com seu modificador");
                p.getActionMap().get(acaoShift).actionPerformed(new ActionEvent(p,ActionEvent.ACTION_PERFORMED,"shift"));
                verificar(m.getComandos().esquiva,"Shift físico solicita dash");
                tecla(p,"SHIFT",false);
                verificar(p.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(
                        KeyStroke.getKeyStroke(KeyEvent.VK_D,InputEvent.SHIFT_DOWN_MASK,false))!=null,
                        "Movimento permanece disponível segurando Shift");
                System.out.println("OK: entrada Swing, tecla mantida, ataque forte, pausa e perda de foco.");
            }catch(Exception e){throw new RuntimeException(e);}
            finally{tela.dispose();}
        });
    }
}
