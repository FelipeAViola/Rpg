package view.util;

import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;

/** Recortes do quadro original, articulados em coordenadas da imagem de referência de 320 px. */
final class PoseCama {
    private record Parte(BufferedImage imagem,int x,int y,int pivoX,int pivoY) {
        void desenhar(Graphics2D origem,double px,double py,double angulo) {
            Graphics2D g=(Graphics2D)origem.create();
            g.translate(px,py);
            g.rotate(angulo);
            g.drawImage(imagem,x-pivoX,y-pivoY,null);
            g.dispose();
        }
    }

    private final Parte cabeça, tronco, braço, coxa, perna;
    private final int quadril, cintura, ombro, joelho;
    private final double escala, peX, peY;

    PoseCama(BufferedImage original,boolean mago,double escala,int ancoraX,int ancoraY) {
        BufferedImage referência=new BufferedImage(320,320,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=referência.createGraphics();
        AssetManager.preparar(g);
        g.drawImage(original,0,0,320,320,null);
        g.dispose();
        this.escala=escala*original.getWidth()/320;
        peX=ancoraX*320.0/original.getWidth();
        peY=ancoraY*320.0/original.getHeight();
        quadril=mago?173:163;
        cintura=171;
        ombro=mago?148:139;
        joelho=mago?190:181;
        cabeça=mago?parte(referência,177,57,143,12,188,10,198,38,184,58,161,63,143,48)
                :parte(referência,166,63,143,19,183,13,199,32,188,60,174,69,143,59);
        tronco=mago?parte(referência,quadril,cintura,124,58,151,48,178,54,194,77,204,144,199,181,153,195,104,171,114,95)
                :parte(referência,quadril,cintura,105,74,142,55,173,60,199,73,210,150,201,177,178,192,133,181,102,153);
        braço=mago?parte(referência,ombro,88,126,74,153,71,168,98,165,130,185,157,177,177,159,172,143,149,128,121)
                :parte(referência,ombro,86,109,72,139,66,153,85,144,125,147,151,152,172,137,182,120,173,113,143,108,112);
        coxa=mago?parte(referência,quadril,cintura,143,158,197,156,217,220,206,260,146,261,126,224)
                :parte(referência,quadril,cintura,135,160,184,157,199,175,189,207,162,207,153,242,116,238,117,205);
        perna=mago?parte(referência,joelho,247,172,230,208,230,218,281,232,293,229,307,180,309)
                :parte(referência,joelho,232,170,218,206,220,204,252,190,282,220,292,221,302,166,307,157,284);
    }

    private static Parte parte(BufferedImage atlas,int px,int py,int... vertices) {
        Polygon forma=new Polygon();
        for(int i=0;i<vertices.length;i+=2) forma.addPoint(vertices[i],vertices[i+1]);
        var b=forma.getBounds();
        BufferedImage recorte=new BufferedImage(b.width,b.height,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=recorte.createGraphics();
        g.translate(-b.x,-b.y);
        g.clip(forma);
        g.drawImage(atlas,0,0,null);
        g.dispose();
        return new Parte(recorte,b.x,b.y,px,py);
    }

    void desenhar(Graphics2D original,double x,double base,double pose,double tempo) {
        double sentar=Math.min(1,pose), deitar=Math.max(0,pose-1);
        Graphics2D g=(Graphics2D)original.create();
        g.translate(x,base);
        g.scale(escala,escala);
        double hx=quadril-peX-12*sentar+55*deitar;
        double hy=cintura-peY-55*sentar-25*deitar;
        double torso=.19*Math.sin(sentar*Math.PI)-1.48*deitar;
        double femur=-1.17*sentar-.36*deitar;
        double canela=-.09*sentar-1.44*deitar;
        double comprimento=perna.pivoY-cintura;
        double joelhoX=hx+(joelho-quadril)*Math.cos(femur)-comprimento*Math.sin(femur);
        double joelhoY=hy+(joelho-quadril)*Math.sin(femur)+comprimento*Math.cos(femur);
        double respiracao=deitar*deitar*Math.sin(tempo*4)*1.3;
        perna.desenhar(g,joelhoX,joelhoY,canela);
        coxa.desenhar(g,hx,hy,femur);
        tronco.desenhar(g,hx,hy+respiracao,torso);
        anexar(g,cabeça,hx,hy+respiracao,torso,torso-.07*deitar);
        anexar(g,braço,hx,hy+respiracao,torso,-.72*sentar-.73*deitar);
        g.dispose();
    }

    private void anexar(Graphics2D g,Parte parte,double x,double y,double torso,double angulo) {
        double dx=parte.pivoX-quadril,dy=parte.pivoY-cintura;
        parte.desenhar(g,x+dx*Math.cos(torso)-dy*Math.sin(torso),
                y+dx*Math.sin(torso)+dy*Math.cos(torso),angulo);
    }
}
