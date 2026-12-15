package view.util;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Texturas dos poderes, recortadas por alpha e preparadas uma unica vez. */
public final class AtlasGromEfeitos {
    private AtlasGromEfeitos() { }
    private static final class Cache {
        static final BufferedImage[] IMAGENS=carregar();
        static final BufferedImage ESPORO=IMAGENS[4].getSubimage(0,0,IMAGENS[4].getWidth(),IMAGENS[4].getHeight()/2);
        static BufferedImage[] carregar(){
            BufferedImage atlas=AssetManager.get("grom/poderes.png");BufferedImage[] imagens=new BufferedImage[8];
            for(int n=0;n<8;n++){
                int x0=n%4*atlas.getWidth()/4,x1=(n%4+1)*atlas.getWidth()/4,y0=n/4*atlas.getHeight()/2,y1=(n/4+1)*atlas.getHeight()/2;
                int minX=x1,minY=y1,maxX=-1,maxY=-1;
                for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++)if((atlas.getRGB(x,y)>>>24)>=64){minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);}
                if(maxX<0)throw new IllegalStateException("Grom: textura de poder vazia "+n);
                double escala=Math.min(1,256.0/Math.max(maxX-minX+1,maxY-minY+1));
                BufferedImage b=new BufferedImage(Math.max(1,(int)Math.ceil((maxX-minX+1)*escala)),Math.max(1,(int)Math.ceil((maxY-minY+1)*escala)),BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(atlas,0,0,b.getWidth(),b.getHeight(),minX,minY,maxX+1,maxY+1,null);g.dispose();imagens[n]=b;
            }return imagens;
        }
    }
    public static void desenhar(Graphics2D g,int n,double x,double base,double largura,double altura){
        g.drawImage(Cache.IMAGENS[n],(int)Math.round(x-largura/2),(int)Math.round(base-altura),Math.max(1,(int)Math.round(largura)),Math.max(1,(int)Math.round(altura)),null);
    }
    public static void esporo(Graphics2D g){g.drawImage(Cache.ESPORO,-10,-8,20,16,null);}
    public static void preparar(){if(Cache.IMAGENS.length!=8)throw new IllegalStateException("Atlas incompleto de Grom");}
}
