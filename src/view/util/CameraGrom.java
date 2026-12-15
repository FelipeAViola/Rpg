package view.util;

import controller.*;
import model.CorpoPlataforma;
import java.awt.geom.Rectangle2D;

/** Politica exclusiva do chefe, sem modificar coordenadas ou hitboxes. */
public final class CameraGrom {
    private CameraGrom() { }
    public record Enquadramento(double camera,double zoom) { }
    public static Enquadramento calcular(MundoAcao.Inimigo i,CorpoPlataforma jogador,int largura){
        Rectangle2D visual=AnimadorGrom.limites(i);
        double esquerda=Math.max(0,Math.min(jogador.x-130,visual.getMinX()-60));
        double direita=Math.min(largura,Math.max(jogador.x+jogador.largura+130,visual.getMaxX()+60));
        boolean salto=i.grom.ataque()==CombateGrom.Ataque.SALTO&&(i.grom.estado()==CombateGrom.Estado.PREPARANDO||i.grom.estado()==CombateGrom.Estado.EXECUTANDO);
        double zoom=Math.max(.58,Math.min(salto?.65:.82,960/Math.max(1,direita-esquerda)));
        double camera=Math.max(0,Math.min(Math.max(0,largura-960/zoom),(esquerda+direita)/2-480/zoom));
        return new Enquadramento(camera,zoom);
    }
}
