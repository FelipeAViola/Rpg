package view.util;

import controller.MundoAcao;
import java.awt.*;

/** Sprites do elenco ancorados na base da colisão, com poses por fase de combate. */
public final class ElencoEcos {
    private static final Color SOMBRA = new Color(4,9,15,115);
    private ElencoEcos() { }

    public static void monstro(Graphics2D original, MundoAcao.Inimigo i, double tempo) {
        int direcao=(int)i.direcao;
        double ritmo=Math.sin(tempo*(Math.abs(i.corpo.vx)>40?16:4)+i.origem);
        double inclinacao=ritmo*.035;
        if(i.estado==MundoAcao.EstadoIA.PREPARACAO)inclinacao=-.15-.07*Math.sin(i.tempo*14);
        if(i.estado==MundoAcao.EstadoIA.ATAQUE)inclinacao=.30;
        if(i.estado==MundoAcao.EstadoIA.ATORDOADO)inclinacao=-.23;
        if(i.estado==MundoAcao.EstadoIA.RECUPERACAO)inclinacao=Math.min(.23,Math.max(0,i.tempo-.40)*.45);
        if(i.investida>0)inclinacao=.28;
        else if(i.clarão>0)inclinacao=-.12;
        if(!i.vivo())inclinacao=-Math.min(1.5,i.morte*3.6);
        Graphics2D g=(Graphics2D)original.create();
        g.translate(i.corpo.centroX(),i.corpo.base());
        g.setColor(SOMBRA);
        int sombra=(int)i.corpo.largura;
        g.fillOval(-sombra/2,-5,sombra,10);
        if(i.tipo.equals("voador")&&i.vivo())g.translate(0,ritmo*4);
        g.scale(direcao,1);
        g.rotate(inclinacao);
        if(i.estado==MundoAcao.EstadoIA.ATAQUE&&!i.chefe()){
            g.setColor(new Color(255,192,132,180));
            g.setStroke(new BasicStroke(2));
            g.drawArc(-20,-(int)i.corpo.altura,104,(int)i.corpo.altura,300,110);
        }
        float opacidade=i.vivo()?1:(float)Math.max(0,1-i.morte);
        if(i.clarão>0&&i.vivo())g.translate(-i.clarão*24,0);
        sprite(g,i.tipo,opacidade);
        g.dispose();
    }

    public static void comerciante(Graphics2D original,String id,int x,int y,double tempo){
        Graphics2D g=(Graphics2D)original.create();
        g.translate(x,y);
        g.setColor(SOMBRA);g.fillOval(-23,-4,46,8);
        g.scale(-1,1+Math.sin(tempo*2+x)*.012);
        sprite(g,id,1);
        g.dispose();
    }

    private static void sprite(Graphics2D g,String id,float opacidade){
        var img=AssetManager.get("ecos-v4/"+id+".png");
        if(opacidade<1)g.setComposite(AlphaComposite.SrcOver.derive(opacidade));
        int w=img.getWidth()/2,h=img.getHeight()/2;
        g.drawImage(img,-w/2,-h,w,h,null);
    }
}
