# Galaxy AI

Assistente pessoal independente para Android, com comandos locais e opção de IA generativa executada no próprio aparelho.

> Este é um projeto independente. Não é desenvolvido, patrocinado nem endossado pela Samsung.

## O que já funciona

- Interface de conversa em português do Brasil, com tema escuro roxo/azul.
- Histórico das últimas 100 mensagens salvo localmente.
- Memórias que o usuário pode guardar, consultar e apagar.
- Reconhecimento de voz usando o serviço de fala instalado no Android.
- Leitura de respostas em voz alta usando a síntese de voz do Android.
- Comandos offline para hora, data e contas simples.
- Atalhos para abrir configurações e aplicativos conhecidos.
- Criação de alarmes e temporizadores no aplicativo Relógio, quando disponível.
- Abertura do discador para confirmar ligações.
- Preparação de SMS no aplicativo de mensagens para o usuário revisar e enviar.
- Modelo GGUF opcional executado localmente com llama.cpp, sem chave de API ou servidor.

## Ativar a IA generativa offline

A IA generativa não vem dentro do APK. O usuário baixa um modelo gratuito uma vez e importa o arquivo GGUF:

1. Abra **Baixar modelo** no aplicativo.
2. Na página do Qwen, escolha o arquivo **Q4_K_M** do modelo Qwen2.5-0.5B-Instruct-GGUF.
3. Baixe o arquivo GGUF (aproximadamente 491 MB).
4. Volte ao Galaxy AI, toque em **Importar GGUF** e selecione o arquivo.
5. Aguarde o carregamento. Nas próximas aberturas do aplicativo, o modelo salvo será carregado automaticamente.

Modelo recomendado: [Qwen2.5-0.5B-Instruct-GGUF](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF). O modelo é disponibilizado sob licença Apache 2.0. Confira os arquivos e a licença na página oficial antes de baixar.

O mecanismo de inferência é o llama.cpp por meio da biblioteca Android `dev.ffmpegkit-maintained:llama-android`. A execução configurada é somente CPU/NEON, com contexto de 2.048 tokens e três threads. O aplicativo não envia as conversas para uma API.

## Compatibilidade e desempenho

- Android 8.0 (API 26) ou superior.
- O runtime de IA incluído nesta versão fornece ABI `arm64-v8a`; aparelhos Android de 32 bits não são suportados pelo runtime.
- O modelo Q4_K_M ocupa cerca de 491 MB no armazenamento. A memória de execução adicional depende do modelo, do contexto e dos aplicativos abertos.
- Em aparelhos com 4 GB de RAM, o modelo de 0,5B é a opção recomendada para começar, mas a velocidade, temperatura e estabilidade precisam ser testadas no aparelho real.
- Se o Android fechar o app ou o aparelho ficar lento, feche outros aplicativos e tente novamente; não há garantia de desempenho idêntico em todos os dispositivos.

## Comandos locais de exemplo

- `Que horas são?`
- `Qual a data de hoje?`
- `Quanto é 25 x 4?`
- `Abrir YouTube`, `Abrir WhatsApp`, `Abrir Spotify`
- `Abrir Wi-Fi`, `Abrir Bluetooth`, `Abrir configurações`
- `Definir alarme para 07:30`
- `Temporizador de 10 minutos`
- `Ligar para 14999990000` — abre o discador; o usuário confirma a ligação.
- `Enviar mensagem para 14999990000 dizendo Olá` — abre o SMS para revisão e envio.
- `Lembre que gosto de respostas curtas`
- `O que você lembra?`
- `Apague minhas memórias`

## Privacidade

- O manifesto do aplicativo não solicita permissão de internet, contatos, localização ou SMS.
- O chat, o histórico e as memórias são armazenados no espaço privado do aplicativo.
- O GGUF importado é copiado para o espaço privado do aplicativo.
- A inferência do modelo GGUF é local.
- O botão de download abre uma página externa no navegador; o navegador é responsável pelo download. Depois da importação, o modelo pode responder sem internet.
- Reconhecimento de voz e leitura em voz alta dependem dos serviços e pacotes de idioma instalados no Android. A disponibilidade offline desses serviços é controlada pelo aparelho.
- Ligações e SMS não são enviados automaticamente: o Galaxy AI abre os aplicativos do sistema para revisão e confirmação.

## Compilar

Abra no Android Studio e compile o módulo `app`, ou use o workflow **Android CI** na aba Actions. O workflow executa os testes e publica o APK de depuração como artefato `GalaxyAI-debug-apk`.

O APK de depuração é para teste. Ele não é uma versão assinada para publicação na Play Store.

## Licenças e componentes

- Código deste repositório: MIT.
- Runtime llama.cpp Android: biblioteca publicada sob MIT.
- Modelo recomendado Qwen2.5: Apache 2.0; confira os termos na página oficial do modelo.

## Limitações conhecidas

- O modelo recomendado é pequeno e pode errar, simplificar respostas ou não conhecer informações recentes.
- Ainda não há integração com recursos proprietários da Galaxy AI nem com os serviços internos da Samsung.
- O reconhecimento de voz depende do serviço de fala presente no Android.
- A compilação de CI comprova que o APK foi montado; não substitui testes de instalação, voz, inferência e consumo no Galaxy A06 real.
