import view.TelaPrincipal;
import javax.swing.*;
import java.awt.*;

/** Confere a tela de criacao antes de iniciar a aventura. */
public class NovoJogoTeste {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TelaPrincipal tela = new TelaPrincipal();
            tela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            try {
                tela.setVisible(true);
                tela.novaAventura(false);
                tela.validate();
                conferir(tela.getContentPane());
                iniciar(tela.getContentPane());
                if (tela.getJogo().getMundoAcao() == null) {
                    throw new AssertionError("Aventura nao iniciou");
                }
            } finally {
                tela.dispose();
            }
        });
        System.out.println("OK: tela de criacao visivel com tamanho adequado.");
    }

    private static void conferir(Container raiz) {
        for (Component componente : raiz.getComponents()) {
            if (componente instanceof view.PainelCriacao) {
                System.out.println("Criacao: " + componente.getSize()
                        + "; preferido: " + componente.getPreferredSize());
                if (!componente.isShowing() || componente.getWidth() < 960
                        || componente.getHeight() < 600) {
                    throw new AssertionError("Tela de criacao sem espaco para os controles");
                }
            }
            if (componente instanceof Container) conferir((Container) componente);
        }
    }

    private static void iniciar(Container raiz) {
        for (Component componente : raiz.getComponents()) {
            if (componente instanceof JTextField) {
                ((JTextField) componente).postActionEvent();
                return;
            }
            if (componente instanceof Container) iniciar((Container) componente);
        }
    }
}
