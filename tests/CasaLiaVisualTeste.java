import controller.GerenciadorJogo;
import controller.MundoAcao;
import model.Alimento;
import view.TelaPrincipal;
import view.util.AudioEcos;
import view.util.Viewport;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/** Percorre a janela real com Robot e captura a renderização de produção. */
public final class CasaLiaVisualTeste {
    private static TelaPrincipal tela;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        Path diretorio=Files.createTempDirectory("casa-lia-visual-");
        Path slot=diretorio.resolve("slot.properties");
        try {
            edt(()->{
                AudioEcos.setAtivo(false);
                tela=new TelaPrincipal();
                tela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                tela.setAlwaysOnTop(true);
                tela.setVisible(true);
                tela.toFront();
                return null;
            });
            robot=new Robot();
            robot.setAutoDelay(35);
            iniciar(GerenciadorJogo.Classe.GUERREIRO,slot);
            iniciar(GerenciadorJogo.Classe.MAGO,slot);
            System.out.println("OK: entrada, cama por teclado, despensa, receita por mouse e saída na janela com ambas as classes.");
        } finally {
            if (tela!=null) edt(()->{tela.dispose();return null;});
            Files.deleteIfExists(slot.resolveSibling("slot.properties.bak"));
            Files.deleteIfExists(slot);
            Files.deleteIfExists(diretorio);
        }
    }

    private static void iniciar(GerenciadorJogo.Classe classe, Path slot) throws Exception {
        boolean mago=classe==GerenciadorJogo.Classe.MAGO;
        MundoAcao mundo=edt(()->{
            var jogo=tela.getJogo();
            jogo.iniciarJornada(classe,mago?"Seren":"Aldric");
            var aventura=jogo.getMundoAcao();
            aventura.definirArquivoSave(slot);
            aventura.finalizarIntroducao();
            tela.continuarAventura();
            tela.toFront();
            tela.requestFocus();
            return aventura;
        });
        aguardar(tela::isFocused,"janela em foco");
        andarAte(mundo,271);
        if (!mago) foto("casa-lia-exterior");
        tecla(KeyEvent.VK_E);
        aguardar(()->mundo.naCasaLia()&&mundo.getAcaoResidencia()==null,"entrada");
        andarAte(mundo,192);
        if (!mago) foto("casa-lia-cama");
        edt(()->{mundo.getHeroi().receberDano(55);return null;});
        tecla(KeyEvent.VK_E);
        aguardar(()->mundo.getDialogo().equals("camaLia"),"menu da cama");
        tecla(KeyEvent.VK_RIGHT);
        tecla(KeyEvent.VK_ENTER);
        aguardar(()->mundo.getDialogo().isEmpty()&&mundo.getAcaoResidencia()==null,"voltar na cama");
        tecla(KeyEvent.VK_E);
        aguardar(()->mundo.getDialogo().equals("camaLia"),"reabrir cama");
        tecla(KeyEvent.VK_ENTER);
        aguardar(()->mundo.getAcaoResidencia()==MundoAcao.AcaoResidencia.DESCANSAR,"iniciar descanso");
        aguardar(()->mundo.poseCama()==2 && mundo.opacidadeResidencia()<.08,"pose na cama");
        foto(mago?"casa-lia-descanso-mago":"casa-lia-descanso");
        aguardar(()->mundo.getTempoResidencia()>2.02 && mundo.poseCama()==2,"despertar ainda deitado");
        aguardar(()->mundo.getAcaoResidencia()==null&&mundo.getHeroi().getVida()==mundo.getHeroi().getVidaTotal(),"recuperar vida");
        andarAte(mundo,395);
        tecla(KeyEvent.VK_E);
        aguardar(()->mundo.getFatos().contains("despensaLia"),"despensa");
        andarAte(mundo,482);
        if (mago) foto("casa-lia-cozinha");
        tecla(KeyEvent.VK_E);
        aguardar(()->mundo.getDialogo().equals("cozinhaLia"),"menu da cozinha");
        if (mago) foto("casa-lia-receitas");
        if (mago) {
            edt(()->{((model.Mago)mundo.getHeroi()).restaurarMana(35);return null;});
            tecla(KeyEvent.VK_DOWN);
            tecla(KeyEvent.VK_DOWN);
            tecla(KeyEvent.VK_RIGHT);
            tecla(KeyEvent.VK_ENTER);
            aguardar(()->mundo.getAcaoResidencia()==MundoAcao.AcaoResidencia.PREPARAR_E_COMER,"confirmar infusão por teclado");
            aguardar(()->mundo.getAcaoResidencia()==null&&((model.Mago)mundo.getHeroi()).getMana()==60,"consumo recupera mana");
        } else {
            clicar(64+303*1.2,430*1.2);
            aguardar(()->mundo.getAcaoResidencia()==MundoAcao.AcaoResidencia.COZINHAR,"guardar sopa por mouse");
            aguardar(()->mundo.getAcaoResidencia()==null&&mundo.getBolsa().listarItens().stream().anyMatch(Alimento.class::isInstance),"sopa na bolsa");
            edt(()->{mundo.getHeroi().receberDano(55);return null;});
            tecla(KeyEvent.VK_I);
            for (int i=0;i<8;i++) tecla(KeyEvent.VK_DOWN);
            clicar(64+350*1.2,(195+8*35-13)*1.2);
            aguardar(()->mundo.getAcaoResidencia()==MundoAcao.AcaoResidencia.COMER,"consumir sopa pelo inventário");
            aguardar(()->mundo.getAcaoResidencia()==null&&mundo.getBolsa().listarItens().stream().noneMatch(Alimento.class::isInstance),"consumo da sopa");
        }
        andarAte(mundo,55);
        tecla(KeyEvent.VK_E);
        aguardar(()->mundo.getMapa().id()==0&&mundo.getAcaoResidencia()==null,"saída da casa");
    }

    private static void andarAte(MundoAcao mundo,int alvo) throws Exception {
        boolean direita=edt(()->mundo.getCorpo().centroX()<alvo);
        int tecla=direita?KeyEvent.VK_D:KeyEvent.VK_A;
        robot.keyPress(tecla);
        try {
            aguardar(()->direita?mundo.getCorpo().centroX()>=alvo-16:mundo.getCorpo().centroX()<=alvo+16,
                    "andar até "+alvo);
        } finally { robot.keyRelease(tecla); }
        aguardar(()->Math.abs(mundo.getCorpo().vx)<1,"parar");
        Thread.sleep(150);
    }

    private static void foto(String nome) throws Exception {
        edt(()->{
            Container jogo=tela.getContentPane();
            BufferedImage imagem=new BufferedImage(jogo.getWidth(),jogo.getHeight(),BufferedImage.TYPE_INT_RGB);
            Graphics2D g=imagem.createGraphics();
            jogo.paint(g);g.dispose();
            Path capturas=Path.of("docs","capturas");
            Files.createDirectories(capturas);
            ImageIO.write(imagem,"png",capturas.resolve(nome+".png").toFile());
            return null;
        });
    }

    private static void clicar(double x,double y) throws Exception {
        Point p=edt(()->{
            Container janela=tela.getContentPane();
            Point origem=janela.getLocationOnScreen();
            Viewport viewport=Viewport.ajustar(janela.getWidth(),janela.getHeight());
            return new Point(origem.x+(int)(viewport.x()+x*viewport.escala()),
                    origem.y+(int)(viewport.y()+y*viewport.escala()));
        });
        robot.mouseMove(p.x,p.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
    }

    private static void tecla(int tecla) {
        robot.keyPress(tecla);robot.keyRelease(tecla);
    }

    private static void aguardar(Callable<Boolean> condicao,String mensagem) throws Exception {
        for (int i=0;i<200;i++) {
            if (edt(condicao)) return;
            Thread.sleep(25);
        }
        String estado=edt(()->{
            MundoAcao mundo=tela.getJogo().getMundoAcao();
            return "foco="+tela.isFocused()+", ação="+mundo.getAcaoResidencia()+", tempo="+mundo.getTempoResidencia()
                    +", diálogo="+mundo.getDialogo()+", x="+mundo.getCorpo().x+", vx="+mundo.getCorpo().vx
                    +", direita="+mundo.getComandos().direita+", vida="+mundo.getHeroi().getVida();
        });
        throw new AssertionError(mensagem+" ("+estado+")");
    }

    private static <T> T edt(Callable<T> tarefa) throws Exception {
        var execucao=new java.util.concurrent.FutureTask<>(tarefa);
        SwingUtilities.invokeAndWait(execucao);
        return execucao.get();
    }
}
