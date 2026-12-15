package view.util;

import model.CorpoPlataforma.Bloco;
import model.RegiaoEldoria.Mapa;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Luz direta em Java2D. Luzes fixas armazenam a máscara calculada com raios 2D. */
public final class LuzEcos {
    public enum Tom {
        FOGO(255,173,90), GELO(116,230,255), ARCANO(136,158,255), VEU(200,109,252), RAIZES(173,223,92);
        private final BufferedImage halo;
        Tom(int r,int g,int b) {
            halo=new BufferedImage(96,96,BufferedImage.TYPE_INT_ARGB_PRE);
            for(int y=0;y<96;y++)for(int x=0;x<96;x++){
                double distancia=Math.hypot(x-47.5,y-47.5)/48;
                double queda=Math.max(0,1-distancia);
                halo.setRGB(x,y,((int)(160*queda*queda)<<24)|(r<<16)|(g<<8)|b);
            }
        }
    }
    private record Fonte(int mapa,Tom tom,int x,int y,int raio) { }
    private static final Map<Fonte,BufferedImage> FIXAS=new HashMap<>();
    private static final int RAIOS=96;
    private LuzEcos() { }

    public static void halo(Graphics2D g,Tom tom,double x,double y,int raio,float intensidade){
        desenhar(g,tom.halo,(int)x-raio,(int)y-raio,raio*2,raio*2,intensidade);
    }

    public static void luzFixa(Graphics2D g,Mapa mapa,Tom tom,int x,int y,int raio,float intensidade){
        Fonte fonte=new Fonte(mapa.id(),tom,x,y,raio);
        BufferedImage pronta=FIXAS.computeIfAbsent(fonte,f->sombra(mapa,f));
        desenhar(g,pronta,x-raio,y-raio,raio*2,raio*2,intensidade);
    }

    private static BufferedImage sombra(Mapa mapa,Fonte f){
        Path2D.Double poligono=new Path2D.Double();
        for(int i=0;i<RAIOS;i++){
            double angulo=i*(Math.PI*2/RAIOS)+.0001;
            double dx=Math.cos(angulo),dy=Math.sin(angulo),distancia=f.raio;
            for(Bloco bloco:mapa.blocos()){
                double x1=(bloco.x()-f.x)/dx,x2=(bloco.x()+bloco.largura()-f.x)/dx;
                double y1=(bloco.y()-f.y)/dy,y2=(bloco.y()+bloco.altura()-f.y)/dy;
                double entra=Math.max(Math.min(x1,x2),Math.min(y1,y2));
                double sai=Math.min(Math.max(x1,x2),Math.max(y1,y2));
                if(entra>=0&&entra<=sai)distancia=Math.min(distancia,entra+3);
            }
            double x=f.raio+dx*distancia,y=f.raio+dy*distancia;
            if(i==0)poligono.moveTo(x,y);else poligono.lineTo(x,y);
        }
        poligono.closePath();
        int tamanho=f.raio*2;
        BufferedImage imagem=new BufferedImage(tamanho,tamanho,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=imagem.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.clip(poligono);
        g.drawImage(f.tom.halo,0,0,tamanho,tamanho,null);
        g.dispose();
        return imagem;
    }

    private static void desenhar(Graphics2D g,BufferedImage imagem,int x,int y,int w,int h,float intensidade){
        if(intensidade<=0)return;
        Composite anterior=g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1,intensidade)));
        g.drawImage(imagem,x,y,w,h,null);
        g.setComposite(anterior);
    }
}
