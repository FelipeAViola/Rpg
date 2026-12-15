package persistence;

import model.Alimento;
import model.Ingrediente;
import model.RegiaoEldoria;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Save de dados, sem desserializar objetos executaveis. Escrita atomica com backup. */
public class GerenciadorSave {
    public static final int LIMITE_ITENS = 64;
    public static Path caminhoPadrao(){return Path.of("saves","ecos-do-veu.properties");}
    public static void salvar(Path caminho,Properties dados)throws IOException {
        validar(dados);
        Path absoluto=caminho.toAbsolutePath();Files.createDirectories(absoluto.getParent());
        Path temporario=Files.createTempFile(absoluto.getParent(),"ecos-",".tmp");
        try {
            try(OutputStream out=Files.newOutputStream(temporario)){dados.store(out,"Ecos do Veu - save v1");}
            if(Files.isRegularFile(absoluto)) {
                // Um arquivo ja corrompido nunca substitui o ultimo backup valido.
                try {ler(absoluto);Files.copy(absoluto,absoluto.resolveSibling(absoluto.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING);}catch(IOException ignorado){ }
            }
            try{Files.move(temporario,absoluto,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(temporario,absoluto,StandardCopyOption.REPLACE_EXISTING);}
        } finally {Files.deleteIfExists(temporario);}
    }
    public static Properties ler(Path caminho)throws IOException {
        if(!Files.isRegularFile(caminho)||Files.size(caminho)>65536)throw new IOException("Save ausente ou muito grande.");
        Properties p=new Properties();
        try(InputStream in=Files.newInputStream(caminho)){p.load(in);}catch(IllegalArgumentException e){throw new IOException("Save malformado.",e);}
        validar(p);return p;
    }
    public static void validar(Properties p)throws IOException {
        try {
            if(!"1".equals(p.getProperty("versao")))throw new IllegalArgumentException("Versao desconhecida");
            String classe=p.getProperty("classe");if(!Set.of("MAGO","GUERREIRO").contains(classe))throw new IllegalArgumentException("Classe invalida");
            texto(p,"nome",40);int xp=inteiro(p,"xp",0,1000000);
            int nivel=xp>=130?4:xp>=80?3:xp>=30?2:1;
            inteiro(p,"vida",0,(classe.equals("MAGO")?100:120)+(nivel-1)*20);
            inteiro(p,"recurso",0,classe.equals("MAGO")?60:100);
            int mapa=inteiro(p,"mapa",0,RegiaoEldoria.CASA_LIA),cp=inteiro(p,"checkpoint",0,RegiaoEldoria.CASA_LIA);
            coordenada(p,"x",0,RegiaoEldoria.criar(mapa).largura()-30);coordenada(p,"y",-100,610);
            coordenada(p,"cx",0,RegiaoEldoria.criar(cp).largura()-30);coordenada(p,"cy",-100,500);
            if(mapa==RegiaoEldoria.CASA_LIA) validarPosicaoCasa(p,"x","y");
            if(cp==RegiaoEldoria.CASA_LIA) validarPosicaoCasa(p,"cx","cy");
            inteiro(p,"moedas",0,1000000);inteiro(p,"mortes",0,1000000);
            if(!Set.of("true","false").contains(p.getProperty("dificil")))throw new IllegalArgumentException("Dificuldade invalida");
            Set<String> fatos=Set.of("missaoTomas","tomas","resgateEntregue","erva1","erva2","ervasEntregues","bau1","bau2","reliquia","runa1","runa2","atalho","selo","grom","forja","restaurou","libertou","despensaLia");
            conjunto(p,"fatos",fatos);
            Set<String> ids=new HashSet<>();for(int i=0;i<5;i++)for(RegiaoEldoria.Encontro e:RegiaoEldoria.criar(i).encontros())ids.add(e.id());
            conjunto(p,"derrotados",ids);
            Set<String> feitos=new HashSet<>(Arrays.asList(p.getProperty("fatos").split(",")));
            Set<String> mortos=new HashSet<>(Arrays.asList(p.getProperty("derrotados").split(",")));
            if(feitos.contains("grom")!=mortos.contains("grom")||feitos.contains("reliquia")&&!mortos.contains("sentinela")
                ||feitos.contains("runa2")&&!feitos.contains("runa1")||feitos.contains("selo")&&!feitos.contains("grom")
                ||feitos.contains("restaurou")&&feitos.contains("libertou")
                ||(feitos.contains("restaurou")||feitos.contains("libertou"))&&!feitos.contains("selo"))
                throw new IllegalArgumentException("Progresso inconsistente");
            int count=inteiro(p,"itens",0,LIMITE_ITENS),equipada=inteiro(p,"equipada",-1,count-1);
            Set<String> armas=new HashSet<>();
            for(int i=0;i<count;i++) {
                String prefixo="item."+i+".";texto(p,prefixo+"nome",80);
                if(Objects.requireNonNull(p.getProperty(prefixo+"descricao")).length()>200)throw new IllegalArgumentException("Descricao muito longa");
                String tipo=p.getProperty(prefixo+"tipo");
                switch(tipo) {
                    case "arma" -> inteiro(p,prefixo+"valor",1,50);
                    case "pocao" -> inteiro(p,prefixo+"valor",1,200);
                    case "ingrediente" -> Ingrediente.Tipo.valueOf(p.getProperty(prefixo+"id"));
                    case "alimento" -> Alimento.Receita.valueOf(p.getProperty(prefixo+"id"));
                    default -> throw new IllegalArgumentException("Item desconhecido");
                }
                if(tipo.equals("arma")&&!armas.add(p.getProperty(prefixo+"nome")))throw new IllegalArgumentException("Arma duplicada");
                if(i==equipada&&!tipo.equals("arma"))throw new IllegalArgumentException("Equipamento invalido");
            }
        } catch(RuntimeException e){throw new IOException("Save invalido: "+e.getMessage(),e);}
    }
    private static void validarPosicaoCasa(Properties p,String chaveX,String chaveY) {
        double x=Double.parseDouble(p.getProperty(chaveX)),y=Double.parseDouble(p.getProperty(chaveY));
        for (var bloco : RegiaoEldoria.criar(RegiaoEldoria.CASA_LIA).blocos()) {
            if (bloco.forma().intersects(x+.001,y+.001,29.998,53.998))
                throw new IllegalArgumentException("Posição bloqueada na casa de Lia");
        }
        if (y<230 || y>446) throw new IllegalArgumentException("Posição fora da casa de Lia");
    }
    private static int inteiro(Properties p,String k,int min,int max){int v=Integer.parseInt(p.getProperty(k));if(v<min||v>max)throw new IllegalArgumentException(k+" fora do limite");return v;}
    private static void coordenada(Properties p,String k,double min,double max){double v=Double.parseDouble(p.getProperty(k));if(!Double.isFinite(v)||v<min||v>max)throw new IllegalArgumentException("Coordenada invalida: "+k);}
    private static void texto(Properties p,String k,int max){String v=Objects.requireNonNull(p.getProperty(k),k);if(v.isBlank()||v.length()>max)throw new IllegalArgumentException("Texto invalido: "+k);}
    private static void conjunto(Properties p,String k,Set<String> valores){String s=Objects.requireNonNull(p.getProperty(k),k);for(String id:s.split(","))if(!id.isEmpty()&&!valores.contains(id))throw new IllegalArgumentException("ID desconhecido: "+id);}
}
