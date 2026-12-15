using System;
using System.Collections.Generic;
using System.Globalization;
using System.IO;
using System.Linq;
using System.Text;
using System.Text.RegularExpressions;
using UnityEngine;

namespace EcosDoVeu
{
    public static class SaveStore
    {
        public static string DefaultPath { get { return Path.Combine(Application.persistentDataPath,"EcosDoVeuUnity","campanha.json"); } }
        public static SaveData Read(string path,Map[] maps)
        {
            if(!File.Exists(path)||new FileInfo(path).Length>131072)throw new IOException("Save ausente ou grande demais.");
            SaveData data=JsonUtility.FromJson<SaveData>(File.ReadAllText(path,Encoding.UTF8));Validate(maps,data);return data;
        }
        public static void Write(string path,SaveData data,Map[] maps)
        {
            Validate(maps,data);string directory=Path.GetDirectoryName(Path.GetFullPath(path));Directory.CreateDirectory(directory);
            string temporary=Path.Combine(directory,"ecos-"+Guid.NewGuid().ToString("N")+".tmp");
            try
            {
                File.WriteAllText(temporary,JsonUtility.ToJson(data,true),Encoding.UTF8);
                if(File.Exists(path))
                {
                    bool valid=false;try{Read(path,maps);valid=true;}catch(Exception e)when(e is IOException||e is ArgumentException){ }
                    if(valid)File.Copy(path,path+".bak",true);
                    // Substituicao atomica no Windows. Sem sobrescrever o arquivo original Java.
                    File.Replace(temporary,path,null);
                }
                else File.Move(temporary,path);
            }
            finally{if(File.Exists(temporary))File.Delete(temporary);}
        }
        public static void Validate(Map[] maps,SaveData d)
        {
            if(d==null||d.version!=1)Fail("Versão de save inválida.");
            if(d.heroClass!="GUERREIRO"&&d.heroClass!="MAGO")Fail("Classe inválida.");
            if(string.IsNullOrWhiteSpace(d.heroName)||d.heroName.Length>40)Fail("Nome inválido.");
            Range(d.xp,0,1000000);int level=d.xp>=130?4:d.xp>=80?3:d.xp>=30?2:1;
            Range(d.hp,0,(d.heroClass=="MAGO"?100:120)+(level-1)*20);Range(d.resource,0,d.heroClass=="MAGO"?60:100);
            Range(d.map,0,maps.Length-1);Range(d.checkpoint,0,maps.Length-1);
            Coordinate(d.x,0,maps[d.map].width-30);Coordinate(d.y,-100,610);
            Coordinate(d.cx,0,maps[d.checkpoint].width-30);Coordinate(d.cy,-100,500);
            Range(d.coins,0,1000000);Range(d.deaths,0,1000000);
            if(d.facts==null||d.defeated==null||d.items==null||d.items.Length>64)Fail("Listas de progresso inválidas.");
            var allowed=new HashSet<string>(new[]{"missaoTomas","tomas","resgateEntregue","erva1","erva2","ervasEntregues","bau1","bau2","bau3","reliquia","runa1","runa2","atalho","selo","grom","forja","restaurou","libertou","seloSino","nomesVivos","nomesVeu"});
            var ids=new HashSet<string>(maps.SelectMany(m=>m.enemies).Select(e=>e.id));
            if(d.facts.Any(f=>f==null||!allowed.Contains(f))||d.defeated.Any(f=>f==null||!ids.Contains(f)))Fail("IDs de progresso desconhecidos.");
            var facts=new HashSet<string>(d.facts);var dead=new HashSet<string>(d.defeated);
            bool choice=facts.Contains("restaurou")||facts.Contains("libertou");
            if(facts.Contains("grom")!=dead.Contains("grom")||facts.Contains("reliquia")&&!dead.Contains("sentinela")
                ||facts.Contains("runa2")&&!facts.Contains("runa1")||facts.Contains("selo")&&!facts.Contains("grom")
                ||facts.Contains("restaurou")&&facts.Contains("libertou")||choice&&!facts.Contains("selo")
                ||Math.Max(d.map,d.checkpoint)>=5&&!choice||facts.Contains("seloSino")&&!dead.Contains("vespera")
                ||Math.Max(d.map,d.checkpoint)>=7&&!facts.Contains("seloSino")
                ||facts.Contains("nomesVivos")&&facts.Contains("nomesVeu")
                ||(facts.Contains("nomesVivos")||facts.Contains("nomesVeu"))&&(!dead.Contains("arquivista")||!facts.Contains("seloSino")))Fail("Progresso inconsistente.");
            Range(d.equipped,-1,d.items.Length-1);var weapons=new HashSet<string>();
            for(int i=0;i<d.items.Length;i++)
            {
                Item a=d.items[i];if(a==null||string.IsNullOrWhiteSpace(a.name)||a.name.Length>80||a.description==null||a.description.Length>200)Fail("Item inválido.");
                if(a.type!="arma"&&a.type!="pocao")Fail("Tipo de item inválido.");Range(a.value,1,a.type=="arma"?50:200);
                if(a.type=="arma"&&!weapons.Add(a.name))Fail("Arma duplicada.");if(i==d.equipped&&a.type!="arma")Fail("Equipamento inválido.");
            }
        }
        private static void Fail(string message){throw new ArgumentException(message);}
        private static void Range(int value,int minimum,int maximum){if(value<minimum||value>maximum)Fail("Valor fora dos limites.");}
        private static void Coordinate(double value,double minimum,double maximum){if(double.IsNaN(value)||double.IsInfinity(value)||value<minimum||value>maximum)Fail("Coordenada inválida.");}

        // Importacao explicita de um save Java v1; nunca modifica o .properties.
        public static SaveData ReadJava(string path,Map[] maps)
        {
            if(!File.Exists(path)||new FileInfo(path).Length>65536)throw new IOException("Save Java ausente ou grande demais.");
            var p=new Dictionary<string,string>();
            foreach(string raw in File.ReadAllLines(path,Encoding.GetEncoding(28591)))
            {
                string line=raw.TrimStart();if(line.Length==0||line.StartsWith("#")||line.StartsWith("!"))continue;
                int split=-1;bool escaped=false;
                for(int n=0;n<line.Length;n++){char c=line[n];if(!escaped&&(c=='='||c==':')){split=n;break;}if(c=='\\')escaped=!escaped;else escaped=false;}
                if(split<0)throw new ArgumentException("Linha de properties não suportada.");
                string key=DecodeJava(line.Substring(0,split).Trim());p[key]=DecodeJava(line.Substring(split+1));
            }
            Func<string,string> get=k=>{string v;if(!p.TryGetValue(k,out v))throw new ArgumentException("Campo Java ausente: "+k);return v;};
            Func<string,int> number=k=>int.Parse(get(k),CultureInfo.InvariantCulture);
            Func<string,double> coordinate=k=>double.Parse(get(k),CultureInfo.InvariantCulture);
            int count=number("itens");Range(count,0,64);var data=new SaveData
            {
                version=number("versao"),heroClass=get("classe"),heroName=get("nome"),xp=number("xp"),hp=number("vida"),resource=number("recurso"),
                map=number("mapa"),x=coordinate("x"),y=coordinate("y"),checkpoint=number("checkpoint"),cx=coordinate("cx"),cy=coordinate("cy"),
                coins=number("moedas"),deaths=number("mortes"),hard=bool.Parse(get("dificil")),equipped=number("equipada"),
                facts=get("fatos").Split(new[]{','},StringSplitOptions.RemoveEmptyEntries),defeated=get("derrotados").Split(new[]{','},StringSplitOptions.RemoveEmptyEntries),items=new Item[count]
            };
            for(int n=0;n<count;n++){string prefix="item."+n+".";data.items[n]=new Item(get(prefix+"nome"),get(prefix+"descricao"),get(prefix+"tipo"),number(prefix+"valor"));}
            Validate(maps,data);return data;
        }
        private static string DecodeJava(string value)
        {
            return Regex.Replace(value,@"\\(u[0-9a-fA-F]{4}|.)",m=>
            {
                string s=m.Groups[1].Value;
                if(s.Length==5&&s[0]=='u')return ((char)int.Parse(s.Substring(1),NumberStyles.HexNumber)).ToString();
                switch(s){case "n":return "\n";case "r":return "\r";case "t":return "\t";case "f":return "\f";default:return s;}
            });
        }
    }
}
