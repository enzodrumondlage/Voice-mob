# Living Minds AI — Fabric 1.20.1

Esta branch contém a conversão Fabric do Living Minds AI.

## Requisitos
- Minecraft Java 1.20.1
- Fabric Loader 0.15.11 ou compatível
- Fabric API
- Java 17
- Simple Voice Chat Fabric (dependência obrigatória)

## Recursos implementados
- Personalidades locais para mobs.
- Respostas simples ao chat digitado por jogadores próximos.
- Comentários espontâneos ocasionais.
- Memória de conversas mantida durante a sessão atual.

## Limitações desta versão
- As respostas são determinísticas e baseadas em palavras-chave; não é uma IA generativa.
- A memória atual fica na RAM e é perdida ao reiniciar o mundo.
- O plugin do Simple Voice Chat é registrado, mas captura do microfone, transcrição de fala e áudio de resposta ainda não foram implementados.

## Compilar
Execute com Java 17:

```bash
gradle build
```

O JAR será gerado em `build/libs/`.


Build workflow: `.github/workflows/build-fabric.yml`.
