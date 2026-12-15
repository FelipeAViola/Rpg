import controller.*;
import view.*;
import javax.swing.*;
import java.util.Properties;

/** Entrada separada para ensaiar Grom; instancia nova, sem leitura/escrita de save. */
public final class GromLaboratorio {
    public static void main(String[] args){
        boolean mago=args.length>0&&args[0].equalsIgnoreCase("mago");
        System.setProperty("ecos.debug.grom","true");
        SwingUtilities.invokeLater(()->{
            try{
                TelaPrincipal tela=new TelaPrincipal();
                tela.getJogo().iniciarJornada(mago?GerenciadorJogo.Classe.MAGO:GerenciadorJogo.Classe.GUERREIRO,"Laboratorio Grom");
                Properties p=tela.getJogo().getMundoAcao().dadosSave();p.setProperty("mapa","4");p.setProperty("x","700");p.setProperty("y","446");p.setProperty("xp","80");
                MundoAcao m=MundoAcao.carregar(tela.getJogo(),p);m.habilitarLaboratorioGrom();m.getInimigos().get(0).grom.reiniciar();
                tela.continuarAventura();tela.setVisible(true);
            }catch(Exception e){throw new IllegalStateException("Nao foi possivel abrir o laboratorio",e);}
        });
    }
}
