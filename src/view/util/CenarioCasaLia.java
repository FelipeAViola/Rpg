package view.util;

import controller.MundoAcao;
import model.RegiaoEldoria;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Arte de fundo, luz da lareira. */
public final class CenarioCasaLia {
    private static final int TOPO = 240, LARGURA = RegiaoEldoria.LARGURA_CASA_LIA;
    private static final String INTERIOR = "casa-lia/interior.png";
    private static final String FACHADA = "casa-lia/fachada.png";

    private CenarioCasaLia() { }

    public static void preparar() {
        AssetManager.get(INTERIOR);
        AssetManager.get(FACHADA);
    }

    public static void fachada(Graphics2D g, int porta) {
        g.drawImage(AssetManager.get(FACHADA),porta-168,242,null);
    }

    public static void fundo(Graphics2D g) {
        g.setPaint(new RadialGradientPaint(480,350,470,new float[]{0,.65f,1},
                new Color[]{new Color(42,33,30),new Color(19,23,28),new Color(8,13,20)}));
        g.fillRect(0,0,960,620);
    }

    public static void sala(Graphics2D g, MundoAcao mundo, double tempo, boolean efeitos) {
        g.setColor(new Color(4,7,10,175));
        var interior=AssetManager.get(INTERIOR);
        g.fillRoundRect(-10,TOPO-8,LARGURA+20,interior.getHeight()+20,7,7);
        g.drawImage(interior,0,TOPO,null);
        if (!efeitos) return;
        var acao=mundo.getAcaoResidencia();
        boolean cozinhando=acao==MundoAcao.AcaoResidencia.COZINHAR || acao==MundoAcao.AcaoResidencia.PREPARAR_E_COMER;
        luz(g,482,463,cozinhando?61:42,19+(int)(5*Math.sin(tempo*11)));
        luz(g,127,426,30,14+(int)(4*Math.sin(tempo*9)));
        fogo(g,tempo,cozinhando);
    }

    private static void luz(Graphics2D g,int x,int y,int raio,int alpha) {
        g.setPaint(new RadialGradientPaint(x,y,raio,new float[]{0,1},
                new Color[]{new Color(255,172,77,alpha),new Color(255,172,77,0)}));
        g.fillOval(x-raio,y-raio,raio*2,raio*2);
    }

    private static void fogo(Graphics2D g,double tempo,boolean cozinhando) {
        for (int i=0;i<3;i++) {
            int x=476+i*6;
            double pulso=Math.sin(tempo*(8+i*2)+i*4);
            double altura=5+i*2+pulso*2+(cozinhando?4:0);
            Path2D chama=new Path2D.Double();
            chama.moveTo(x-2,464);chama.quadTo(x-5,460,x+pulso*2,464-altura);
            chama.quadTo(x+5,459,x+2,464);chama.closePath();
            g.setColor(new Color(255,193+i*14,92,104));g.fill(chama);
        }
        for (int i=0;i<5;i++) {
            double t=(tempo*(cozinhando?.95:.67)+i*.217)%1;
            double x=482+Math.sin(i*5+tempo*3)*5+t*9;
            g.setColor(new Color(255,191,91,(int)((1-t)*185)));
            g.fill(new Ellipse2D.Double(x,463-t*(cozinhando?34:18),2,2+t));
        }
        if (cozinhando) for (int i=0;i<5;i++) {
            double t=(tempo*.8+i*.207)%1;
            double x=481+Math.sin(t*5+i)*6;
            g.setColor(new Color(224,207,183,(int)(Math.sin(t*Math.PI)*56)));
            g.fill(new Ellipse2D.Double(x,429-t*30,3+t*10,4+t*8));
        }
    }

}
