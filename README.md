# Living Minds AI

Mod para Minecraft Java Edition **1.20.1 / Forge**, com integração obrigatória ao **Simple Voice Chat**.

## Objetivo

Dar aos mobs vanilla personalidades individuais, memória de acontecimentos, percepção do ambiente e conversas espontâneas. O jogador poderá conversar com os mobs usando o microfone pelo Simple Voice Chat.

## Estado atual

Este repositório está no início do desenvolvimento. A primeira etapa prepara o projeto Forge, configura a API oficial do Simple Voice Chat como dependência obrigatória e registra o plugin de integração. **Ainda não existe um JAR de lançamento**: reconhecimento de fala, processamento por IA, memória persistente e vozes dos mobs serão implementados e testados nas próximas etapas.

## Requisitos planejados

- Minecraft Java 1.20.1
- Minecraft Forge 47.x
- Java 17
- Simple Voice Chat para Forge 1.20.1 (obrigatório)
- Chave de API de um provedor de IA (configurada localmente, nunca commitada)

## Compilar

Com Java 17 e Gradle 8.8 instalado:

```bash
gradle build
```

O JAR será gerado em `build/libs/`.

## Privacidade

O áudio do microfone deverá ser processado somente quando o jogador ativar a conversa. A integração futura de reconhecimento de fala e IA deverá informar claramente quando enviar áudio/texto a um serviço externo. Nunca coloque tokens ou chaves de API no GitHub.

## Dependência de voz

A integração usa a API oficial do Simple Voice Chat. O mod exige a API `voicechat_api` 2.6.0 ou superior e não deve iniciar sem uma instalação compatível do Simple Voice Chat.

Projeto em desenvolvimento.
