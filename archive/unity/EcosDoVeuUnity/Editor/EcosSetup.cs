using System;
using System.IO;
using System.Linq;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;

namespace EcosDoVeu.Editor
{
    public static class EcosSetup
    {
        private const string Root="Assets/EcosDoVeuUnity";
        [MenuItem("Ecos do Veu/1 - Preparar e abrir o jogo")]
        public static void Prepare()
        {
            if(EditorApplication.isPlayingOrWillChangePlaymode){EditorUtility.DisplayDialog("Ecos do Véu","Pare o Play antes de preparar a cena.","OK");return;}
            if(!EditorSceneManager.SaveCurrentModifiedScenesIfUserWantsTo())return;
            try
            {
                ConfigureTextures();VerifyCore();
                if(!AssetDatabase.IsValidFolder(Root+"/Scenes"))AssetDatabase.CreateFolder(Root,"Scenes");
                var scene=EditorSceneManager.NewScene(NewSceneSetup.EmptyScene,NewSceneMode.Single);
                GameObject cameraObject=new GameObject("Main Camera");cameraObject.tag="MainCamera";
                Camera camera=cameraObject.AddComponent<Camera>();camera.clearFlags=CameraClearFlags.SolidColor;camera.backgroundColor=Color.black;
                cameraObject.AddComponent<AudioListener>();
                new GameObject("Ecos do Veu - jogo por codigo").AddComponent<EcosGame>();
                string path=AssetDatabase.GenerateUniqueAssetPath(Root+"/Scenes/EcosDoVeu.unity");
                if(!EditorSceneManager.SaveScene(scene,path))throw new IOException("Não foi possível salvar a nova cena.");
                AssetDatabase.SaveAssets();
                // A nova cena fica primeiro para que um build comece no jogo migrado.
                EditorBuildSettings.scenes=new[]{new EditorBuildSettingsScene(path,true)}.Concat(EditorBuildSettings.scenes.Where(s=>s.path!=path)).ToArray();
                EditorUtility.DisplayDialog("Ecos do Véu pronto","Cena criada e salva. Clique em Play e depois na aba Game. O cenário é desenhado por código: a aba Scene não mostra o jogo.\n\nA cena foi colocada no início da lista de build, preservando as demais.","OK");
                Debug.Log("Ecos do Véu: cena pronta em "+path+". Salvar: "+SaveStore.DefaultPath);
            }
            catch(Exception e){Debug.LogException(e);EditorUtility.DisplayDialog("Não foi possível preparar",e.Message,"OK");}
        }
        [MenuItem("Ecos do Veu/2 - Importar save do Java (opcional)")]
        public static void ImportJava()
        {
            if(EditorApplication.isPlayingOrWillChangePlaymode){EditorUtility.DisplayDialog("Ecos do Véu","Pare o Play antes de importar o save.","OK");return;}
            string source=EditorUtility.OpenFilePanel("Selecione ecos-do-veu.properties","","properties");if(string.IsNullOrEmpty(source))return;
            try
            {
                Map[] maps=EcosGame.LoadMaps();SaveData data=SaveStore.ReadJava(source,maps);
                if(File.Exists(SaveStore.DefaultPath)&&!EditorUtility.DisplayDialog("Substituir progresso Unity?","O save Java foi validado. Substituir o progresso Unity? O save Java permanece intacto. O último save Unity válido fica em .bak.","Importar","Cancelar"))return;
                SaveStore.Write(SaveStore.DefaultPath,data,maps);
                EditorUtility.DisplayDialog("Progresso importado","Entre no Play e escolha Continuar jornada. O arquivo Java não foi alterado.","OK");
            }
            catch(Exception e){Debug.LogException(e);EditorUtility.DisplayDialog("Save não importado",e.Message,"OK");}
        }
        [MenuItem("Ecos do Veu/3 - Verificar regras e recursos")]
        public static void Verify()
        {
            try{VerifyCore();EditorUtility.DisplayDialog("Verificação concluída","As verificações locais das regras e dos recursos passaram. Ainda é necessário testar a jogabilidade no Play.","OK");}
            catch(Exception e){Debug.LogException(e);EditorUtility.DisplayDialog("Verificação falhou",e.Message,"OK");}
        }
        private static void ConfigureTextures()
        {
            foreach(string guid in AssetDatabase.FindAssets("t:Texture2D",new[]{Root+"/Resources/Ecos/Art"}))
            {
                string path=AssetDatabase.GUIDToAssetPath(guid);var importer=AssetImporter.GetAtPath(path) as TextureImporter;if(importer==null)continue;
                importer.textureType=TextureImporterType.Default;importer.npotScale=TextureImporterNPOTScale.None;
                importer.mipmapEnabled=false;importer.alphaIsTransparency=true;importer.maxTextureSize=2048;
                importer.filterMode=FilterMode.Bilinear;importer.textureCompression=TextureImporterCompression.Uncompressed;importer.SaveAndReimport();
            }
        }
        private static void Require(bool valid,string message){if(!valid)throw new InvalidOperationException(message);}
        private static void VerifyCore()
        {
            Map[] maps=EcosGame.LoadMaps();Require(maps.Length==8,"Faltam mapas.");
            Require(maps.Sum(m=>m.blocks.Length)==44,"Geometria incompleta.");Require(maps.Sum(m=>m.points.Length)==35,"Pontos incompletos.");Require(maps.Sum(m=>m.enemies.Length)==18,"Encontros incompletos.");
            Require(maps.SelectMany(m=>m.enemies).Select(e=>e.id).Distinct().Count()==18,"IDs de encontro duplicados.");
            foreach(Map map in maps)foreach(Point point in map.points)if(point.type=="saida")Require(point.destination>=0&&point.destination<8,"Saída inválida.");
            foreach(string resource in new[]{"ecos-v2/guerreiro-atlas","ecos-v2/mago-atlas","ecos-v2/floresta-distante","ecos-v4/guerreiro-golpes","ecos-v4/mago-conjuracoes","ecos-v4/chefe","ecos-v4/vespera","ecos-v4/arquivista"})
                Require(Resources.Load<Texture2D>("Ecos/Art/"+resource)!=null,"Imagem ausente: "+resource);
            var body=new Body(100,400,30,54);for(int n=0;n<240;n++)body.Step(1.0/120,maps[0].blocks);
            Require(body.grounded&&Math.Abs(body.Bottom-500)<.01,"Colisão com o chão falhou.");body.Jump();body.Step(1.0/120,maps[0].blocks);Require(body.vy<0,"Salto falhou.");
            double fullJump=body.vy;body.ReleaseJump();Require(body.vy>fullJump,"Salto variável falhou.");
            foreach(bool mage in new[]{false,true})
            {
                var game=new Campaign(maps,mage,"Teste");game.intro=false;
                Require(game.hp==(mage?100:120),"Vida base alterada.");Require(game.WeaponBonus==4,"Arma inicial incorreta.");
                game.hp-=20;int count=game.items.Count;game.UsePotion();Require(game.hp==game.maxHP&&game.items.Count==count-1,"Poção falhou.");
                count=game.items.Count;game.UsePotion();Require(game.items.Count==count,"Poção consumida com vida cheia.");
                game.Reward(130);Require(game.level==4&&game.maxHP==(mage?160:180),"Progressão falhou.");
                SaveData save=game.Export();SaveStore.Validate(maps,save);Campaign restored=Campaign.Restore(maps,save);
                Require(restored.xp==130&&restored.items.Count==game.items.Count,"Restauração falhou.");
                save.map=7;bool rejected=false;try{SaveStore.Validate(maps,save);}catch(ArgumentException){rejected=true;}
                Require(rejected,"Save inconsistente foi aceito.");
            }
            Debug.Log("Ecos do Véu: recursos, oito mapas, física, classes, poções, progressão e validação de save conferidos.");
        }
    }
}
