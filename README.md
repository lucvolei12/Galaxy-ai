# Galaxy AI — assistente Android independente

Projeto experimental de assistente para Android, com prioridade para funcionamento local, baixo consumo e custo zero.

> Este é um projeto independente e não é afiliado, patrocinado ou endossado pela Samsung. O nome do repositório é apenas uma identificação do projeto.

## Objetivos

- Aplicativo Android nativo em Kotlin e Jetpack Compose.
- Interface leve, em português (Brasil).
- Comandos básicos processados no próprio aparelho.
- Atalhos para abrir configurações e aplicativos instalados.
- Entrada e leitura de voz usando os serviços disponíveis no Android.
- Sem chave de API, assinatura, cartão ou servidor pago.
- Preparação para adicionar um modelo de IA local em uma etapa posterior.

## Estado atual

A primeira versão do repositório é uma base funcional: tela de conversa, respostas locais simples, comandos de hora/data/cálculos e atalhos para configurações do Android.

**Importante:** esta base ainda não contém um modelo de linguagem (LLM). Portanto, ela não deve ser apresentada como uma IA generativa completa. A integração de um modelo GGUF/llama.cpp será uma etapa separada, que precisa ser validada em aparelhos reais.

## Compatibilidade pretendida

- Android 8.0 (API 26) ou superior.
- Projeto compilado com SDK Android 36.
- Desenvolvido para funcionar também em aparelhos modestos. O desempenho real depende do modelo e do hardware.

## Como compilar

1. Abra o projeto no Android Studio.
2. Aguarde a sincronização do Gradle.
3. Selecione o módulo `app`.
4. Execute **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Também existe uma automação do GitHub Actions que compila o APK de depuração e publica o arquivo como artefato quando há push na branch `main`.

## Privacidade e custos

- O núcleo de comandos não precisa de internet.
- O manifesto inicial não declara permissão de internet.
- Não há integração com API paga ou serviço de nuvem.
- Voz pode depender do mecanismo de reconhecimento e dos pacotes de idioma instalados no Android.
- Não insira senhas, tokens ou chaves privadas no código.

## Próximas etapas

1. Validar a compilação automática.
2. Testar instalação e comandos em um aparelho Android real.
3. Integrar, opcionalmente, um modelo pequeno executado localmente.
4. Medir RAM, armazenamento, temperatura e velocidade antes de escolher o modelo padrão.

## Licença

Este projeto é distribuído sob a licença MIT. Consulte [LICENSE](LICENSE).


## Baixar o APK gerado

1. Abra a aba **Actions** deste repositório.
2. Entre na execução mais recente de **Android CI**.
3. Aguarde os testes e a compilação terminarem com sucesso.
4. Na seção **Artifacts**, baixe **GalaxyAI-debug-apk**.
5. Extraia o ZIP e instale o arquivo APK em um aparelho de teste.

O APK de depuração é destinado a testes. Ele não é uma versão assinada para publicação na Play Store.
