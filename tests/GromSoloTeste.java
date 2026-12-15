import controller.*;
import view.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;

/** Regressao de contato da etapa 1, ampliada para o rig e o salto intencional da etapa 7. */
public final class GromSoloTeste {
    static int amostras;static double erroMaximo;
    static void contato(MundoAcao.Inimigo i,double zoom){
        BufferedImage img=new BufferedImage(640,580,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=img.createGraphics();g.translate(320,500.37);g.scale(zoom,zoom);
        g.translate(-i.corpo.centroX(),-i.corpo.base());ArteGrom.desenharSprite(g,i);g.dispose();
        int fundo=-1;for(int y=0;y<img.getHeight();y++)for(int x=0;x<img.getWidth();x++)if((img.getRGB(x,y)>>>24)>64)fundo=y;
        double erro=Math.abs(fundo+1-500.37)/zoom;
        if(erro>2.5)throw new AssertionError("Raizes sem sombra: "+i.grom.ataque()+" / "+i.grom.estado()+" erro "+erro);
        erroMaximo=Math.max(erroMaximo,erro);amostras++;
    }
    public static void main(String[]args)throws Exception{
        var saida=System.out;
        try(var silencio=new java.io.PrintStream(java.io.OutputStream.nullOutputStream())){
            System.setOut(silencio);
            for(boolean mago:new boolean[]{false,true}){
                MundoAcao m=GromCombateTeste.arena(mago,true);CombateGrom b=GromCombateTeste.boss(m);
                b.pularApresentacao();b.depurarFase(3);GromCombateTeste.simular(m,2.3,true);
                for(var a:CombateGrom.Ataque.values()){
                    b.depurarAtaque(a);
                    for(int n=0;n<(a.preparar+a.executar+a.recuperar+a.expor)*120;n++){
                        GromCombateTeste.passo(m,true);
                        if(n%75==0&&b.inimigo.corpo.noChao)for(int dir:new int[]{-1,1})for(double z:new double[]{1,.86,.58}){
                            b.inimigo.direcao=dir;contato(b.inimigo,z);
                        }
                    }
                }
                for(double x:new double[]{170,700,1210}){
                    b.inimigo.corpo.posicionar(x,340);GromCombateTeste.passo(m,true);contato(b.inimigo,.72);
                }
            }
        }finally{System.setOut(saida);}
        System.out.printf(Locale.ROOT,"OK: %d amostras sem sombra, duas classes, 11 ataques, espelhos/zoom; erro maximo %.3f unidades.%n",amostras,erroMaximo);
    }
}
