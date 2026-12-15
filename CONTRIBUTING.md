# Contribuir com Ecos do Véu

A versão principal é o jogo **Java na raiz**. Antes de alterar um port ou a campanha de três capítulos, informe a pasta correspondente na issue ou no pull request.

1. Crie uma branch com um objetivo pequeno e verificável.
2. Preserve o modo clássico e não misture os saves das diferentes implementações.
3. Rode `./executar.ps1 -Testar` no Windows ou `bash scripts/verificar-java.sh` em Linux/macOS.
4. Descreva o problema, a mudança observável e o que foi realmente testado. Para arte ou interface, inclua uma captura real e informe se veio de ensaio automatizado.
5. Não envie saves pessoais, instaladores, caches, credenciais ou arquivos compilados. Registre autor, origem e licença de qualquer recurso novo.

Os testes com `Robot` (`-TestarInterface` e `-TestarCasaVisual`) precisam de um desktop e podem operar mouse/teclado; execute-os conscientemente, sem outras tarefas sensíveis na sessão.

A migração para C# deve começar separada do Java e só virar versão principal quando houver uma fatia jogável validada. A arquitetura deve manter regras, renderização, entrada e persistência separadas.

Ao reportar um erro, inclua versão/pasta, sistema operacional, JDK ou Godot utilizado, passos para reproduzir e mensagem de erro. Remova dados pessoais dos arquivos anexados.
