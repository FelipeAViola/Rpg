package model;

import java.awt.geom.*;

/** Esqueleto em unidades do mundo. Desenho e colisao compartilham estas articulacoes. */
public final class PoseGrom {
    public static final double ESCALA=1.18;
    public double troncoX,troncoY,troncoAngulo,cabecaAngulo,galhos,raizes,nucleo;
    public double passada;
    public boolean deslocando;
    public final Point2D.Double[] ombro={new Point2D.Double(),new Point2D.Double()};
    public final Point2D.Double[] cotovelo={new Point2D.Double(),new Point2D.Double()};
    public final Point2D.Double[] mao={new Point2D.Double(),new Point2D.Double()};
    public void braco(int lado,double sx,double sy,double hx,double hy) {
        ombro[lado].setLocation(sx,sy);mao[lado].setLocation(hx,hy);
        double dx=hx-sx,dy=hy-sy,d=Math.max(.001,Math.hypot(dx,dy));
        double a=76,b=102,dist=Math.min(a+b-.01,d);
        double along=(a*a-b*b+dist*dist)/(2*dist),perp=Math.sqrt(Math.max(0,a*a-along*along));
        double sinal=lado==0?1:-1;
        cotovelo[lado].setLocation(sx+dx/d*along-dy/d*perp*sinal,sy+dy/d*along+dx/d*perp*sinal);
    }
    public Point2D.Double mundo(Point2D p,CorpoPlataforma corpo,double direcao) {
        return new Point2D.Double(corpo.centroX()+p.getX()*direcao*ESCALA,corpo.base()+p.getY()*ESCALA);
    }
}
