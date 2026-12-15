package model;

import java.util.*;
import static model.CorpoPlataforma.Bloco;

/** Regiões da campanha. IDs estáveis também são utilizados no save. */
public final class RegiaoEldoria {
    public static final int ULTIMO_MAPA=7;
    public record Ponto(String id, String tipo, String nome, double x, double y, int destino) { }
    public record Encontro(String id, String tipo, double x, double y) { }
    public record Mapa(int id, String nome, String tema, int largura, List<Bloco> blocos,
                       List<Ponto> pontos, List<Encontro> encontros) { }
    private static Bloco chao(double x, double y, double w, double h) { return new Bloco(x,y,w,h,false); }
    private static Bloco plataforma(double x, double y, double w) { return new Bloco(x,y,w,16,true); }
    private static Ponto p(String id,String tipo,String nome,double x,double y,int d) { return new Ponto(id,tipo,nome,x,y,d); }
    public static Mapa criar(int id) {
        return switch (id) {
            case 0 -> new Mapa(0,"Vila de Eldoria","vila",2400,
                List.of(chao(0,500,2400,150), plataforma(850,390,180), plataforma(1110,330,180)),
                List.of(p("lia","npc","Lia, a cronista",300,500,-1),p("ferreiro","loja","Borin, o ferreiro",720,500,-1),
                    p("mercador","loja","Mira, a mercadora",1120,500,-1),p("descanso0","descanso","Hospedaria / salvar",1550,500,-1),
                    p("saida0","saida","Floresta dos Sussurros",2260,500,1)), List.of());
            case 1 -> new Mapa(1,"Floresta dos Sussurros","floresta",3900,
                List.of(chao(0,500,1560,150),chao(1750,500,2150,150),plataforma(560,395,220),plataforma(910,315,220),
                    plataforma(1310,390,240),plataforma(1580,405,150),plataforma(2020,380,220),plataforma(2360,300,210),
                    chao(2770,410,100,90),plataforma(3070,360,220)),
                List.of(p("volta1","saida","Eldoria",85,500,0),p("erva1","coleta","Erva lunar",1040,315,-1),
                    p("bau1","bau","Bau na copa",2450,300,-1),p("caverna","saida","Caverna do Eco",2070,500,2),
                    p("descanso1","descanso","Fogueira da trilha",2960,500,-1),p("ruinas","saida","Ruinas das Raizes",3770,500,3)),
                List.of(new Encontro("osso1","soldado",680,440),new Encontro("osso2","arqueiro",1230,440),
                    new Encontro("osso3","escudo",2520,440),new Encontro("osso4","veloz",2660,440)));
            case 2 -> new Mapa(2,"Caverna do Eco","caverna",2700,
                List.of(chao(0,500,2700,150),plataforma(400,390,220),plataforma(760,300,190),chao(1160,380,120,120),
                    plataforma(1460,350,200),plataforma(1790,280,220),plataforma(2250,385,180)),
                List.of(p("volta2","saida","Floresta",100,500,1),p("irmao","npc","Tomas, o explorador",620,500,-1),
                    p("erva2","coleta","Erva lunar",850,300,-1),p("bau2","bau","Arma do explorador",1890,280,-1),
                    p("reliquia","reliquia","Memoria do primeiro selo",2500,500,-1)),
                List.of(new Encontro("eco1","mago",960,440),new Encontro("eco2","voador",1550,300),
                    new Encontro("sentinela","miniboss",2180,410)));
            case 3 -> new Mapa(3,"Ruinas das Raizes","ruinas",2600,
                List.of(chao(0,500,2600,150),plataforma(420,390,180),plataforma(760,305,180),
                    plataforma(1170,385,210),plataforma(1520,300,200),chao(1810,420,100,80)),
                List.of(p("volta3","saida","Floresta",95,500,1),
                    p("atalho","atalho","Ponte antiga",1980,500,-1),
                    p("descanso3","descanso","Altar das raizes",2150,500,-1),p("arena","saida","Santuario de Grom",2460,500,4)),
                List.of(new Encontro("ruina1","soldado",520,440),new Encontro("ruina2","arqueiro",1250,440),
                    new Encontro("ruina3","escudo",1440,440)));
            case 4 -> new Mapa(4,"Santuario de Grom","arena",1500,
                List.of(chao(0,500,1500,150),plataforma(360,365,180),plataforma(960,365,180)),
                List.of(p("volta4","saida","Ruinas",75,500,3),p("selo","selo","Primeiro selo",1230,500,-1),
                    p("canais","saida","Canais do Sino",1410,500,5)),
                List.of(new Encontro("grom","chefe",1070,340)));
            case 5 -> new Mapa(5,"Canais do Sino","canais",2860,
                List.of(chao(0,500,990,150),chao(1170,500,1690,150),plataforma(510,397,210),
                    plataforma(985,420,181),plataforma(1330,400,210),plataforma(1670,315,180),plataforma(1920,392,210)),
                List.of(p("volta5","saida","Santuário de Grom",75,500,4),
                    p("bau3","bau","Baú do sineiro",1750,315,-1),p("placaSino","inscricao","Inscrição do canal",2160,500,-1),
                    p("descanso5","descanso","Fogueira do canal",2410,500,-1),p("campanario","saida","Campanário Submerso",2730,500,6)),
                List.of(new Encontro("canal1","veloz",610,440),new Encontro("canal2","voador",1280,315),
                    new Encontro("canal3","arqueiro",1750,445)));
            case 6 -> new Mapa(6,"Campanário Submerso","campanario",1620,
                List.of(chao(0,500,1620,150),plataforma(420,393,150),plataforma(1070,374,180)),
                List.of(p("volta6","saida","Canais do Sino",75,500,5),
                    p("seloSino","seloMaior","Segundo selo",1235,500,-1),p("arquivo","saida","Arquivo do Breu",1500,500,7)),
                List.of(new Encontro("vespera","vespera",965,395)));
            case 7 -> new Mapa(7,"Arquivo do Breu","arquivo",2850,
                List.of(chao(0,500,2850,150),plataforma(440,395,220),plataforma(790,317,180),
                    plataforma(1880,394,180),plataforma(2320,394,190)),
                List.of(p("volta7","saida","Campanário",75,500,6),p("placaArquivo","inscricao","Registro de Malachar",520,500,-1),
                    p("descanso7","descanso","Última lanterna",1450,500,-1),p("seloArquivo","seloMaior","Terceiro selo",2680,500,-1)),
                List.of(new Encontro("arquivo1","escudo",720,440),new Encontro("arquivo2","mago",1080,440),
                    new Encontro("arquivista","arquivista",2260,395)));
            default -> throw new IllegalArgumentException("Mapa desconhecido");
        };
    }
}
