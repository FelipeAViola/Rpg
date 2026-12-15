package view;

import java.awt.*;
import java.util.Random;

/** Cenarios e descobertas da interface; nao altera atributos ou regras do model. */
final class MundoVisual {
    static final String[] LOCAIS = {"Vila do Carvalho", "Cidade de Aurora", "Fronteira", "Cavernas de Cristal", "Porto das Brumas", "Jardim do Santuario"};
    static final String[][] OBJETOS = {
        {"Habitante: procure os fragmentos nas cavernas e no porto.", "Emblema do Carvalho", "Carta de um viajante"},
        {"Arquivista: Morvan, Belzebu e Ignis guardam a rota do reino.", "Mapa antigo de Aurora", "Medalhao da cidade"},
        {"Marco da jornada: siga a trilha para enfrentar os guardioes.", "Flor da fronteira", "Pagina do explorador"},
        {"Inscricao: a luz revela o caminho dos antigos.", "Fragmento de cristal", "Fossil luminoso"},
        {"Marinheiro: ha historias enterradas em cada canto do reino.", "Bussola esquecida", "Perola das brumas"},
        {"Guardia: encontre as doze memorias para completar seu atlas.", "Folha prateada", "Selo do santuario"}
    };
    static final Point[] PONTOS = {new Point(390, 290), new Point(610, 420), new Point(800, 230)};

    static void desenhar(Graphics2D p, int local, int etapa, double tempo) {
        int tema = local == 2 ? (etapa >= 5 ? 6 : etapa >= 3 ? 3 : 2) : local;
        Color fundo = tema == 3 ? new Color(25, 30, 53) : tema == 6 ? new Color(53, 29, 34)
                : tema == 4 ? new Color(38, 81, 94) : new Color(39, 72, 55);
        p.setColor(fundo); p.fillRect(0, 150, 960, 342);
        Random r = new Random(45 + tema);
        for (int i = 0; i < 650; i++) {
            p.setColor(new Color(255, 255, 230, r.nextInt(22) + 4));
            p.fillRect(r.nextInt(960), 150 + r.nextInt(342), 2 + r.nextInt(4), 2);
        }
        p.setColor(tema == 3 ? new Color(49, 48, 68) : tema == 6 ? new Color(87, 46, 40) : new Color(112, 98, 72));
        p.fillRoundRect(20, 276, 920, 78, 60, 60);
        if (tema == 0 || tema == 1) {
            for (int i = 0; i < 4; i++) casa(p, 70 + i * 230, 163, tema == 1);
            p.setColor(new Color(118, 135, 139)); p.fillOval(430, 370, 100, 60);
            p.setColor(new Color(80, 176, 199)); p.fillOval(440, 380, 80, 40);
            for (int i = 0; i < 8; i++) {
                int px = 450 + i * 9;
                p.setColor(new Color(179, 237, 234, 120));
                p.drawLine(px, 393, px + 4, 390 + (int)(Math.sin(tempo * 3 + i) * 7));
            }
        } else if (tema == 3) {
            for (int i = 0; i < 14; i++) {
                int px = i * 75;
                p.setColor(new Color(37, 40, 64)); p.fillPolygon(new int[]{px, px + 35, px + 70}, new int[]{150, 215 + i % 3 * 10, 150}, 3);
            }
            for (int i = 0; i < 8; i++) cristal(p, 60 + i * 125, i % 2 == 0 ? 215 : 450, tempo + i);
        } else if (tema == 4) {
            p.setColor(new Color(30, 67, 91)); p.fillRect(0, 365, 960, 127);
            for (int i = 0; i < 50; i++) {
                int px = (int)((i * 73 + tempo * 15) % 960), py = 374 + i * 19 % 110;
                p.setColor(new Color(99, 174, 183, 110)); p.drawLine(px, py, px + 25, py);
            }
            p.setColor(new Color(120, 88, 60)); p.fillRect(530, 346, 320, 103);
            p.setColor(new Color(65, 51, 44)); for (int i = 0; i < 11; i++) p.drawLine(530 + i * 30, 346, 530 + i * 30, 449);
            casa(p, 110, 165, false);
        } else if (tema == 6) {
            for (int i = 0; i < 7; i++) {
                p.setColor(new Color(240, 91, 38, 90)); p.fillOval(i * 155 - 35, 425, 120, 35);
                p.setColor(new Color(255, 178, 55)); p.fillOval(i * 155, 438, 50, 7);
                p.setColor(new Color(44, 35, 44)); p.fillRect(i * 150 + 15, 164, 32, 75);
            }
        } else {
            for (int i = 0; i < 10; i++) {
                int px = 20 + i * 103, py = i % 2 == 0 ? 170 : 425;
                p.setColor(new Color(66, 48, 39)); p.fillRect(px + 18, py + 25, 12, 37);
                p.setColor(new Color(23, 56, 45)); p.fillOval(px - 9, py - 22, 68, 67);
                p.setColor(new Color(49, 98, 66)); p.fillOval(px, py - 18, 49, 44);
            }
        }
        for (int i = 0; i < 25; i++) {
            int px = (int)((i * 97 + Math.sin(tempo + i) * 18 + 960) % 960);
            int py = 173 + (int)((i * 41 + tempo * (tema == 6 ? -20 : 6) + 10000) % 300);
            p.setColor(tema == 6 ? new Color(255, 157, 65, 130) : tema == 3 ? new Color(134, 170, 255, 90) : new Color(225, 233, 165, 90));
            p.fillOval(px, py, 3, 3);
        }
    }

    private static void casa(Graphics2D p, int x, int y, boolean cidade) {
        p.setColor(new Color(0, 0, 0, 65)); p.fillOval(x - 8, y + 55, 138, 25);
        p.setColor(cidade ? new Color(131, 141, 145) : new Color(168, 141, 98)); p.fillRect(x, y + 20, 120, 58);
        p.setColor(cidade ? new Color(51, 75, 98) : new Color(115, 56, 45));
        p.fillPolygon(new int[]{x - 12, x + 60, x + 132}, new int[]{y + 24, y - 22, y + 24}, 3);
        p.setColor(new Color(56, 42, 37)); p.fillRect(x + 48, y + 42, 24, 36);
        p.setColor(new Color(247, 207, 123)); p.fillRect(x + 15, y + 38, 18, 18); p.fillRect(x + 87, y + 38, 18, 18);
    }
    private static void cristal(Graphics2D p, int x, int y, double tempo) {
        p.setColor(new Color(109, 122, 255, 25)); p.fillOval(x - 25, y - 35, 60, 60);
        p.setColor(new Color(119, 174, 235)); p.fillPolygon(new int[]{x, x + 10, x + 22, x + 10}, new int[]{y, y - 34, y, y + 10}, 4);
        p.setColor(new Color(211, 237, 255, 140 + (int)(Math.sin(tempo * 2) * 80))); p.drawLine(x + 10, y - 30, x + 10, y + 5);
    }
}
